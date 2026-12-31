package com.sentinel.backend.simulation;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.simulation.CreateSimulationCommand;
import com.sentinel.core.simulation.ScenarioType;
import com.sentinel.core.simulation.Simulation;
import com.sentinel.core.simulation.SimulationId;
import com.sentinel.core.simulation.SimulationManagementService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.List;

/**
 * Spring-aware coordinator between the framework-free
 * {@link SimulationManagementService} (persisted domain state) and
 * {@link SimulationRunner} (in-memory scheduling). This is the seam where
 * "start a simulation" becomes two things happening together: a domain
 * state transition (persisted, crash-recoverable) and a scheduled task
 * being registered (in-memory, lost on restart — Phase 4+ would need a
 * reconciliation step on startup using
 * {@code SimulationRepository.findActive()} to re-schedule anything left
 * RUNNING from before a restart, which is out of scope for Phase 3 but
 * flagged here for later).
 *
 * <p>Order of operations matters in {@link #start}: the domain transition
 * happens first (inside the transaction), and only once it succeeds does
 * the in-memory scheduling happen. This way a domain-level rejection (the
 * simulation isn't in CREATED state) never leaves an orphaned scheduled
 * task with no corresponding "this simulation is RUNNING" database row.</p>
 */
@Service
public class TransactionalSimulationService {

    private final SimulationManagementService delegate;
    private final SimulationRunner runner;

    TransactionalSimulationService(SimulationManagementService delegate, SimulationRunner runner) {
        this.delegate = delegate;
        this.runner = runner;
    }

    @Transactional
    public Simulation createSimulation(CreateSimulationCommand command) {
        return delegate.createSimulation(command);
    }

    @Transactional(readOnly = true)
    public Simulation getSimulation(SimulationId id) {
        return delegate.getSimulation(id);
    }

    @Transactional(readOnly = true)
    public List<Simulation> listSimulations() {
        return delegate.listSimulations();
    }

    @Transactional(readOnly = true)
    public List<Simulation> listSimulationsForDevice(DeviceId deviceId) {
        return delegate.listSimulationsForDevice(deviceId);
    }

    @Transactional
    public Simulation start(SimulationId id) {
        Simulation simulation = delegate.startSimulation(id);
        runner.start(id, simulation.interval().toMillis());
        return simulation;
    }

    @Transactional
    public Simulation pause(SimulationId id) {
        Simulation simulation = delegate.pauseSimulation(id);
        runner.pause(id);
        return simulation;
    }

    @Transactional
    public Simulation resume(SimulationId id) {
        Simulation simulation = delegate.resumeSimulation(id);
        runner.resume(id, simulation.interval().toMillis());
        return simulation;
    }

    @Transactional
    public void stop(SimulationId id) {
        // Cancel and drain any in-flight tick before deleting the row that its
        // telemetry events reference. No new ticks can start after this barrier.
        runner.stop(id);
        delegate.stopSimulation(id);
        delegate.deleteSimulation(id);
    }

    @Transactional
    public void clearPast() {
        delegate.clearPastSimulations();
    }

    @Transactional
    public Simulation changeScenario(SimulationId id, ScenarioType newScenarioType) {
        return delegate.changeScenario(id, newScenarioType);
    }

    @Transactional
    public Simulation changeInterval(SimulationId id, Duration newInterval) {
        Simulation simulation = delegate.changeInterval(id, newInterval);
        // If the simulation is currently scheduled, re-schedule it at the new interval so the
        // change takes effect immediately rather than only on the next start/resume.
        if (runner.isScheduled(id)) {
            runner.stop(id);
            runner.start(id, newInterval.toMillis());
        }
        return simulation;
    }
}
