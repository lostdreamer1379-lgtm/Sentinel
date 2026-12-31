package com.sentinel.backend.command;

import com.sentinel.core.command.DeviceCommandId;
import com.sentinel.core.device.DeviceId;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
class DeviceCommandController {
    private final TransactionalDeviceCommandService service;
    private final DeviceCommandExecutor executor;

    DeviceCommandController(TransactionalDeviceCommandService service,
                            DeviceCommandExecutor executor) {
        this.service = service;
        this.executor = executor;
    }

    @PostMapping("/api/v1/devices/{id}/commands")
    public ResponseEntity<DeviceCommandResponse> submit(
            @PathVariable("id") String id,
            @Valid @RequestBody SubmitDeviceCommandRequest request) {
        var command = service.submit(DeviceId.fromString(id), request.commandType(),
                request.parameters() == null ? java.util.Map.of() : request.parameters());
        executor.execute(command);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(DeviceCommandResponse.from(command));
    }

    @GetMapping("/api/v1/devices/{id}/commands")
    public List<DeviceCommandResponse> listForDevice(@PathVariable("id") String id) {
        return service.listForDevice(DeviceId.fromString(id)).stream()
                .map(DeviceCommandResponse::from).toList();
    }

    @GetMapping("/api/v1/commands")
    public List<DeviceCommandResponse> listAll() {
        return service.listAll().stream().map(DeviceCommandResponse::from).toList();
    }

    @GetMapping("/api/v1/commands/{id}")
    public DeviceCommandResponse get(@PathVariable("id") String id) {
        return DeviceCommandResponse.from(service.get(DeviceCommandId.fromString(id)));
    }
}
