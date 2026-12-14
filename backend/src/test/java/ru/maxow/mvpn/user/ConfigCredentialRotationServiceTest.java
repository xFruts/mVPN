package ru.maxow.mvpn.user;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.maxow.mvpn.server.Server;
import ru.maxow.mvpn.telegram.service.TelegramNotificationService;
import ru.maxow.mvpn.util.exception.XuiUnavailableException;
import ru.maxow.mvpn.xui.XuiPanelService;
import ru.maxow.mvpn.xui.config.ConfigCacheService;

@ExtendWith(MockitoExtension.class)
class ConfigCredentialRotationServiceTest {

  @Mock
  private ConfigCredentialRotationStore rotationStore;

  @Mock
  private XuiPanelService xuiPanelService;

  @Mock
  private ConfigCacheService configCacheService;

  @Mock
  private TelegramNotificationService notificationService;

  private ConfigCredentialRotationService rotationService;
  private Server currentServer;
  private Server historicalServer;

  @BeforeEach
  void setUp() {
    rotationService = new ConfigCredentialRotationService(
        rotationStore, xuiPanelService, configCacheService, notificationService);
    currentServer = new Server();
    currentServer.setId(1L);
    historicalServer = new Server();
    historicalServer.setId(2L);
    when(rotationStore.rotate(8L)).thenReturn(new ConfigRotationSnapshot(
        8L, "vpn-user", 123L, "ru", List.of(currentServer, historicalServer)));
  }

  @Test
  void adminRotationRevokesAllClientsEvictsCacheAndNotifiesUser() {
    rotationService.rotateForAdmin(8L);

    verify(configCacheService).evict(8L);
    verify(xuiPanelService).deleteClient(currentServer, "vpn-user");
    verify(xuiPanelService).deleteClient(historicalServer, "vpn-user");
    verify(notificationService).notifyConfigRotated(123L, "ru", true);
  }

  @Test
  void telegramRotationDoesNotSendDuplicateNotification() {
    rotationService.rotateForTelegram(8L);

    verify(xuiPanelService).deleteClient(currentServer, "vpn-user");
    verify(xuiPanelService).deleteClient(historicalServer, "vpn-user");
    verifyNoInteractions(notificationService);
  }

  @Test
  void adminRotationContinuesRevocationAndNotifiesAfterPartialFailure() {
    doThrow(new XuiUnavailableException("unavailable"))
        .when(xuiPanelService).deleteClient(currentServer, "vpn-user");

    assertThatThrownBy(() -> rotationService.rotateForAdmin(8L))
        .isInstanceOf(XuiUnavailableException.class)
        .hasMessageContaining("could not be revoked");

    verify(xuiPanelService).deleteClient(historicalServer, "vpn-user");
    verify(configCacheService).evict(8L);
    verify(notificationService).notifyConfigRotated(123L, "ru", false);
  }
}