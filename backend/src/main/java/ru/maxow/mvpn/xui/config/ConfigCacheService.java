package ru.maxow.mvpn.xui.config;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import ru.maxow.mvpn.xui.dto.SubscriptionConfigPayload;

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
  private final ConcurrentHashMap<Long, Long> revisions = new ConcurrentHashMap<>();
  // default TTL 16 hours
  private static final long TTL_SECONDS = 16L * 60L * 60L;

  public SubscriptionConfigPayload get(Long userId) {
    Entry entry = cache.get(userId);
    if (entry == null) {
      return null;
    }
    if (Instant.now().isAfter(entry.created.plusSeconds(TTL_SECONDS))) {
      synchronized (this) {
        if (cache.remove(userId, entry)) {
          incrementRevision(userId);
        }
      }
      return null;
    }
    return entry.payload;
  }

  public long getRevision(Long userId) {
    return revisions.getOrDefault(userId, 0L);
  }

  public synchronized void put(Long userId, SubscriptionConfigPayload payload) {
    cache.put(userId, new Entry(payload));
    incrementRevision(userId);
  }

  public synchronized boolean putIfRevision(
      Long userId, SubscriptionConfigPayload payload, long expectedRevision) {
    if (getRevision(userId) != expectedRevision) {
      return false;
    }
    cache.put(userId, new Entry(payload));
    incrementRevision(userId);
    return true;
  }

  public synchronized boolean evictIfRevision(Long userId, long expectedRevision) {
    if (getRevision(userId) != expectedRevision) {
      return false;
    }
    cache.remove(userId);
    incrementRevision(userId);
    return true;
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

  public synchronized void evict(Long userId) {
    cache.remove(userId);
    incrementRevision(userId);
  }

  private void incrementRevision(Long userId) {
    revisions.merge(userId, 1L, Long::sum);
  }
}

