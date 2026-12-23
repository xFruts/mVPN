package ru.maxow.mvpn.telegram.monitoring;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@Slf4j
@Component
@ConditionalOnProperty(prefix = "bot", name = "enabled", havingValue = "true")
public class TelegramApiAvailabilityMonitor {

  private static final double UNKNOWN_STATUS = -1.0;
  private static final double AVAILABLE_STATUS = 1.0;
  private static final double UNAVAILABLE_STATUS = 0.0;

  private final TelegramApiProbe telegramApiProbe;
  private final AtomicReference<Double> availability =
      new AtomicReference<>(UNKNOWN_STATUS);
  private final AtomicLong lastSuccessfulCheckMillis = new AtomicLong();
  private final Counter failedChecks;

  public TelegramApiAvailabilityMonitor(
      TelegramApiProbe telegramApiProbe,
      MeterRegistry meterRegistry
  ) {
    this.telegramApiProbe = telegramApiProbe;
    this.failedChecks = Counter.builder("telegram.api.probe.failures")
        .description("Number of failed Telegram Bot API availability checks")
        .register(meterRegistry);

    Gauge.builder("telegram.api.available", availability, AtomicReference::get)
        .description("Telegram Bot API availability: 1=available, 0=unavailable, -1=unknown")
        .register(meterRegistry);
    Gauge.builder("telegram.api.last.success.timestamp", lastSuccessfulCheckMillis,
            timestamp -> timestamp.get() / 1000.0)
        .description("Unix timestamp in seconds of the last successful Telegram API check")
        .register(meterRegistry);
  }

  @Scheduled(fixedDelayString = "${bot.health-check-interval-ms:60000}")
  void checkAvailability() {
    try {
      telegramApiProbe.check();
      lastSuccessfulCheckMillis.set(System.currentTimeMillis());
      double previousStatus = availability.getAndSet(AVAILABLE_STATUS);
      if (previousStatus != AVAILABLE_STATUS) {
        log.info("Telegram Bot API connectivity restored");
      }
    } catch (TelegramApiException | RuntimeException e) {
      failedChecks.increment();
      double previousStatus = availability.getAndSet(UNAVAILABLE_STATUS);
      if (previousStatus != UNAVAILABLE_STATUS) {
        log.warn("Telegram Bot API is unavailable: {}", e.getClass().getSimpleName());
      }
    }
  }
}