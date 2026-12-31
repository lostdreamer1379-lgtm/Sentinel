package com.sentinel.backend.device;

import com.sentinel.core.device.Device;
import com.sentinel.core.device.DeviceId;
import com.sentinel.core.device.RegisterDeviceCommand;
import com.sentinel.core.sensor.RegisterSensorCommand;
import com.sentinel.core.sensor.SensorId;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

/**
 * REST controller implementing the device and sensor contracts from the
 * product brief's Section 8 API Requirements:
 *
 * <pre>
 * GET    /api/v1/devices
 * POST   /api/v1/devices
 * GET    /api/v1/devices/{id}
 * PUT    /api/v1/devices/{id}
 * DELETE /api/v1/devices/{id}
 * GET    /api/v1/devices/{id}/sensors
 * POST   /api/v1/devices/{id}/sensors
 * </pre>
 *
 * <p>Plus the lifecycle actions (enable/disable/archive) and sensor
 * removal, which the brief's sketch didn't spell out but the product
 * requirements (Section 5.1: "Users must be able to... Enable or disable
 * devices... Archive devices") require. {@code DELETE /api/v1/devices/{id}}
 * is intentionally not wired to a hard delete — see the Javadoc on that
 * method.</p>
 *
 * <p>Every method here is a thin translation: request DTO → domain command
 * → {@link TransactionalDeviceManagementService} call → response DTO.
 * No business logic lives in this class; that is the point of having
 * pushed it all down into {@code DeviceManagementService} and {@code Device}
 * itself.</p>
 */
@RestController
@RequestMapping("/api/v1/devices")
class DeviceController {

    private final TransactionalDeviceManagementService service;

    DeviceController(TransactionalDeviceManagementService service) {
        this.service = service;
    }

    @GetMapping
    public List<DeviceResponse> listDevices() {
        return service.listDevices().stream().map(DeviceResponse::from).toList();
    }

    @PostMapping
    public ResponseEntity<DeviceResponse> registerDevice(@Valid @RequestBody DeviceRegistrationRequest request) {
        Set<String> tags = request.tags() == null ? Set.of() : request.tags();
        Device device = service.registerDevice(new RegisterDeviceCommand(
                request.name(), request.description(), request.deviceType(), request.location(), tags));
        return ResponseEntity.status(HttpStatus.CREATED).body(DeviceResponse.from(device));
    }

    @GetMapping("/{id}")
    public DeviceResponse getDevice(@PathVariable("id") String id) {
        return DeviceResponse.from(service.getDevice(DeviceId.fromString(id)));
    }

    @PutMapping("/{id}")
    public DeviceResponse updateDevice(@PathVariable("id") String id, @Valid @RequestBody DeviceUpdateRequest request) {
        Device device = service.updateDeviceDetails(DeviceId.fromString(id), request.description(), request.location());
        return DeviceResponse.from(device);
    }

    @PatchMapping("/{id}/name")
    public DeviceResponse renameDevice(@PathVariable("id") String id, @Valid @RequestBody DeviceRenameRequest request) {
        Device device = service.renameDevice(DeviceId.fromString(id), request.name());
        return DeviceResponse.from(device);
    }

    /**
     * Archives the device rather than performing a hard delete. The product
     * brief (Section 5.1) asks for "Archive devices" as an explicit
     * operation, and archiving — not deletion — is what preserves historical
     * telemetry and incident records once Phase 3/5 add them. A true hard
     * delete is not exposed over the API in this product; if one is ever
     * needed operationally, it belongs behind a separate, audited admin
     * operation, not DELETE on the primary resource.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> archiveDevice(@PathVariable("id") String id) {
        service.archiveDevice(DeviceId.fromString(id));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/enable")
    public DeviceResponse enableDevice(@PathVariable("id") String id) {
        return DeviceResponse.from(service.enableDevice(DeviceId.fromString(id)));
    }

    @PostMapping("/{id}/disable")
    public DeviceResponse disableDevice(@PathVariable("id") String id) {
        return DeviceResponse.from(service.disableDevice(DeviceId.fromString(id)));
    }

    @GetMapping("/{id}/sensors")
    public List<SensorResponse> listSensors(@PathVariable("id") String id) {
        Device device = service.getDevice(DeviceId.fromString(id));
        return device.sensors().stream().map(SensorResponse::from).toList();
    }

    @PostMapping("/{id}/sensors")
    public ResponseEntity<DeviceResponse> addSensor(@PathVariable("id") String id,
                                                      @Valid @RequestBody SensorRegistrationRequest request) {
        Device device = service.addSensor(DeviceId.fromString(id), new RegisterSensorCommand(
                request.name(), request.metricType(), request.unit(), request.dataType(),
                request.minimumValue(), request.maximumValue(), request.warningThreshold(),
                request.criticalThreshold()));
        return ResponseEntity.status(HttpStatus.CREATED).body(DeviceResponse.from(device));
    }

    @DeleteMapping("/{id}/sensors/{sensorId}")
    public DeviceResponse removeSensor(@PathVariable("id") String id, @PathVariable("sensorId") String sensorId) {
        Device device = service.removeSensor(DeviceId.fromString(id), SensorId.fromString(sensorId));
        return DeviceResponse.from(device);
    }
}
