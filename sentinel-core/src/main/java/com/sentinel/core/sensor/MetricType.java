package com.sentinel.core.sensor;

/**
 * The physical (or logical) quantity a {@link Sensor} measures.
 *
 * <p>{@link #CUSTOM} is the deliberate extension point: the product
 * requirement is that a user must be able to register a brand-new kind of
 * device and sensor through the UI with zero source code changes. A fixed
 * enum cannot be extended at runtime, so {@code CUSTOM} paired with the
 * sensor's free-text {@code name} and {@code unit} fields is how Sentinel
 * supports metrics it was never explicitly coded to know about, while still
 * getting type safety and sensible defaults for the metrics it does know.</p>
 */
public enum MetricType {
    TEMPERATURE("°C"),
    HUMIDITY("%"),
    PRESSURE("hPa"),
    VOLTAGE("V"),
    CURRENT("A"),
    POWER("W"),
    BATTERY_PERCENTAGE("%"),
    VIBRATION("mm/s"),
    CO2("ppm"),
    CUSTOM("");

    private final String defaultUnit;

    MetricType(String defaultUnit) {
        this.defaultUnit = defaultUnit;
    }

    /**
     * The conventional unit for this metric type, used to pre-fill the
     * sensor registration form. A user may override it, which matters most
     * for {@link #CUSTOM} where there is no sensible default.
     */
    public String defaultUnit() {
        return defaultUnit;
    }
}
