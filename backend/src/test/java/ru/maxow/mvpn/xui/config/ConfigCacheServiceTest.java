package ru.maxow.mvpn.xui.config;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import ru.maxow.mvpn.server.SubscriptionFormat;
import ru.maxow.mvpn.xui.dto.SubscriptionConfigPayload;

import static org.assertj.core.api.Assertions.assertThat;

class ConfigCacheServiceTest {

  private final ConfigCacheService cacheService = new ConfigCacheService();
  private final SubscriptionConfigPayload payload =
      new SubscriptionConfigPayload("body", SubscriptionFormat.VLESS, null);

  @Test
  void shouldEvictAffectedUsersAfterCommit() {
    cacheService.put(1L, payload);
    TransactionSynchronizationManager.initSynchronization();
    try {
      cacheService.evictAfterCommit(List.of(1L));
      assertThat(cacheService.get(1L)).isEqualTo(payload);

      for (TransactionSynchronization synchronization
          : TransactionSynchronizationManager.getSynchronizations()) {
        synchronization.afterCommit();
      }

      assertThat(cacheService.get(1L)).isNull();
    } finally {
      TransactionSynchronizationManager.clearSynchronization();
    }
  }
}