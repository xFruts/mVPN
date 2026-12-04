package ru.maxow.mvpn.payment.paymentverification;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import ru.maxow.mvpn.model.PaymentVerificationResponseDto;
import ru.maxow.mvpn.model.VerificationStatus;
import ru.maxow.mvpn.telegram.service.TelegramNotificationService;
import ru.maxow.mvpn.user.UserRepository;

/** Уведомляет пользователя после фиксации результата модерации заявки. */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PaymentDecisionNotificationService {

  UserRepository userRepository;
  TelegramNotificationService notificationService;

  /** Отправляет результат проверки после завершения транзакции администратора. */
  public void notifyDecision(PaymentVerificationResponseDto verification) {
    if (verification.getUserId() == null) {
      return;
    }
    userRepository.findById(verification.getUserId()).ifPresent(user -> {
      if (verification.getStatus() == VerificationStatus.APPROVED) {
        notificationService.notifyPaymentApproved(user, verification.getPaidUntilDate());
      } else if (verification.getStatus() == VerificationStatus.REJECTED) {
        notificationService.notifyPaymentRejected(user, verification.getAdminComment());
      }
    });
  }
}