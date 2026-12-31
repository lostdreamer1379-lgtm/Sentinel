package com.sentinel.core.simulation;

import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.device.DeviceRepository;
import com.sentinel.core.exception.EntityNotFoundException;
import com.sentinel.core.exception.InvalidDomainStateException;

import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * Application service orchestrating simulation lifecycle, following the
 * exact same shape as {@code DeviceManagementService} — framework-free,
 * depends only on repository ports ({@link SimulationRepository} and
 * {@link DeviceRepository}, the latter needed to verify the target device
 * actually exists and is active before a simulation can be created against
 * it), load → domain method call → save. See that class's Javadoc for the
 * full rationale; it is not repeated here.
 *
 * <p>Note what this class does <em>not</em> do: it does not schedule
 * anything. Starting a simulation here only flips its domain state to
 * {@code RUNNING} and persists that; actually scheduling the recurring tick
 * that generates telemetry is {@code SimulationRunner}'s job in
 * sentinel-backend, which observes this state change and reacts to it. This
 * keeps "is this simulation supposed to be running" (a persisted fact,
 * queryable, crash-recoverable) cleanly separate from "is there currently a
 * live {@code ScheduledFuture} ticking for it" (in-memory runtime state that
 * does not survive an application restart).</p>
 */
public final class SimulationManagementService {

    private final SimulationRepository simulationRepository;
    private final DeviceRepository deviceRepository;

    public SimulationManagementService(SimulationRepository simulationRepository, DeviceRepository deviceRepository) {
        this.simulationRepository = Objects.requireNonNull(simulationRepository, "simulationRepository must not be null");
        this.deviceRepository = Objects.requireNonNull(deviceRepository, "deviceRepository must not be null");
    }

    public Simulation createSimulation(CreateSimulationCommand command) {
        Objects.requireNonNull(command, "command must not be null");
        Device device = deviceRepository.findById(command.deviceId())
                .orElseThrow(() -> new EntityNotFoundException("Device", command.deviceId()));
        if (!device.status().isOperationallyActive()) {
            throw new InvalidDomainStateException(
                    "Cannot create a simulation for device " + device.id() + " because it is " + device.status());
        }
        if (device.sensors().isEmpty()) {
            throw new InvalidDomainStateException(
                    "Cannot create a simulation for device " + device.id() + " because it has no sensors configured");
        }
        Simulation simulation = Simulation.create(command.deviceId(), command.scenarioType(), command.interval(), command.randomSeed());
        return simulationRepository.save(simulation);
    }

    public Simulation getSimulation(SimulationId id) {
        return findOrThrow(id);
    }

    public List<Simulation> listSimulations() {
        return simulationRepository.findAll();
    }

    public List<Simulation> listSimulationsForDevice(DeviceId deviceId) {
        return simulationRepository.findByDeviceId(deviceId);
    }

    public Simulation startSimulation(SimulationId id) {
        Simulation simulation = findOrThrow(id);
        simulation.start();
        return simulationRepository.save(simulation);
    }

    public Simulation pauseSimulation(SimulationId id) {
        Simulation simulation = findOrThrow(id);
        simulation.pause();
        return simulationRepository.save(simulation);
    }

    public Simulation resumeSimulation(SimulationId id) {
        Simulation simulation = findOrThrow(id);
        simulation.resume();
        return simulationRepository.save(simulation);
    }

    public Simulation stopSimulation(SimulationId id) {
        Simulation simulation = findOrThrow(id);
        simulation.stop();
        return simulationRepository.save(simulation);
    }

    public void deleteSimulation(SimulationId id) {
        simulationRepository.deleteById(id);
    }

    public void clearPastSimulations() {
        simulationRepository.clearPast();
    }

    public Simulation markFailed(SimulationId id) {
        Simulation simulation = findOrThrow(id);
        simulation.fail();
        return simulationRepository.save(simulation);
    }

    public Simulation changeScenario(SimulationId id, ScenarioType newScenarioType) {
        Simulation simulation = findOrThrow(id);
        simulation.changeScenario(newScenarioType);
        return simulationRepository.save(simulation);
    }

    public Simulation changeInterval(SimulationId id, Duration newInterval) {
        Simulation simulation = findOrThrow(id);
        simulation.changeInterval(newInterval);
        return simulationRepository.save(simulation);
    }

    public Simulation recordTick(SimulationId id, Simulation.TickOutcome outcome) {
        Simulation simulation = findOrThrow(id);
        simulation.recordTickOutcome(outcome);
        return simulationRepository.save(simulation);
    }

    private Simulation findOrThrow(SimulationId id) {
        return simulationRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Simulation", id));
    }
}
