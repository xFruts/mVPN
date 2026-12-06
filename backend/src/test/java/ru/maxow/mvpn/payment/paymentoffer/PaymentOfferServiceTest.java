package ru.maxow.mvpn.payment.paymentoffer;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.maxow.mvpn.model.CreatePaymentOfferRequestDto;
import ru.maxow.mvpn.model.PaymentOfferExtensionType;
import ru.maxow.mvpn.payment.paymentverification.PaymentVerification;
import ru.maxow.mvpn.payment.paymentverification.PaymentVerificationRepository;
import ru.maxow.mvpn.subscription.Subscription;
import ru.maxow.mvpn.subscription.SubscriptionRepository;
import ru.maxow.mvpn.tariff.Tariff;
import ru.maxow.mvpn.user.User;
import ru.maxow.mvpn.user.UserRepository;
import ru.maxow.mvpn.util.exception.BadRequestException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("PaymentOfferService - unit tests")
class PaymentOfferServiceTest {

  private static final Long USER_ID = 17L;
  private static final Long TELEGRAM_ID = 345678L;
  private static final Long OFFER_ID = 29L;

  @Mock
  private PaymentOfferRepository paymentOfferRepository;

  @Mock
  private PaymentOfferMapper paymentOfferMapper;

  @Mock
  private PaymentVerificationRepository paymentVerificationRepository;

  @Mock
  private SubscriptionRepository subscriptionRepository;

  @Mock
  private UserRepository userRepository;

  @InjectMocks
  private PaymentOfferServiceImpl paymentOfferService;

  private User user;
  private Subscription subscription;
  private CreatePaymentOfferRequestDto request;

  @BeforeEach
  void setUp() {
    user = new User();
    user.setId(USER_ID);
    user.setFullName("Иван Иванов");
    user.setUserTelegramId(TELEGRAM_ID);

    Tariff tariff = new Tariff();
    tariff.setDurationOfDays(30);

    subscription = new Subscription();
    subscription.setUser(user);
    subscription.setTariff(tariff);
    subscription.setEndDate(OffsetDateTime.now(ZoneOffset.UTC).plusDays(10));

    request = new CreatePaymentOfferRequestDto();
    request.setUserIds(Set.of(USER_ID));
    request.setAmount(new BigDecimal("499.50"));
    request.setBankName("Example Bank");
    request.setRequisites("+79990000000");
    request.setExtensionType(PaymentOfferExtensionType.TARIFF);

  }

  @Test
  @DisplayName("Creates a tariff-duration offer and calculates its target date")
  void shouldCreateOfferUsingTariffDuration() {
    givenUserAndSubscription();
    givenPaymentOfferPersistence();
    Instant beforeCreation = Instant.now();
    LocalDate expectedDate = subscription.getEndDate()
        .withOffsetSameInstant(ZoneOffset.UTC)
        .toLocalDate()
        .plusDays(30);

    List<PaymentOfferDelivery> result = paymentOfferService.createOffers(request);

    assertThat(result).containsExactly(new PaymentOfferDelivery(
        OFFER_ID,
        USER_ID,
        TELEGRAM_ID.toString(),
        request.getAmount(),
        request.getBankName(),
        request.getRequisites(),
        expectedDate,
        result.get(0).expiresAt(),
        user.getTelegramLanguageCode()
    ));
    assertThat(result.get(0).expiresAt())
        .isAfter(beforeCreation.plus(Duration.ofHours(71)))
        .isBefore(Instant.now().plus(Duration.ofHours(73)));
    ArgumentCaptor<PaymentOffer> offerCaptor = ArgumentCaptor.forClass(PaymentOffer.class);
    verify(paymentOfferRepository).save(offerCaptor.capture());
    assertThat(result.get(0).expiresAt()).isEqualTo(offerCaptor.getValue().getExpiresAt());
  }

  @Test
  @DisplayName("Rejects a custom end date that does not extend the current subscription")
  void shouldRejectCustomDateBeforeCurrentSubscriptionEnd() {
    givenUserAndSubscription();
    LocalDate currentEndDate = subscription.getEndDate()
        .withOffsetSameInstant(ZoneOffset.UTC)
        .toLocalDate();
    request.setExtensionType(PaymentOfferExtensionType.CUSTOM_DATE);
    request.setPaidUntilDate(currentEndDate);

    assertThatThrownBy(() -> paymentOfferService.createOffers(request))
        .isInstanceOf(BadRequestException.class);

    verify(paymentOfferRepository, never()).save(any(PaymentOffer.class));
  }

  @Test
  @DisplayName("Uses the end date selected by the administrator")
  void shouldUseAdministratorSelectedEndDate() {
    givenUserAndSubscription();
    givenPaymentOfferPersistence();
    LocalDate selectedEndDate = subscription.getEndDate()
        .withOffsetSameInstant(ZoneOffset.UTC)
        .toLocalDate()
        .plusDays(45);
    request.setExtensionType(PaymentOfferExtensionType.CUSTOM_DATE);
    request.setPaidUntilDate(selectedEndDate);

    List<PaymentOfferDelivery> result = paymentOfferService.createOffers(request);

    assertThat(result).hasSize(1);
    assertThat(result.get(0).paidUntilDate()).isEqualTo(selectedEndDate);
  }

