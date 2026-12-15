package ru.maxow.mvpn.broadcast;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.LinkedHashSet;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.maxow.mvpn.model.BroadcastFailureDto;
import ru.maxow.mvpn.model.BroadcastRequestDto;
import ru.maxow.mvpn.model.TargetAudience;
import ru.maxow.mvpn.model.UserRole;
import ru.maxow.mvpn.telegram.adapter.TelegramSenderService;
import ru.maxow.mvpn.user.User;
import ru.maxow.mvpn.user.UserService;

@ExtendWith(MockitoExtension.class)
@DisplayName("BroadcastService - unit tests")
class BroadcastServiceTest {

  @Mock
  private UserService userService;

  @Mock
  private TelegramSenderService senderService;

  @InjectMocks
  private BroadcastService broadcastService;

  @Test
  @DisplayName("Returns a success count after Telegram accepts the message")
  void shouldReportSuccessfulTelegramDelivery() {
    User user = user(11L, 123L);
    when(userService.findAll()).thenReturn(List.of(user));
    when(senderService.trySendMessage("123", "Maintenance", null)).thenReturn(true);

    var response = broadcastService.sendBroadcast(request(TargetAudience.ALL));

    assertThat(response.getRecipientsCount()).isEqualTo(1);
    assertThat(response.getMessagesSent()).isEqualTo(1);
    assertThat(response.getMessagesFailed()).isZero();
    assertThat(response.getFailedRecipients()).isEmpty();
  }

  @Test
  @DisplayName("Reports Telegram delivery and missing Telegram ID failures")
  void shouldReportTelegramAndMissingIdFailures() {
    User telegramFailure = user(21L, 456L);
    User withoutTelegramId = user(22L, null);
    when(userService.findAll()).thenReturn(List.of(telegramFailure, withoutTelegramId));
    when(senderService.trySendMessage("456", "Maintenance", null)).thenReturn(false);

    var response = broadcastService.sendBroadcast(request(TargetAudience.ALL));

    assertThat(response.getRecipientsCount()).isEqualTo(2);
    assertThat(response.getMessagesSent()).isZero();
    assertThat(response.getMessagesFailed()).isEqualTo(2);
    assertThat(response.getFailedRecipients())
        .extracting(BroadcastFailureDto::getFailureReason)
        .containsExactly(
            BroadcastFailureDto.FailureReasonEnum.TELEGRAM_DELIVERY_FAILED,
            BroadcastFailureDto.FailureReasonEnum.TELEGRAM_ID_NOT_LINKED);
    assertThat(response.getFailedRecipients())
        .extracting(BroadcastFailureDto::getUserId)
        .containsExactly(21L, 22L);
    verify(senderService, never()).trySendMessage("null", "Maintenance", null);
  }

  @Test
  @DisplayName("Includes unknown custom user IDs in the failure report")
  void shouldReportUnknownCustomUserIds() {
    BroadcastRequestDto request = request(TargetAudience.CUSTOM_LIST);
    request.setCustomUserIds(new LinkedHashSet<>(List.of(31L, 999L)));
    User knownUser = user(31L, 123L);
    when(userService.getUsersByIds(List.of(31L, 999L)))
        .thenReturn(List.of(knownUser));
    when(senderService.trySendMessage("123", "Maintenance", null)).thenReturn(true);

    var response = broadcastService.sendBroadcast(request);

    assertThat(response.getRecipientsCount()).isEqualTo(2);
    assertThat(response.getMessagesSent()).isEqualTo(1);
    assertThat(response.getMessagesFailed()).isEqualTo(1);
    BroadcastFailureDto failedRecipient = response.getFailedRecipients().getFirst();
    assertThat(failedRecipient.getTelegramId()).isNull();
    assertThat(failedRecipient.getUserId()).isEqualTo(999L);
    assertThat(failedRecipient.getFailureReason())
        .isEqualTo(BroadcastFailureDto.FailureReasonEnum.USER_NOT_FOUND);
  }

  @Test
  @DisplayName("Selects recipients by role")
  void shouldSelectRoleRecipients() {
    when(userService.getUsersByRole(UserRole.REGULAR)).thenReturn(List.of());

    var response = broadcastService.sendBroadcast(request(TargetAudience.REGULAR));

    assertThat(response.getRecipientsCount()).isZero();
    assertThat(response.getMessagesSent()).isZero();
    assertThat(response.getMessagesFailed()).isZero();
    verify(userService).getUsersByRole(UserRole.REGULAR);
  }

  @Test
  @DisplayName("Maps the VIP audience to the SPECIAL user role")
  void shouldSelectSpecialRoleForVipAudience() {
    when(userService.getUsersByRole(UserRole.SPECIAL)).thenReturn(List.of());

    broadcastService.sendBroadcast(request(TargetAudience.VIP));

    verify(userService).getUsersByRole(UserRole.SPECIAL);
  }

  @Test
  @DisplayName("Reports remaining recipients when the sending thread is interrupted")
  void shouldReportInterruptedDelivery() {
    User user = user(41L, 789L);
    when(userService.findAll()).thenReturn(List.of(user));
    Thread.currentThread().interrupt();

    try {
      var response = broadcastService.sendBroadcast(request(TargetAudience.ALL));

      assertThat(response.getMessagesSent()).isZero();
      assertThat(response.getMessagesFailed()).isEqualTo(1);
      assertThat(response.getFailedRecipients().getFirst().getFailureReason())
          .isEqualTo(BroadcastFailureDto.FailureReasonEnum.DELIVERY_INTERRUPTED);
      verify(senderService, never()).trySendMessage("789", "Maintenance", null);
    } finally {
      Thread.interrupted();
    }
  }

  private BroadcastRequestDto request(TargetAudience audience) {
    BroadcastRequestDto request = new BroadcastRequestDto();
    request.setMessage("Maintenance");
    request.setTargetAudience(audience);
    return request;
  }

  private User user(Long id, Long telegramId) {
    User user = new User();
    user.setId(id);
    user.setUserTelegramId(telegramId);
    user.setFullName("User " + id);
    user.setTelegramUsername("user" + id);
    return user;
  }
}
