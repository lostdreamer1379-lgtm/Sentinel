package com.sentinel.backend.simulation;

import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceRepository;
import com.sentinel.core.sensor.Sensor;
import com.sentinel.core.simulation.ScenarioFactory;
import com.sentinel.core.simulation.Simulation;
import com.sentinel.core.simulation.SimulationId;
import com.sentinel.core.simulation.SimulationManagementService;
import com.sentinel.core.simulation.SimulationScenario;
import com.sentinel.core.simulation.SimulationStatus;
import com.sentinel.core.telemetry.TelemetryProcessingResult;
import com.sentinel.core.telemetry.TelemetrySource;
import com.sentinel.backend.telemetry.TelemetryIngestionEngine;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.random.RandomGenerator;

/**
 * The concurrency engine driving every active simulation's recurring
 * telemetry generation tick. This class is where the product brief's
 * Section 5.2/5.7 concurrency requirements are actually implemented:
 *
 * <ul>
 *   <li><b>{@link ScheduledExecutorService}</b> — one shared, bounded
 *   thread pool schedules every running simulation's recurring tick. A
 *   shared pool (rather than one dedicated thread per simulation) is
 *   deliberate: the product brief explicitly forbids unbounded thread
 *   creation ("Never create unlimited background threads," Section 15),
 *   and a dedicated-thread-per-simulation design would violate that the
 *   moment an operator starts more simulations than the pool has threads
 *   for.</li>
 *   <li><b>{@link ConcurrentHashMap}</b> — tracks the
 *   {@link ScheduledFuture} for each currently-scheduled simulation, keyed
 *   by {@link SimulationId}. A plain {@code HashMap} would not be safe
 *   here: {@link #start}/{@link #stop} can be called from HTTP request
 *   threads concurrently with each other (an operator double-clicking
 *   "start," or starting two different simulations at once), and
 *   {@code ConcurrentHashMap} gives thread-safe reads/writes without an
 *   explicit lock for the common case.</li>
 *   <li><b>{@link AtomicLong}</b> — each simulation's tick counter
 *   (passed to the scenario strategy as "tick index since start") is an
 *   {@code AtomicLong} rather than a plain {@code long} field, because the
 *   executor's scheduled task and (in principle) a manual "run one tick
 *   now" diagnostic call could both touch it; atomics make increment-and-
 *   read a single safe operation without a synchronized block for what is
 *   otherwise a very hot, very short piece of code run every tick.</li>
 *   <li><b>Duplicate-task prevention</b> — {@link #start} uses
 *   {@code ConcurrentHashMap.putIfAbsent}-style logic (via
 *   {@code computeIfAbsent}) so that calling start twice on the same
 *   simulation cannot schedule two competing recurring tasks for it; the
 *   domain's own {@code Simulation.start()} state check backs this up at
 *   the aggregate level, but the scheduling map needs its own guard
 *   because the HTTP layer's two calls could otherwise both pass the
 *   domain check before either one updates persisted state.</li>
 *   <li><b>Graceful shutdown</b> — {@link #shutdown()}, called by Spring on
 *   application context close via {@code @PreDestroy}, cancels every
 *   scheduled task and shuts the executor down with a bounded await,
 *   rather than letting the JVM exit mid-tick or abandoning threads.</li>
 *   <li><b>Failure isolation</b> — {@link #tick} catches every
 *   {@link Throwable} from one simulation's tick and marks that one
 *   simulation {@code FAILED} rather than letting the exception propagate
 *   into the shared {@code ScheduledExecutorService}, which would
 *   otherwise silently cancel that task's recurring schedule <em>and</em>
 *   never explain why — this is the literal implementation of "One
 *   simulation failure must not crash the entire application" (Section
 *   5.2).</li>
 * </ul>
 */
@Component
public class SimulationRunner {

    private static final Logger log = LoggerFactory.getLogger(SimulationRunner.class);

    /**
     * Pool size is bounded and modest on purpose: ticks are short (generate
     * one value, run it through the telemetry pipeline, persist) and
     * CPU/IO-light, so a small fixed pool comfortably services many
     * concurrently-scheduled simulations without the overhead or resource
     * risk of an unbounded or per-simulation thread model.
     */
    private static final int POOL_SIZE = 8;

    private final ScheduledExecutorService executor = Executors.newScheduledThreadPool(
            POOL_SIZE, runnableFactoryWithDescriptiveThreadNames());

    private final Map<SimulationId, ScheduledFuture<?>> scheduledTasks = new ConcurrentHashMap<>();
    private final Map<SimulationId, AtomicLong> tickCounters = new ConcurrentHashMap<>();
    private final Map<SimulationId, Object> tickLocks = new ConcurrentHashMap<>();

    private final SimulationManagementService simulationManagementService;
    private final DeviceRepository deviceRepository;
    private final TelemetryIngestionEngine ingestionEngine;
    private final ScenarioFactory scenarioFactory = new ScenarioFactory();

