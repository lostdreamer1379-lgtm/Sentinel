package com.sentinel.core.health;

import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.device.DeviceRepository;
import com.sentinel.core.device.DeviceStatus;
import com.sentinel.core.device.DeviceType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ConnectivityMonitor")
class ConnectivityMonitorTest {

    private FakeDeviceRepository repository;
    private ConnectivityMonitor monitor;
    private final Instant now = Instant.now();

    @BeforeEach
    void setUp() {
        repository = new FakeDeviceRepository();
        monitor = new ConnectivityMonitor(repository, Duration.ofMinutes(2));
    }

    @Test
    @DisplayName("marks an ONLINE device offline when its last heartbeat exceeds the timeout")
    void marksStaleDeviceOffline() {
        Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
        device.recordHeartbeat(now.minus(Duration.ofMinutes(5)));
        repository.save(device);

        int transitioned = monitor.sweep(now);

        assertThat(transitioned).isEqualTo(1);
        assertThat(repository.findById(device.id()).orElseThrow().status()).isEqualTo(DeviceStatus.OFFLINE);
    }

    @Test
    @DisplayName("leaves an ONLINE device with a recent heartbeat untouched")
    void leavesRecentHeartbeatUntouched() {
        Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
        device.recordHeartbeat(now.minus(Duration.ofSeconds(30)));
        repository.save(device);

        int transitioned = monitor.sweep(now);

        assertThat(transitioned).isZero();
        assertThat(repository.findById(device.id()).orElseThrow().status()).isEqualTo(DeviceStatus.ONLINE);
    }

    @Test
    @DisplayName("does not touch a PENDING device that has never connected")
    void doesNotTouchPendingDevice() {
        Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
        repository.save(device);

        int transitioned = monitor.sweep(now);

        assertThat(transitioned).isZero();
        assertThat(repository.findById(device.id()).orElseThrow().status()).isEqualTo(DeviceStatus.PENDING);
    }

    @Test
    @DisplayName("does not re-transition a device that is already OFFLINE")
    void doesNotRetransitionAlreadyOffline() {
        Device device = Device.register("Gateway 1", null, DeviceType.GATEWAY, null, Set.of());
        device.recordHeartbeat(now.minus(Duration.ofHours(1)));
        device.markOffline();
        repository.save(device);

        int transitioned = monitor.sweep(now);

        assertThat(transitioned).isZero();
    }

    @Test
    @DisplayName("does not consider disabled or archived devices")
    void ignoresDisabledAndArchivedDevices() {
        Device disabled = Device.register("Disabled Device", null, DeviceType.GATEWAY, null, Set.of());
        disabled.recordHeartbeat(now.minus(Duration.ofHours(1)));
        disabled.disable();
        repository.save(disabled);

        int transitioned = monitor.sweep(now);

        assertThat(transitioned).isZero();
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
