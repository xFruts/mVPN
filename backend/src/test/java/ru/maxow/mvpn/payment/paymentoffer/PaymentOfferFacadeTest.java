package ru.maxow.mvpn.payment.paymentoffer;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.maxow.mvpn.model.CreatePaymentOfferRequestDto;
import ru.maxow.mvpn.telegram.service.TelegramNotificationService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("PaymentOfferFacade - delivery results")
class PaymentOfferFacadeTest {

  @Mock
  private PaymentOfferService paymentOfferService;

  @Mock
  private TelegramNotificationService notificationService;

  @InjectMocks
  private PaymentOfferFacade paymentOfferFacade;

  @Test
  @DisplayName("Returns failed recipients so the admin can retry only those deliveries")
  void shouldReturnFailedRecipientIds() {
    PaymentOfferDelivery delivered = offer(1L, 10L);
    PaymentOfferDelivery failed = offer(2L, 20L);
    when(paymentOfferService.createOffers(new CreatePaymentOfferRequestDto()))
        .thenReturn(List.of(delivered, failed));
    when(notificationService.sendPaymentOffer(delivered)).thenReturn(true);
    when(notificationService.sendPaymentOffer(failed)).thenReturn(false);

    var result = paymentOfferFacade.createOffers(new CreatePaymentOfferRequestDto());

    assertThat(result.getOffersCreated()).isEqualTo(2);
    assertThat(result.getMessagesSent()).isEqualTo(1);
    assertThat(result.getFailedUserIds()).containsExactly(20L);
  }

  private PaymentOfferDelivery offer(Long id, Long userId) {
    return new PaymentOfferDelivery(
        id,
        userId,
        userId.toString(),
        new BigDecimal("100.00"),
        "Example Bank",
        "requisites",
        LocalDate.of(2027, 1, 15),
        Instant.parse("2027-01-01T00:00:00Z"),
        "en"
    );
  }
}