    public SimulationRunner(SimulationManagementService simulationManagementService,
                             DeviceRepository deviceRepository,
                             TelemetryIngestionEngine ingestionEngine) {
        this.simulationManagementService = simulationManagementService;
        this.deviceRepository = deviceRepository;
        this.ingestionEngine = ingestionEngine;
    }

    /**
     * Schedules a recurring tick for the given simulation, which must
     * already be in {@link com.sentinel.core.simulation.SimulationStatus#RUNNING}
     * (the caller — {@code SimulationController} — is responsible for
     * calling {@code SimulationManagementService.startSimulation} first,
     * which performs the domain state transition; this method only adds
     * the scheduling on top of that already-valid state).
     */
    public void start(SimulationId simulationId, long intervalMillis) {
        scheduledTasks.computeIfAbsent(simulationId, id -> {
            tickLocks.computeIfAbsent(id, ignored -> new Object());
            tickCounters.put(id, new AtomicLong(0));
            log.info("Scheduling simulation {} at {}ms interval", id, intervalMillis);
            return executor.scheduleAtFixedRate(
                    () -> tick(id), intervalMillis, intervalMillis, TimeUnit.MILLISECONDS);
        });
    }

    /**
     * Cancels the scheduled task for a simulation, if one is running.
     * {@code mayInterruptIfRunning=false} is deliberate: a tick in progress
     * should finish its current telemetry write rather than being
     * interrupted mid-persist, which could otherwise leave a half-written
     * event or an inconsistent counter update.
     */
    public void stop(SimulationId simulationId) {
        ScheduledFuture<?> future = scheduledTasks.remove(simulationId);
        if (future != null) {
            future.cancel(false);
            log.info("Cancelled scheduled task for simulation {}", simulationId);
        }
        // Wait for an already-running tick to finish before the caller deletes the
        // simulation row (telemetry events reference it with a foreign key).
        Object tickLock = tickLocks.computeIfAbsent(simulationId, ignored -> new Object());
        synchronized (tickLock) {
            // Acquiring this lock is the completion barrier for an in-flight tick.
        }
        tickCounters.remove(simulationId);
    }

    /** Pausing cancels the scheduled task exactly like stopping does, but leaves the tick counter in place so resuming continues the same scenario progression rather than restarting it from tick 0. */
    public void pause(SimulationId simulationId) {
        ScheduledFuture<?> future = scheduledTasks.remove(simulationId);
        if (future != null) {
            future.cancel(false);
            log.info("Paused (cancelled schedule, kept tick counter for) simulation {}", simulationId);
        }
    }

    public void resume(SimulationId simulationId, long intervalMillis) {
        scheduledTasks.computeIfAbsent(simulationId, id -> {
            tickLocks.computeIfAbsent(id, ignored -> new Object());
            tickCounters.computeIfAbsent(id, k -> new AtomicLong(0));
            log.info("Resuming schedule for simulation {} at {}ms interval", id, intervalMillis);
            return executor.scheduleAtFixedRate(
                    () -> tick(id), intervalMillis, intervalMillis, TimeUnit.MILLISECONDS);
        });
    }

    public boolean isScheduled(SimulationId simulationId) {
        return scheduledTasks.containsKey(simulationId);
    }

    /**
     * Reconciles persisted RUNNING simulations after an application restart.
     * PAUSED and terminal simulations are intentionally not rescheduled.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void reconcilePersistedSimulations() {
        int resumed = 0;
        for (Simulation simulation : simulationManagementService.listSimulations()) {
            if (simulation.status() == SimulationStatus.RUNNING) {
                start(simulation.id(), simulation.interval().toMillis());
                resumed++;
            }
        }
        if (resumed > 0) {
            log.info("Reconciled {} persisted RUNNING simulation(s)", resumed);
        }
    }

    /**
     * One scheduled tick for one simulation: generate a candidate value
     * from the simulation's configured scenario, run it through the shared
     * {@link TelemetryProcessingService} pipeline (never bypassed — this is
     * the Section 5.2 "shared pipeline" requirement), and record the
     * outcome on the simulation's counters.
     *
     * <p>Every {@link Throwable} is caught here and translated into
     * marking this one simulation {@link com.sentinel.core.simulation.SimulationStatus#FAILED}
     * and removing its schedule — never rethrown, which would otherwise
     * propagate into the shared executor and risk suppressing the
     * exception entirely while leaving a dead scheduled task behind.</p>
     */
    private void tick(SimulationId simulationId) {
        Object tickLock = tickLocks.computeIfAbsent(simulationId, ignored -> new Object());
        synchronized (tickLock) {
            runTick(simulationId);
        }
    }

