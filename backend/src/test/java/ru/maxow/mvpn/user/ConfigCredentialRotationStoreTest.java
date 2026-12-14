package ru.maxow.mvpn.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.maxow.mvpn.server.Server;
import ru.maxow.mvpn.subscription.SubscriptionRepository;

@ExtendWith(MockitoExtension.class)
class ConfigCredentialRotationStoreTest {

  @Mock
  private UserRepository userRepository;

  @Mock
  private SubscriptionRepository subscriptionRepository;

  private ConfigCredentialRotationStore rotationStore;
  private User user;
  private UUID previousXuiId;
  private UUID previousXuiSubscription;
  private UUID previousVerificationCode;

  @BeforeEach
  void setUp() {
    rotationStore = new ConfigCredentialRotationStore(userRepository, subscriptionRepository);
    user = new User();
    user.setId(8L);
    user.setFullName("vpn-user");
    user.setUserTelegramId(123L);
    user.setTelegramLanguageCode("ru");
    previousXuiId = UUID.randomUUID();
    previousXuiSubscription = UUID.randomUUID();
    previousVerificationCode = UUID.randomUUID();
    user.setXuiId(previousXuiId);
    user.setXuiSubscription(previousXuiSubscription);
    user.setVerificationCode(previousVerificationCode);
  }

  @Test
  void rotateReplacesBothCredentialsAndSnapshotsEveryPreviouslyAssignedServer() {
    Server firstServer = new Server();
    firstServer.setId(1L);
    Server historicalServer = new Server();
    historicalServer.setId(2L);
    when(userRepository.findByIdForUpdate(8L)).thenReturn(Optional.of(user));
    when(userRepository.existsByVerificationCode(org.mockito.ArgumentMatchers.any()))
        .thenReturn(false);
    when(subscriptionRepository.findAllServersByUserId(8L))
        .thenReturn(List.of(firstServer, historicalServer));

    ConfigRotationSnapshot snapshot = rotationStore.rotate(8L);

    assertThat(user.getXuiId()).isNotEqualTo(previousXuiId);
    assertThat(user.getXuiSubscription()).isNotEqualTo(previousXuiSubscription);
    assertThat(user.getVerificationCode()).isNotEqualTo(previousVerificationCode);
    assertThat(snapshot.userId()).isEqualTo(8L);
    assertThat(snapshot.clientEmail()).isEqualTo("vpn-user");
    assertThat(snapshot.telegramId()).isEqualTo(123L);
    assertThat(snapshot.telegramLanguageCode()).isEqualTo("ru");
    assertThat(snapshot.servers()).containsExactly(firstServer, historicalServer);
    verify(userRepository).saveAndFlush(user);
  }
}