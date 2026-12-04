package ru.maxow.mvpn.payment.paymentoffer;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.web.bind.annotation.RestController;
import ru.maxow.mvpn.api.PaymentOffersApi;
import ru.maxow.mvpn.model.CreatePaymentOfferRequestDto;
import ru.maxow.mvpn.model.PaymentOfferCreationResponseDto;

/** REST-адаптер оплаты; бизнес-правила и доставка находятся в facade. */
@RestController
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PaymentOfferController implements PaymentOffersApi {

  PaymentOfferFacade paymentOfferFacade;

  @Override
  public PaymentOfferCreationResponseDto createPaymentOffers(
      CreatePaymentOfferRequestDto request) {
    return paymentOfferFacade.createOffers(request);
  }
}