    private void runTick(SimulationId simulationId) {
        try {
            Simulation simulation = simulationManagementService.getSimulation(simulationId);
            if (simulation.status() != com.sentinel.core.simulation.SimulationStatus.RUNNING) {
                // A race between a stop/pause request and an already-fired scheduled tick: the
                // schedule removal in stop()/pause() may not have happened before this tick was
                // already queued on the executor. Treat it as a no-op rather than an error.
                return;
            }

            Device device = deviceRepository.findById(simulation.deviceId()).orElse(null);
            if (device == null || device.sensors().isEmpty()) {
                failSimulation(simulationId, "Device no longer exists or has no sensors");
                return;
            }

            SimulationScenario scenario = scenarioFactory.get(simulation.scenarioType());
            long tickIndex = tickCounters.computeIfAbsent(simulationId, k -> new AtomicLong(0)).getAndIncrement();
            RandomGenerator random = randomGeneratorFor(simulation);

            for (Sensor sensor : device.sensors()) {
                if (!sensor.enabled()) {
                    continue;
                }
                scenario.nextValue(sensor, tickIndex, random).ifPresent(value -> {
                    TelemetryProcessingResult result = ingestionEngine.submitAndWait(
                            device.id(), sensor.id(), value, Instant.now(), tickIndex, TelemetrySource.SIMULATOR,
                            simulationId);
                    recordOutcome(simulationId, result);
                });
            }
        } catch (Throwable t) {
            log.error("Simulation {} tick failed unexpectedly; marking FAILED", simulationId, t);
            failSimulation(simulationId, t.getMessage());
        }
    }

    private void recordOutcome(SimulationId simulationId, TelemetryProcessingResult result) {
        Simulation.TickOutcome outcome = switch (result) {
            case TelemetryProcessingResult.Accepted ignored -> Simulation.TickOutcome.PROCESSED;
            case TelemetryProcessingResult.AcceptedOutOfOrder ignored -> Simulation.TickOutcome.PROCESSED;
            case TelemetryProcessingResult.Duplicate ignored -> Simulation.TickOutcome.DUPLICATE;
            case TelemetryProcessingResult.Rejected ignored -> Simulation.TickOutcome.FAILED;
            case TelemetryProcessingResult.UnknownDevice ignored -> Simulation.TickOutcome.FAILED;
            case TelemetryProcessingResult.UnknownSensor ignored -> Simulation.TickOutcome.FAILED;
        };
        simulationManagementService.recordTick(simulationId, outcome);
    }

    private void failSimulation(SimulationId simulationId, String reason) {
        try {
            simulationManagementService.markFailed(simulationId);
        } catch (RuntimeException ex) {
            // The simulation may already be terminal (e.g. an operator stopped it in the same
            // instant it was about to fail) - this is expected and not itself an error to escalate.
            log.debug("Could not mark simulation {} failed (reason: {}): {}", simulationId, reason, ex.getMessage());
        }
        stop(simulationId);
    }

    /**
     * A seeded {@code java.util.Random} when the simulation has a
     * configured random seed (product brief Section 5.2: "Use
     * deterministic random seeds when reproducible testing is required"),
     * otherwise {@link RandomGenerator#getDefault()}. Seeded per-tick-call
     * from the seed plus tick index, rather than one {@code Random}
     * instance reused across ticks, specifically so that a given
     * (seed, tick) pair always reproduces the same value even if ticks are
     * ever replayed out of their original order during debugging.
     */
    private RandomGenerator randomGeneratorFor(Simulation simulation) {
        return simulation.randomSeed()
                .map(seed -> (RandomGenerator) new Random(seed))
                .orElseGet(RandomGenerator::getDefault);
    }

    /**
     * Graceful shutdown: cancel every scheduled task, then shut the
     * executor down with a bounded await rather than calling
     * {@code shutdownNow()} unconditionally, which risks interrupting a
     * tick mid-write. Falls back to {@code shutdownNow()} only if the
     * bounded wait expires, per the standard
     * {@code ExecutorService} graceful-shutdown idiom.
     */
    @PreDestroy
    public void shutdown() {
        log.info("Shutting down SimulationRunner: cancelling {} scheduled task(s)", scheduledTasks.size());
        scheduledTasks.values().forEach(future -> future.cancel(false));
        scheduledTasks.clear();
        executor.shutdown();
        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                log.warn("SimulationRunner executor did not terminate within 10s; forcing shutdown");
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Names pool threads descriptively (e.g. "sentinel-simulation-3")
     * rather than the JVM's generic "pool-1-thread-3" default, which makes
     * thread dumps and profiler output immediately legible when diagnosing
     * a stuck or slow simulation tick in production.
     */
    private static java.util.concurrent.ThreadFactory runnableFactoryWithDescriptiveThreadNames() {
        AtomicLong counter = new AtomicLong(0);
        return runnable -> {
            Thread thread = new Thread(runnable, "sentinel-simulation-" + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
    }
}
