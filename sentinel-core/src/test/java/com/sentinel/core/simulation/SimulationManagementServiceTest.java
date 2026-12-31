package com.sentinel.core.simulation;

import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.device.DeviceRepository;
import com.sentinel.core.device.DeviceType;
import com.sentinel.core.exception.EntityNotFoundException;
import com.sentinel.core.exception.InvalidDomainStateException;
import com.sentinel.core.sensor.MetricType;
import com.sentinel.core.sensor.Sensor;
import com.sentinel.core.sensor.SensorDataType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("SimulationManagementService")
class SimulationManagementServiceTest {

    private DeviceRepository deviceRepository;
    private SimulationRepository simulationRepository;
    private SimulationManagementService service;
    private Device deviceWithSensor;

    @BeforeEach
    void setUp() {
        deviceRepository = new FakeDeviceRepository();
        simulationRepository = new InMemorySimulationRepository();
        service = new SimulationManagementService(simulationRepository, deviceRepository);

        deviceWithSensor = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
        deviceWithSensor.addSensor(Sensor.register(deviceWithSensor.id(), "Temperature", MetricType.TEMPERATURE, "°C",
                SensorDataType.NUMERIC, -20.0, 80.0, 35.0, 45.0));
        deviceRepository.save(deviceWithSensor);
    }

    @Nested
    @DisplayName("createSimulation")
    class CreateSimulation {

        @Test
        @DisplayName("creates successfully for a device with sensors")
        void createsSuccessfully() {
            Simulation simulation = service.createSimulation(new CreateSimulationCommand(
                    deviceWithSensor.id(), ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null));

            assertThat(simulation.status()).isEqualTo(SimulationStatus.CREATED);
            assertThat(simulationRepository.findById(simulation.id())).isPresent();
        }

        @Test
        @DisplayName("throws EntityNotFoundException for an unknown device")
        void throwsForUnknownDevice() {
            CreateSimulationCommand command = new CreateSimulationCommand(
                    DeviceId.generate(), ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);

            assertThatThrownBy(() -> service.createSimulation(command)).isInstanceOf(EntityNotFoundException.class);
        }

        @Test
        @DisplayName("rejects a device with no sensors configured")
        void rejectsDeviceWithNoSensors() {
            Device bareDevice = Device.register("Bare Device", null, DeviceType.GATEWAY, null, Set.of());
            deviceRepository.save(bareDevice);
            CreateSimulationCommand command = new CreateSimulationCommand(
                    bareDevice.id(), ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);

            assertThatThrownBy(() -> service.createSimulation(command))
                    .isInstanceOf(InvalidDomainStateException.class)
                    .hasMessageContaining("no sensors");
        }

        @Test
        @DisplayName("rejects an archived device")
        void rejectsArchivedDevice() {
            deviceWithSensor.archive();
            deviceRepository.save(deviceWithSensor);
            CreateSimulationCommand command = new CreateSimulationCommand(
                    deviceWithSensor.id(), ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);

            assertThatThrownBy(() -> service.createSimulation(command)).isInstanceOf(InvalidDomainStateException.class);
        }
    }

    @Nested
    @DisplayName("lifecycle orchestration")
    class LifecycleOrchestration {

        @Test
        @DisplayName("start/pause/resume/stop drive the simulation through its full lifecycle")
        void fullLifecycle() {
            Simulation created = service.createSimulation(new CreateSimulationCommand(
                    deviceWithSensor.id(), ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null));

            Simulation running = service.startSimulation(created.id());
            assertThat(running.status()).isEqualTo(SimulationStatus.RUNNING);

            Simulation paused = service.pauseSimulation(created.id());
            assertThat(paused.status()).isEqualTo(SimulationStatus.PAUSED);

            Simulation resumed = service.resumeSimulation(created.id());
            assertThat(resumed.status()).isEqualTo(SimulationStatus.RUNNING);

            Simulation stopped = service.stopSimulation(created.id());
            assertThat(stopped.status()).isEqualTo(SimulationStatus.STOPPED);
        }

        @Test
        @DisplayName("throws EntityNotFoundException when starting an unknown simulation")
        void startThrowsForUnknownId() {
            assertThatThrownBy(() -> service.startSimulation(SimulationId.generate()))
                    .isInstanceOf(EntityNotFoundException.class);
        }
    }

    @Nested
    @DisplayName("tick recording")
    class TickRecording {

        @Test
        @DisplayName("recordTick persists updated counters")
        void recordsAndPersists() {
            Simulation created = service.createSimulation(new CreateSimulationCommand(
                    deviceWithSensor.id(), ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null));

            Simulation updated = service.recordTick(created.id(), Simulation.TickOutcome.PROCESSED);

            assertThat(updated.generatedCount()).isEqualTo(1);
            assertThat(updated.processedCount()).isEqualTo(1);
            assertThat(simulationRepository.findById(created.id()).orElseThrow().generatedCount()).isEqualTo(1);
        }
    }

    private static final class FakeDeviceRepository implements DeviceRepository {
        private final Map<DeviceId, Device> store = new LinkedHashMap<>();

        @Override
        public Device save(Device device) {
            store.put(device.id(), device);
            return device;
        }

        @Override
        public Optional<Device> findById(DeviceId id) {
            return Optional.ofNullable(store.get(id));
        }

        @Override
        public List<Device> findAll() {
            return new ArrayList<>(store.values());
        }

        @Override
        public List<Device> findAllActive() {
            return store.values().stream().filter(d -> d.status().isOperationallyActive()).toList();
        }

        @Override
        public boolean existsByNameIgnoreCase(String name) {
            return store.values().stream().anyMatch(d -> d.name().equalsIgnoreCase(name));
        }

        @Override
        public void deleteById(DeviceId id) {
            store.remove(id);
        }
    }
}
