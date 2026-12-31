package com.sentinel.backend.command;

import com.sentinel.core.command.DeviceCommand;
import com.sentinel.core.command.DeviceCommandId;
import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.device.DeviceRepository;
import com.sentinel.core.sensor.Sensor;
import com.sentinel.core.sensor.SensorId;
import com.sentinel.core.simulation.ScenarioType;
import com.sentinel.core.simulation.Simulation;
import com.sentinel.core.simulation.SimulationId;
import com.sentinel.core.simulation.SimulationManagementService;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class DeviceCommandExecutor {
    private static final Duration EXECUTION_TIMEOUT = Duration.ofSeconds(5);

    private final ScheduledExecutorService executor =
            Executors.newScheduledThreadPool(4, runnable -> new Thread(runnable, "sentinel-command"));
    private final ConcurrentHashMap<DeviceCommandId, AtomicBoolean> completions = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<DeviceCommandId, ScheduledFuture<?>> timeoutTasks = new ConcurrentHashMap<>();

    private final TransactionalDeviceCommandService commandService;
    private final DeviceRepository deviceRepository;
    private final SimulationManagementService simulationService;

    DeviceCommandExecutor(TransactionalDeviceCommandService commandService,
                          DeviceRepository deviceRepository,
                          SimulationManagementService simulationService) {
        this.commandService = commandService;
        this.deviceRepository = deviceRepository;
        this.simulationService = simulationService;
    }

    public void execute(DeviceCommand command) {
        AtomicBoolean completed = new AtomicBoolean(false);
        completions.put(command.id(), completed);
        ScheduledFuture<?> timeout = executor.schedule(() -> {
            if (completed.compareAndSet(false, true)) {
                try {
                    commandService.timedOut(command.id());
                } catch (RuntimeException ignored) {
                    // The command may already have completed concurrently.
                }
            }
            completions.remove(command.id());
            timeoutTasks.remove(command.id());
        }, EXECUTION_TIMEOUT.toMillis(), TimeUnit.MILLISECONDS);
        timeoutTasks.put(command.id(), timeout);

        executor.execute(() -> {
            try {
                String response = executeCommand(command);
                if (completed.compareAndSet(false, true)) {
                    commandService.executed(command.id(), response);
                    ScheduledFuture<?> timeoutTask = timeoutTasks.remove(command.id());
                    if (timeoutTask != null) {
                        timeoutTask.cancel(false);
                    }
                }
            } catch (Exception ex) {
                if (completed.compareAndSet(false, true)) {
                    try {
                        commandService.failed(command.id(), ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage());
                    } catch (RuntimeException ignored) {
                        // Completion raced with the timeout task.
                    }
                }
            } finally {
                completions.remove(command.id());
            }
        });
    }

    private String executeCommand(DeviceCommand command) {
        Device device = deviceRepository.findById(command.deviceId())
                .orElseThrow(() -> new IllegalArgumentException("Device no longer exists"));
        return switch (command.type()) {
            case REQUEST_STATUS -> "Device " + device.name() + " is " + device.status();
            case RESTART_DEVICE -> "Simulated restart accepted for " + device.name();
            case REQUEST_DIAGNOSTICS -> diagnosticResponse(device);
            case CHANGE_REPORTING_INTERVAL -> changeReportingInterval(command);
            case ENABLE_SENSOR -> setSensorEnabled(command, true);
            case DISABLE_SENSOR -> setSensorEnabled(command, false);
            case CHANGE_SIMULATION_SCENARIO -> changeSimulationScenario(command);
        };
    }

    private String diagnosticResponse(Device device) {
        long enabled = device.sensors().stream().filter(Sensor::enabled).count();
        return "Diagnostics: status=" + device.status()
                + ", sensors=" + device.sensors().size()
                + ", enabledSensors=" + enabled
                + ", lastSeen=" + device.lastSeenAt().map(Instant::toString).orElse("never");
    }

    private String changeReportingInterval(DeviceCommand command) {
        long interval = Long.parseLong(command.parameters().get("intervalMillis"));
        List<Simulation> simulations = simulationService.listSimulationsForDevice(command.deviceId());
        int changed = 0;
        for (Simulation simulation : simulations) {
            simulationService.changeInterval(simulation.id(), Duration.ofMillis(interval));
            changed++;
        }
        return "Reporting interval changed to " + interval + "ms for " + changed + " simulation(s)";
    }

    private String setSensorEnabled(DeviceCommand command, boolean enabled) {
        DeviceId deviceId = command.deviceId();
        SensorId sensorId = SensorId.fromString(command.parameters().get("sensorId"));
        Device device = deviceRepository.findById(deviceId)
                .orElseThrow(() -> new IllegalArgumentException("Device no longer exists"));
        Sensor sensor = device.findSensor(sensorId)
                .orElseThrow(() -> new IllegalArgumentException("Sensor no longer exists"));
        if (enabled) {
            sensor.enable();
        } else {
            sensor.disable();
        }
        deviceRepository.save(device);
        return "Sensor " + sensor.name() + " " + (enabled ? "enabled" : "disabled");
    }

    private String changeSimulationScenario(DeviceCommand command) {
        ScenarioType scenario = ScenarioType.valueOf(command.parameters().get("scenarioType"));
        String simulationId = command.parameters().get("simulationId");
        if (simulationId != null && !simulationId.isBlank()) {
            simulationService.changeScenario(SimulationId.fromString(simulationId), scenario);
            return "Simulation " + simulationId + " changed to " + scenario;
        }
        List<Simulation> simulations = simulationService.listSimulationsForDevice(command.deviceId());
        for (Simulation simulation : simulations) {
            simulationService.changeScenario(simulation.id(), scenario);
        }
        return "Changed " + simulations.size() + " simulation(s) to " + scenario;
    }

    @PreDestroy
    public void shutdown() {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(10, TimeUnit.SECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException ex) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
