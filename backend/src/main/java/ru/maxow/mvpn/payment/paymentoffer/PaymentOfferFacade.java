package ru.maxow.mvpn.payment.paymentoffer;

import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import ru.maxow.mvpn.model.CreatePaymentOfferRequestDto;
import ru.maxow.mvpn.model.PaymentOfferCreationResponseDto;
import ru.maxow.mvpn.telegram.service.TelegramNotificationService;

/** Отделяет фиксацию предложений от сетевой доставки Telegram-сообщений. */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PaymentOfferFacade {

  PaymentOfferService paymentOfferService;
  TelegramNotificationService notificationService;

  /** Доставляет предложения и возвращает список пользователей для повтора отправки. */
  public PaymentOfferCreationResponseDto createOffers(CreatePaymentOfferRequestDto request) {
    List<PaymentOfferDelivery> offers = paymentOfferService.createOffers(request);
    List<Long> failedUserIds = new ArrayList<>();
    int messagesSent = 0;
    for (PaymentOfferDelivery offer : offers) {
      if (notificationService.sendPaymentOffer(offer)) {
        messagesSent++;
      } else {
        failedUserIds.add(offer.userId());
      }
    }
    return new PaymentOfferCreationResponseDto()
        .offersCreated(offers.size())
        .messagesSent(messagesSent)
        .failedUserIds(failedUserIds);
  }
}