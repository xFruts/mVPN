package ru.maxow.mvpn.user;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.maxow.mvpn.telegram.service.TelegramNotificationService;
import ru.maxow.mvpn.util.exception.XuiUnavailableException;
import ru.maxow.mvpn.xui.XuiPanelService;
import ru.maxow.mvpn.xui.config.ConfigCacheService;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ConfigCredentialRotationService {

  ConfigCredentialRotationStore rotationStore;
  XuiPanelService xuiPanelService;
  ConfigCacheService configCacheService;
  TelegramNotificationService notificationService;

  public void rotateForAdmin(Long userId) {
    rotate(userId, true);
  }

  public void rotateForTelegram(Long userId) {
    rotate(userId, false);
  }

  private void rotate(Long userId, boolean notifyUser) {
    ConfigRotationSnapshot snapshot = rotationStore.rotate(userId);
    configCacheService.evict(snapshot.userId());

    XuiUnavailableException firstFailure = null;
    for (var server : snapshot.servers()) {
      try {
        xuiPanelService.deleteClient(server, snapshot.clientEmail());
      } catch (XuiUnavailableException e) {
        log.error("Failed to revoke client on XUI server id={} for user id={}",
            server.getId(), snapshot.userId(), e);
        if (firstFailure == null) {
          firstFailure = e;
        }
      }
    }

    if (notifyUser) {
      notificationService.notifyConfigRotated(
          snapshot.telegramId(), snapshot.telegramLanguageCode(), firstFailure == null);
    }

    if (firstFailure != null) {
      throw new XuiUnavailableException(
          "Configuration was rotated but old access could not be revoked on every server",
          firstFailure);
    }
  }
}