  @Test
  @DisplayName("Rejects amounts that cannot fit in the database column")
  void shouldRejectAmountWithMoreThanTwoDecimals() {
    request.setAmount(new BigDecimal("499.501"));

    assertThatThrownBy(() -> paymentOfferService.createOffers(request))
        .isInstanceOf(BadRequestException.class);

    verify(userRepository, never()).findAllById(anyList());
  }

  @Test
  @DisplayName("Creates a pending verification only for the offer owner's Telegram account")
  void shouldCreateVerificationForOfferOwner() {
    PaymentOffer offer = new PaymentOffer();
    offer.setId(OFFER_ID);
    offer.setUser(user);
    offer.setAmount(request.getAmount());
    offer.setPaidUntilDate(LocalDate.now(ZoneOffset.UTC).plusDays(60));
    offer.setExpiresAt(Instant.now().plus(Duration.ofHours(1)));
    when(paymentOfferRepository.findByIdForUpdate(OFFER_ID)).thenReturn(Optional.of(offer));
    when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
    when(paymentVerificationRepository.saveAndFlush(any(PaymentVerification.class)))
        .thenAnswer(invocation -> {
          PaymentVerification verification = invocation.getArgument(0);
          verification.setId(88L);
          return verification;
        });

    PaymentReportResult result = paymentOfferService.reportPayment(OFFER_ID, TELEGRAM_ID);

    assertThat(result).isEqualTo(PaymentReportResult.CREATED);
    assertThat(offer.getPaymentVerificationId()).isEqualTo(88L);
    ArgumentCaptor<PaymentVerification> captor =
        ArgumentCaptor.forClass(PaymentVerification.class);
    verify(paymentVerificationRepository).saveAndFlush(captor.capture());
    assertThat(captor.getValue().getPaidAmount()).isEqualByComparingTo("499.50");
    assertThat(captor.getValue().getUser()).isSameAs(user);
  }

  @Test
  @DisplayName("Does not create a verification for an expired offer")
  void shouldRejectExpiredOffer() {
    PaymentOffer offer = new PaymentOffer();
    offer.setId(OFFER_ID);
    offer.setUser(user);
    offer.setExpiresAt(Instant.now().minusSeconds(1));
    when(paymentOfferRepository.findByIdForUpdate(OFFER_ID)).thenReturn(Optional.of(offer));

    PaymentReportResult result = paymentOfferService.reportPayment(OFFER_ID, TELEGRAM_ID);

    assertThat(result).isEqualTo(PaymentReportResult.EXPIRED);
    verify(paymentVerificationRepository, never()).saveAndFlush(any());
    verify(userRepository, never()).findByIdForUpdate(USER_ID);
  }

  @Test
  @DisplayName("Does not create a verification for another Telegram account")
  void shouldRejectCallbackFromDifferentTelegramAccount() {
    PaymentOffer offer = new PaymentOffer();
    offer.setId(OFFER_ID);
    offer.setUser(user);
    when(paymentOfferRepository.findByIdForUpdate(OFFER_ID)).thenReturn(Optional.of(offer));

    PaymentReportResult result = paymentOfferService.reportPayment(OFFER_ID, TELEGRAM_ID + 1);

    assertThat(result).isEqualTo(PaymentReportResult.NOT_AVAILABLE);
    verify(paymentVerificationRepository, never()).saveAndFlush(any());
  }

  @Test
  @DisplayName("Treats repeated payment callbacks as idempotent")
  void shouldNotCreateSecondVerificationForRepeatedCallback() {
    PaymentOffer offer = new PaymentOffer();
    offer.setId(OFFER_ID);
    offer.setUser(user);
    offer.setPaymentVerificationId(88L);
    when(paymentOfferRepository.findByIdForUpdate(OFFER_ID)).thenReturn(Optional.of(offer));

    PaymentReportResult result = paymentOfferService.reportPayment(OFFER_ID, TELEGRAM_ID);

    assertThat(result).isEqualTo(PaymentReportResult.ALREADY_REPORTED);
    verify(paymentVerificationRepository, never()).saveAndFlush(any());
  }

  private void givenUserAndSubscription() {
    when(userRepository.findAllById(anyList())).thenReturn(List.of(user));
    when(subscriptionRepository.findAllWithTariffByUserIds(anyList()))
        .thenReturn(List.of(subscription));
  }

  private void givenPaymentOfferPersistence() {
    when(paymentOfferMapper.toEntity(request)).thenReturn(new PaymentOffer());
    when(paymentVerificationRepository.existsByUser_IdAndPaidUntilDateAndStatusIn(
        eq(USER_ID), anyString(), anyList())).thenReturn(false);
    when(paymentOfferRepository.save(any(PaymentOffer.class))).thenAnswer(invocation -> {
      PaymentOffer offer = invocation.getArgument(0);
      offer.setId(OFFER_ID);
      return offer;
    });
  }
}