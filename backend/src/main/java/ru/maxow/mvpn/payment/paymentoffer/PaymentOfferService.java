package ru.maxow.mvpn.payment.paymentoffer;

import java.util.List;
import ru.maxow.mvpn.model.CreatePaymentOfferRequestDto;

/** Управляет предложениями до создания пользователем заявки на проверку оплаты. */
public interface PaymentOfferService {

  /** Сохраняет условия и возвращает получателей для доставки вне транзакции. */
  List<PaymentOfferDelivery> createOffers(CreatePaymentOfferRequestDto request);

  /** Проверяет владельца callback и создаёт не более одной заявки на срок подписки. */
  PaymentReportResult reportPayment(Long offerId, Long telegramId);
}