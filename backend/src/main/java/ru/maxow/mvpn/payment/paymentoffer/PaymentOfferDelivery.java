package ru.maxow.mvpn.payment.paymentoffer;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Данные доставки; банковские реквизиты не сохраняются в базе данных. */
public record PaymentOfferDelivery(
    Long id,
    Long userId,
    String chatId,
    BigDecimal amount,
    String bankName,
    String requisites,
    LocalDate paidUntilDate,
    Instant expiresAt,
    String telegramLanguageCode
) {}