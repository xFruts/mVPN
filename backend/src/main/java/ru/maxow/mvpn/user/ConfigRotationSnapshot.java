package ru.maxow.mvpn.user;

import java.util.List;
import ru.maxow.mvpn.server.Server;

record ConfigRotationSnapshot(
    Long userId,
    String clientEmail,
    Long telegramId,
    String telegramLanguageCode,
    List<Server> servers
) {
  ConfigRotationSnapshot {
    servers = List.copyOf(servers);
  }
}