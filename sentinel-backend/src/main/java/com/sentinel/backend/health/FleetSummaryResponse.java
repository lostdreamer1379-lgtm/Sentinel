package com.sentinel.backend.health;

/**
 * API response shape for the dashboard's fleet summary cards (online/
 * offline/pending/disabled counts and average health). This is
 * deliberately computed from real {@code Device}/{@code DeviceHealth} data
 * by {@link HealthController}, never hardcoded or estimated — see the
 * product brief's repeated "never hardcode device statistics" rule
 * (Section 15).
 */
public record FleetSummaryResponse(
        int totalActiveDevices,
        int onlineCount,
        int offlineCount,
        int pendingCount,
        double averageHealthScore
) {
}
