package ru.maxow.mvpn.payment.paymentverification;

import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.maxow.mvpn.model.PaymentVerificationResponseDto;
import ru.maxow.mvpn.model.VerificationStatus;
import ru.maxow.mvpn.telegram.service.TelegramNotificationService;
import ru.maxow.mvpn.user.User;
import ru.maxow.mvpn.user.UserRepository;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Payment decision notifications")
class PaymentDecisionNotificationServiceTest {

  @Mock
  private UserRepository userRepository;

  @Mock
  private TelegramNotificationService notificationService;

  @InjectMocks
  private PaymentDecisionNotificationService decisionNotificationService;

  @Test
  @DisplayName("Notifies the user after payment approval")
  void shouldNotifyUserWhenPaymentIsApproved() {
    User user = new User();
    PaymentVerificationResponseDto verification = new PaymentVerificationResponseDto();
    verification.setUserId(22L);
    verification.setStatus(VerificationStatus.APPROVED);
    verification.setPaidUntilDate(LocalDate.of(2027, 1, 15));
    when(userRepository.findById(22L)).thenReturn(Optional.of(user));

    decisionNotificationService.notifyDecision(verification);

    verify(notificationService).notifyPaymentApproved(user, LocalDate.of(2027, 1, 15));
  }

  @Test
  @DisplayName("Notifies the user after payment rejection")
  void shouldNotifyUserWhenPaymentIsRejected() {
    User user = new User();
    PaymentVerificationResponseDto verification = new PaymentVerificationResponseDto();
    verification.setUserId(22L);
    verification.setStatus(VerificationStatus.REJECTED);
    verification.setAdminComment("Receipt is unreadable");
    when(userRepository.findById(22L)).thenReturn(Optional.of(user));

    decisionNotificationService.notifyDecision(verification);

    verify(notificationService).notifyPaymentRejected(user, "Receipt is unreadable");
  }
}