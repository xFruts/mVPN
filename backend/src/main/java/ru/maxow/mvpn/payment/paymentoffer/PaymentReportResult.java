package ru.maxow.mvpn.payment.paymentoffer;

/** Результат проверки владельца и состояния callback об оплате. */
public enum PaymentReportResult {
  CREATED,
  ALREADY_REPORTED,
  EXISTING_VERIFICATION,
  EXPIRED,
  NOT_AVAILABLE
}