package ru.maxow.mvpn.telegram.monitoring;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TelegramApiAvailabilityMonitorTest {

  @Mock
  private TelegramApiProbe telegramApiProbe;

  private SimpleMeterRegistry meterRegistry;
  private TelegramApiAvailabilityMonitor monitor;

  @BeforeEach
  void setUp() {
    meterRegistry = new SimpleMeterRegistry();
    monitor = new TelegramApiAvailabilityMonitor(telegramApiProbe, meterRegistry);
  }

  @Test
  void shouldRecordSuccessfulApiCheck() throws TelegramApiException {
    monitor.checkAvailability();

    assertThat(availability()).isEqualTo(1.0);
    assertThat(lastSuccessfulCheck()).isPositive();
    assertThat(failedChecks()).isZero();
    verify(telegramApiProbe).check();
  }

  @Test
  void shouldRecordFailureAndRecoverAfterNextSuccessfulCheck() throws TelegramApiException {
    doThrow(new TelegramApiException("network unavailable"))
        .doNothing()
        .when(telegramApiProbe)
        .check();

    monitor.checkAvailability();

    assertThat(availability()).isZero();
    assertThat(failedChecks()).isEqualTo(1.0);

    monitor.checkAvailability();

    assertThat(availability()).isEqualTo(1.0);
    assertThat(lastSuccessfulCheck()).isPositive();
    assertThat(failedChecks()).isEqualTo(1.0);
  }

  private double availability() {
    return meterRegistry.get("telegram.api.available").gauge().value();
  }

  private double lastSuccessfulCheck() {
    return meterRegistry.get("telegram.api.last.success.timestamp").gauge().value();
  }

  private double failedChecks() {
    return meterRegistry.get("telegram.api.probe.failures").counter().count();
  }
}