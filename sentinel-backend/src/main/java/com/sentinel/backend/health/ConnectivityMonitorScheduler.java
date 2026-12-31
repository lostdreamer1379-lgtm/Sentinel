package com.sentinel.backend.health;

import com.sentinel.core.health.ConnectivityMonitor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

/**
 * Drives {@link ConnectivityMonitor#sweep} on a fixed schedule using
 * Spring's {@code @Scheduled}, rather than a hand-rolled
 * {@code ScheduledExecutorService} like {@code SimulationRunner}
 * (sentinel-backend's simulation package).
 *
 * <p>This is a deliberate choice, not an inconsistency: {@code
 * SimulationRunner} needs a dynamic, per-simulation number of
 * independently start/stop/pause-able scheduled tasks — exactly the kind
 * of thing {@code @Scheduled} (one fixed method, one fixed schedule,
 * configured at startup) cannot express. The connectivity sweep is the
 * opposite: one single recurring task for the whole application's
 * lifetime, with no per-entity start/stop semantics at all — precisely
 * what {@code @Scheduled} is for, and reaching for a second hand-rolled
 * executor here would just be duplicating Spring's own scheduling
 * infrastructure for no benefit. See Section 8's "Prefer the simpler
 * reliable solution" and apply the same judgment to infrastructure choices
 * as to API design.</p>
 *
 * <p>Enabling {@code @Scheduled} application-wide requires
 * {@code @EnableScheduling} on a configuration class — see
 * {@code HealthBeanConfig}.</p>
 */
@Component
public class ConnectivityMonitorScheduler {

    private static final Logger log = LoggerFactory.getLogger(ConnectivityMonitorScheduler.class);

    private final ConnectivityMonitor connectivityMonitor;

    public ConnectivityMonitorScheduler(ConnectivityMonitor connectivityMonitor) {
        this.connectivityMonitor = connectivityMonitor;
    }

    /**
     * Runs every 30 seconds. Chosen relative to
     * {@link ConnectivityMonitor#DEFAULT_HEARTBEAT_TIMEOUT} (2 minutes): a
     * device that misses its heartbeat window is detected within, at
     * most, one sweep interval of the deadline passing, which keeps the
     * dashboard's online/offline counts reasonably current without
     * sweeping so often that it adds meaningful load for no benefit.
     */
    @Scheduled(fixedDelay = 30_000)
    public void sweep() {
        try {
            int transitioned = connectivityMonitor.sweep(Instant.now());
            if (transitioned > 0) {
                log.info("Connectivity sweep marked {} device(s) offline", transitioned);
            }
        } catch (Exception ex) {
            // A failed sweep should not prevent the next scheduled sweep from running, and
            // @Scheduled already isolates one invocation's exception from cancelling future ones -
            // this catch is for clean logging, not failure isolation @Scheduled doesn't already
            // provide.
            log.error("Connectivity sweep failed", ex);
        }
    }
}
