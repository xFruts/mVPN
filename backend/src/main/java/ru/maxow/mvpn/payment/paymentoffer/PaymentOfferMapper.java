package ru.maxow.mvpn.payment.paymentoffer;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import ru.maxow.mvpn.model.CreatePaymentOfferRequestDto;

/** Переносит условия оплаты, оставляя пользователя и срок доменному сервису. */
@Mapper(componentModel = "spring")
public interface PaymentOfferMapper {

  @Mapping(target = "id", ignore = true)
  @Mapping(target = "user", ignore = true)
  @Mapping(target = "paymentVerificationId", ignore = true)
  @Mapping(target = "paidUntilDate", ignore = true)
  @Mapping(target = "expiresAt", ignore = true)
  @Mapping(target = "createdAt", ignore = true)
  PaymentOffer toEntity(CreatePaymentOfferRequestDto request);
}