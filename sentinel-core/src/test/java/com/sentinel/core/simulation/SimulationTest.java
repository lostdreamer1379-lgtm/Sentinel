package com.sentinel.core.simulation;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.exception.IllegalStateTransitionException;
import com.sentinel.core.exception.InvalidDomainStateException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Simulation")
class SimulationTest {

    private final DeviceId deviceId = DeviceId.generate();

    @Nested
    @DisplayName("creation")
    class Creation {

        @Test
        @DisplayName("creates in CREATED status")
        void createsInCreatedStatus() {
            Simulation simulation = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);

            assertThat(simulation.status()).isEqualTo(SimulationStatus.CREATED);
            assertThat(simulation.generatedCount()).isZero();
        }

        @Test
        @DisplayName("rejects a zero or negative interval")
        void rejectsNonPositiveInterval() {
            assertThatThrownBy(() -> Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ZERO, null))
                    .isInstanceOf(InvalidDomainStateException.class);
        }

        @Test
        @DisplayName("rejects an interval below the minimum safety floor")
        void rejectsTooSmallInterval() {
            assertThatThrownBy(() -> Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofMillis(50), null))
                    .isInstanceOf(InvalidDomainStateException.class)
                    .hasMessageContaining("100ms");
        }

        @Test
        @DisplayName("accepts an optional random seed")
        void acceptsRandomSeed() {
            Simulation simulation = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), 42L);

            assertThat(simulation.randomSeed()).hasValue(42L);
        }
    }

    @Nested
    @DisplayName("lifecycle transitions")
    class LifecycleTransitions {

        @Test
        @DisplayName("start() moves CREATED to RUNNING and sets startedAt")
        void startMovesToRunning() {
            Simulation simulation = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);

            simulation.start();

            assertThat(simulation.status()).isEqualTo(SimulationStatus.RUNNING);
            assertThat(simulation.startedAt()).isPresent();
        }

        @Test
        @DisplayName("cannot start a simulation that is not CREATED")
        void cannotStartTwice() {
            Simulation simulation = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);
            simulation.start();

            assertThatThrownBy(simulation::start).isInstanceOf(IllegalStateTransitionException.class);
        }

        @Test
        @DisplayName("pause() then resume() returns to RUNNING")
        void pauseThenResume() {
            Simulation simulation = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);
            simulation.start();

            simulation.pause();
            assertThat(simulation.status()).isEqualTo(SimulationStatus.PAUSED);

            simulation.resume();
            assertThat(simulation.status()).isEqualTo(SimulationStatus.RUNNING);
        }

        @Test
        @DisplayName("cannot pause a simulation that is not RUNNING")
        void cannotPauseUnstartedSimulation() {
            Simulation simulation = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);

            assertThatThrownBy(simulation::pause).isInstanceOf(IllegalStateTransitionException.class);
        }

        @Test
        @DisplayName("stop() works from RUNNING")
        void stopFromRunning() {
            Simulation simulation = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);
            simulation.start();

            simulation.stop();

            assertThat(simulation.status()).isEqualTo(SimulationStatus.STOPPED);
            assertThat(simulation.stoppedAt()).isPresent();
        }

        @Test
        @DisplayName("stop() works from PAUSED")
        void stopFromPaused() {
            Simulation simulation = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);
            simulation.start();
            simulation.pause();

            simulation.stop();

            assertThat(simulation.status()).isEqualTo(SimulationStatus.STOPPED);
        }

        @Test
        @DisplayName("cannot stop a simulation that was never started")
        void cannotStopUnstartedSimulation() {
            Simulation simulation = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);

            assertThatThrownBy(simulation::stop).isInstanceOf(IllegalStateTransitionException.class);
        }

        @Test
        @DisplayName("a stopped simulation cannot be resumed")
        void stoppedIsTerminal() {
            Simulation simulation = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);
            simulation.start();
            simulation.stop();

            assertThatThrownBy(simulation::resume).isInstanceOf(IllegalStateTransitionException.class);
            assertThatThrownBy(simulation::start).isInstanceOf(IllegalStateTransitionException.class);
        }

        @Test
        @DisplayName("fail() is allowed from CREATED, RUNNING or PAUSED")
        void failAllowedFromNonTerminalStates() {
            Simulation fromCreated = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);
            fromCreated.fail();
            assertThat(fromCreated.status()).isEqualTo(SimulationStatus.FAILED);

            Simulation fromRunning = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);
            fromRunning.start();
            fromRunning.fail();
            assertThat(fromRunning.status()).isEqualTo(SimulationStatus.FAILED);
        }

        @Test
        @DisplayName("fail() is rejected once the simulation is already terminal")
        void failRejectedWhenAlreadyTerminal() {
            Simulation simulation = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);
            simulation.start();
            simulation.stop();

            assertThatThrownBy(simulation::fail).isInstanceOf(IllegalStateTransitionException.class);
        }
    }

    @Nested
    @DisplayName("configuration changes")
    class ConfigurationChanges {

        @Test
        @DisplayName("changeScenario updates the scenario type")
        void changesScenario() {
            Simulation simulation = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);

            simulation.changeScenario(ScenarioType.TEMPERATURE_SPIKE);

            assertThat(simulation.scenarioType()).isEqualTo(ScenarioType.TEMPERATURE_SPIKE);
        }

        @Test
        @DisplayName("changeInterval rolls back on validation failure")
        void changeIntervalRollsBackOnFailure() {
            Simulation simulation = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);

            assertThatThrownBy(() -> simulation.changeInterval(Duration.ZERO)).isInstanceOf(InvalidDomainStateException.class);

            assertThat(simulation.interval()).isEqualTo(Duration.ofSeconds(1));
        }
    }

    @Nested
    @DisplayName("tick outcome recording")
    class TickOutcomeRecording {

        @Test
        @DisplayName("PROCESSED increments both generated and processed counts")
        void processedIncrementsBoth() {
            Simulation simulation = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);

            simulation.recordTickOutcome(Simulation.TickOutcome.PROCESSED);

            assertThat(simulation.generatedCount()).isEqualTo(1);
            assertThat(simulation.processedCount()).isEqualTo(1);
            assertThat(simulation.failedCount()).isZero();
        }

        @Test
        @DisplayName("FAILED increments generated and failed, not processed")
        void failedIncrementsGeneratedAndFailed() {
            Simulation simulation = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);

            simulation.recordTickOutcome(Simulation.TickOutcome.FAILED);

            assertThat(simulation.generatedCount()).isEqualTo(1);
            assertThat(simulation.failedCount()).isEqualTo(1);
            assertThat(simulation.processedCount()).isZero();
        }

        @Test
        @DisplayName("DUPLICATE increments only generated")
        void duplicateIncrementsOnlyGenerated() {
            Simulation simulation = Simulation.create(deviceId, ScenarioType.NORMAL_OPERATION, Duration.ofSeconds(1), null);

            simulation.recordTickOutcome(Simulation.TickOutcome.DUPLICATE);

            assertThat(simulation.generatedCount()).isEqualTo(1);
            assertThat(simulation.processedCount()).isZero();
            assertThat(simulation.failedCount()).isZero();
        }
    }
}
