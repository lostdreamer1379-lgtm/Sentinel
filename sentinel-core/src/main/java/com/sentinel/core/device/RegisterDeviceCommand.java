package com.sentinel.core.device;

import java.util.Set;

/**
 * Input to {@link DeviceManagementService#registerDevice}.
 *
 * <p>A dedicated command object rather than passing five positional
 * parameters: it names each field at the call site (self-documenting), and
 * it is the natural place to grow new optional registration fields later
 * without changing the service method's signature. Deliberately distinct
 * from a web-layer DTO (e.g. a future {@code DeviceRegistrationRequest} in
 * sentinel-backend) — this type has no Jackson or validation annotations
 * because sentinel-core must not depend on them; request-level validation
 * (e.g. "name must be present in the JSON body") happens in the web layer,
 * while *domain* validation (e.g. "name must not be blank") happens inside
 * {@link Device#register}.
 */
public record RegisterDeviceCommand(
        String name,
        String description,
        DeviceType deviceType,
        String location,
        Set<String> tags
) {
}
