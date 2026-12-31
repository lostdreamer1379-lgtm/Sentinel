package com.sentinel.backend.command;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentinel.core.command.DeviceCommand;
import com.sentinel.core.command.DeviceCommandId;
import com.sentinel.core.command.DeviceCommandRepository;
import com.sentinel.core.device.DeviceId;
import org.springframework.stereotype.Repository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
class JpaDeviceCommandRepositoryAdapter implements DeviceCommandRepository {
    private final SpringDataDeviceCommandRepository jpa;
    private final ObjectMapper objectMapper;

    JpaDeviceCommandRepositoryAdapter(SpringDataDeviceCommandRepository jpa, ObjectMapper objectMapper) {
        this.jpa = jpa;
        this.objectMapper = objectMapper;
    }

    @Override
    public DeviceCommand save(DeviceCommand command) {
        String parameters;
        try {
            parameters = objectMapper.writeValueAsString(command.parameters());
        } catch (Exception ex) {
            throw new IllegalStateException("Could not serialize device command parameters", ex);
        }
        DeviceCommandEntity entity = new DeviceCommandEntity(
                command.id().value(), command.deviceId().value(), command.type(), command.status(),
                parameters, command.createdAt(), command.acceptedAt(),
                command.completedAt().orElse(null), command.response().orElse(null),
                command.failureReason().orElse(null));
        // Save existing aggregate state by ID as well, so completion/timeout updates are persisted.
        Optional<DeviceCommandEntity> existing = jpa.findById(command.id().value());
        DeviceCommandEntity saved;
        if (existing.isPresent()) {
            DeviceCommandEntity current = existing.get();
            current.setStatus(command.status());
            current.setParametersJson(parameters);
            current.setCompletedAt(command.completedAt().orElse(null));
            current.setResponse(command.response().orElse(null));
            current.setFailureReason(command.failureReason().orElse(null));
            saved = jpa.save(current);
        } else {
            saved = jpa.save(entity);
        }
        return toDomain(saved);
    }

    @Override
    public Optional<DeviceCommand> findById(DeviceCommandId id) {
        return jpa.findById(id.value()).map(this::toDomain);
    }

    @Override
    public List<DeviceCommand> findByDeviceId(DeviceId deviceId) {
        return jpa.findAllByDeviceIdOrderByCreatedAtDesc(deviceId.value()).stream()
                .map(this::toDomain).toList();
    }

    @Override
    public List<DeviceCommand> findAll() {
        return jpa.findAllByOrderByCreatedAtDesc().stream().map(this::toDomain).toList();
    }

    private DeviceCommand toDomain(DeviceCommandEntity entity) {
        Map<String, String> parameters;
        try {
            parameters = objectMapper.readValue(entity.getParametersJson(),
                    new TypeReference<LinkedHashMap<String, String>>() {});
        } catch (Exception ex) {
            throw new IllegalStateException("Could not deserialize device command parameters", ex);
        }
        return DeviceCommand.reconstruct(
                DeviceCommandId.fromString(entity.getId().toString()),
                DeviceId.fromString(entity.getDeviceId().toString()),
                entity.getCommandType(), parameters, entity.getCreatedAt(), entity.getStatus(),
                entity.getAcceptedAt(), entity.getCompletedAt(), entity.getResponse(),
                entity.getFailureReason());
    }
}
