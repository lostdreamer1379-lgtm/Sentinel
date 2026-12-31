package com.sentinel.backend.command;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface SpringDataDeviceCommandRepository extends JpaRepository<DeviceCommandEntity, UUID> {
    List<DeviceCommandEntity> findAllByDeviceIdOrderByCreatedAtDesc(UUID deviceId);
    List<DeviceCommandEntity> findAllByOrderByCreatedAtDesc();
}
