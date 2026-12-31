package com.sentinel.backend.device;

/**
 * Persistence-side mirror of {@code com.sentinel.core.device.DeviceStatus}.
 *
 * <p>A reasonable question: why not just reuse the domain enum directly
 * with {@code @Enumerated(EnumType.STRING)}? Because that would make
 * sentinel-core's domain enum carry a JPA-driven constraint (its constant
 * names become part of the database schema contract) even though
 * sentinel-core has zero JPA dependency by design. Keeping a distinct,
 * structurally identical enum here, converted via {@link DeviceMapper},
 * means the domain enum stays free to evolve independently of what's
 * stored in the `status` column — at the cost of this explicit mapping
 * step, which is a cost worth paying for the boundary it preserves.</p>
 */
public enum DeviceStatusJpa {
    PENDING,
    ONLINE,
    OFFLINE,
    DISABLED,
    ARCHIVED
}
