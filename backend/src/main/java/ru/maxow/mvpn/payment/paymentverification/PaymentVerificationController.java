package ru.maxow.mvpn.payment.paymentverification;

import java.time.OffsetDateTime;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RestController;
import ru.maxow.mvpn.api.PaymentVerificationsApi;
import ru.maxow.mvpn.model.CreateUpdatePaymentVerificationDto;
import ru.maxow.mvpn.model.PageListPaymentVerificationDto;
import ru.maxow.mvpn.model.PaymentVerificationRequestDto;
import ru.maxow.mvpn.model.PaymentVerificationResponseDto;
import ru.maxow.mvpn.model.PaymentVerificationStatsDto;
import ru.maxow.mvpn.model.VerificationStatus;
import ru.maxow.mvpn.payment.PaymentApprovalFacade;

/** REST-адаптер модерации заявок на оплату с уведомлением пользователя после решения. */
@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PaymentVerificationController implements PaymentVerificationsApi {

  PaymentApprovalFacade approvalFacade;
  PaymentVerificationService paymentVerificationService;
  PaymentDecisionNotificationService notificationService;

  @Override
  public PageListPaymentVerificationDto getPaymentVerifications(
      Integer page,
      Integer size,
      List<String> sort,
      VerificationStatus status,
      String fullName,
      OffsetDateTime createdFrom,
      OffsetDateTime createdTo) {
    return paymentVerificationService.getAllAsPage(
        page,
        size,
        sort,
        status,
        fullName,
        createdFrom,
        createdTo);
  }

  @Override
  public PaymentVerificationStatsDto getPaymentVerificationStats() {
    return paymentVerificationService.getPaymentVerificationStats();
  }

  @Override
  public PaymentVerificationResponseDto createPaymentVerification(
      CreateUpdatePaymentVerificationDto createUpdatePaymentVerificationDto) {
    return paymentVerificationService.create(createUpdatePaymentVerificationDto);
  }

  @Override
  public PaymentVerificationResponseDto approvePaymentVerification(
      Long id,
      PaymentVerificationRequestDto paymentVerificationRequestDto) {
    PaymentVerificationResponseDto approved =
        approvalFacade.approve(id, paymentVerificationRequestDto);
    notificationService.notifyDecision(approved);
    return approved;
  }

  @Override
  public PaymentVerificationResponseDto rejectPaymentVerification(
      Long id,
      PaymentVerificationRequestDto paymentVerificationRequestDto) {
    PaymentVerificationResponseDto rejected =
        approvalFacade.reject(id, paymentVerificationRequestDto);
    notificationService.notifyDecision(rejected);
    return rejected;
  }
}
