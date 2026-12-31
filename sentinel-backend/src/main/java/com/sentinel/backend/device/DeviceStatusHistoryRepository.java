package com.sentinel.backend.device;

import org.springframework.data.jpa.repository.JpaRepository;

interface DeviceStatusHistoryRepository extends JpaRepository<DeviceStatusHistoryEntity, Long> {
}
