package ru.maxow.mvpn.xui.config;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import ru.maxow.mvpn.xui.dto.SubscriptionConfigPayload;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ConfigCacheService {
  private static class Entry {
    final SubscriptionConfigPayload payload;
    final Instant created;

    Entry(SubscriptionConfigPayload payload) {
      this.payload = payload;
      this.created = Instant.now();
    }
  }

  private final ConcurrentHashMap<Long, Entry> cache = new ConcurrentHashMap<>();
  // default TTL 16 hours
  private static final long TTL_SECONDS = 16L * 60L * 60L;

  public SubscriptionConfigPayload get(Long userId) {
    Entry e = cache.get(userId);
    if (e == null) return null;
    if (Instant.now().isAfter(e.created.plusSeconds(TTL_SECONDS))) {
      cache.remove(userId);
      return null;
    }
    return e.payload;
  }

  public void put(Long userId, SubscriptionConfigPayload payload) {
    evict(userId);
    cache.put(userId, new Entry(payload));
  }

  public void evict(Long userId) {
    cache.remove(userId);
  }

  public void evictAfterCommit(List<Long> userIds) {
    List<Long> affectedUserIds = List.copyOf(userIds);
    if (affectedUserIds.isEmpty()) {
      return;
    }

    Runnable eviction = () -> affectedUserIds.forEach(this::evict);
    if (!TransactionSynchronizationManager.isSynchronizationActive()) {
      eviction.run();
      return;
    }

    TransactionSynchronizationManager.registerSynchronization(
        new TransactionSynchronization() {
          @Override
          public void afterCommit() {
            eviction.run();
          }
        });
  }
}

