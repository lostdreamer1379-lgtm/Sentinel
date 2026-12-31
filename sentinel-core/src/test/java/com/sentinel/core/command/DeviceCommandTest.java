package com.sentinel.core.command;

import com.sentinel.core.device.DeviceId;
import com.sentinel.core.exception.InvalidDomainStateException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DeviceCommandTest {
    @Test
    void submitAndCompleteAcceptedCommand() {
        DeviceCommand command = DeviceCommand.submit(
                DeviceId.generate(), DeviceCommandType.REQUEST_DIAGNOSTICS, Map.of());

        assertThat(command.status()).isEqualTo(DeviceCommandStatus.ACCEPTED);
        command.markExecuted("status=ONLINE", Instant.now());
        assertThat(command.status()).isEqualTo(DeviceCommandStatus.EXECUTED);
        assertThat(command.response()).hasValueSatisfying(response ->
                assertThat(response).contains("ONLINE"));
    }

    @Test
    void validatesReportingIntervalParameter() {
        assertThatThrownBy(() -> DeviceCommand.submit(
                DeviceId.generate(), DeviceCommandType.CHANGE_REPORTING_INTERVAL, Map.of()))
                .isInstanceOf(InvalidDomainStateException.class);

        assertThatThrownBy(() -> DeviceCommand.submit(
                DeviceId.generate(), DeviceCommandType.CHANGE_REPORTING_INTERVAL,
                Map.of("intervalMillis", "50")))
                .isInstanceOf(InvalidDomainStateException.class);
    }

    @Test
    void terminalCommandCannotBeCompletedTwice() {
        DeviceCommand command = DeviceCommand.submit(
                DeviceId.generate(), DeviceCommandType.REQUEST_STATUS, Map.of());
        command.markExecuted("device is online", Instant.now());

        assertThatThrownBy(() -> command.markFailed("late failure", Instant.now()))
                .isInstanceOf(InvalidDomainStateException.class);
    }
}
