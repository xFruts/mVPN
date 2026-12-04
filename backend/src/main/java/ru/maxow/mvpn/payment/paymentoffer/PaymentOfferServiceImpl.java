package ru.maxow.mvpn.payment.paymentoffer;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.maxow.mvpn.model.CreatePaymentOfferRequestDto;
import ru.maxow.mvpn.model.PaymentOfferExtensionType;
import ru.maxow.mvpn.model.VerificationStatus;
import ru.maxow.mvpn.payment.paymentverification.PaymentVerification;
import ru.maxow.mvpn.payment.paymentverification.PaymentVerificationRepository;
import ru.maxow.mvpn.subscription.Subscription;
import ru.maxow.mvpn.subscription.SubscriptionRepository;
import ru.maxow.mvpn.user.User;
import ru.maxow.mvpn.user.UserRepository;
import ru.maxow.mvpn.util.exception.BadRequestException;

/** Проверяет сроки подписок и атомарно регистрирует пользовательские отчёты об оплате. */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PaymentOfferServiceImpl implements PaymentOfferService {

  private static final String PAYMENT_CURRENCY = "RUB";
  private static final Duration PAYMENT_OFFER_VALIDITY = Duration.ofDays(3);
  private static final BigDecimal MAX_PAYMENT_AMOUNT =
      new BigDecimal("99999999999999999.99");
  private static final List<VerificationStatus> ACTIVE_VERIFICATION_STATUSES = List.of(
      VerificationStatus.PENDING,
      VerificationStatus.APPROVED
  );
  private static final int MAX_AMOUNT_SCALE = 2;
  private static final int MAX_BANK_NAME_LENGTH = 100;
  private static final int MAX_REQUISITES_LENGTH = 500;

  PaymentOfferRepository paymentOfferRepository;
  PaymentOfferMapper paymentOfferMapper;
  PaymentVerificationRepository paymentVerificationRepository;
  SubscriptionRepository subscriptionRepository;
  UserRepository userRepository;

  @Override
  @Transactional
  public List<PaymentOfferDelivery> createOffers(CreatePaymentOfferRequestDto request) {
    if (request == null) {
      throw new BadRequestException("Payment offer details are required");
    }
    validatePaymentDetails(request);
    Set<Long> requestedIds = request.getUserIds();
    if (requestedIds == null || requestedIds.isEmpty()
        || requestedIds.stream().anyMatch(Objects::isNull)) {
      throw new BadRequestException("At least one valid user ID is required");
    }

    LinkedHashSet<Long> uniqueIds = new LinkedHashSet<>(requestedIds);
    List<Long> userIds = new ArrayList<>(uniqueIds);
    Map<Long, User> usersById = userRepository.findAllById(userIds).stream()
        .collect(Collectors.toMap(User::getId, Function.identity()));
    if (usersById.size() != uniqueIds.size()) {
      throw new BadRequestException("One or more selected users could not be found");
    }

    Map<Long, Subscription> subscriptionsByUser = new LinkedHashMap<>();
    for (Subscription subscription : subscriptionRepository.findAllWithTariffByUserIds(userIds)) {
      subscriptionsByUser.putIfAbsent(subscription.getUser().getId(), subscription);
    }

    List<PaymentOfferDelivery> deliveries = new ArrayList<>(uniqueIds.size());
    for (Long userId : uniqueIds) {
      User user = usersById.get(userId);
      if (user.getUserTelegramId() == null) {
        throw new BadRequestException("Selected user has no linked Telegram account");
      }

      Subscription subscription = subscriptionsByUser.get(userId);
      if (subscription == null) {
        throw new BadRequestException("Selected user has no subscription: " + userId);
      }
      LocalDate paidUntilDate = resolvePaidUntilDate(request, subscription);
      Instant expiresAt = Instant.now().plus(PAYMENT_OFFER_VALIDITY);

      if (paymentVerificationRepository.existsByUser_IdAndPaidUntilDateAndStatusIn(
          userId, paidUntilDate.toString(), ACTIVE_VERIFICATION_STATUSES)) {
        throw new BadRequestException(
            "An active payment verification already exists for user " + userId);
      }

      PaymentOffer offer = paymentOfferMapper.toEntity(request);
      offer.setUser(user);
      offer.setPaidUntilDate(paidUntilDate);
      offer.setExpiresAt(expiresAt);
      PaymentOffer savedOffer = paymentOfferRepository.save(offer);
      deliveries.add(new PaymentOfferDelivery(
          savedOffer.getId(),
          userId,
          user.getUserTelegramId().toString(),
          request.getAmount(),
          request.getBankName(),
          request.getRequisites(),
          paidUntilDate,
          savedOffer.getExpiresAt(),
          user.getTelegramLanguageCode()
      ));
    }
    return List.copyOf(deliveries);
  }

  @Override
  @Transactional
  public PaymentReportResult reportPayment(Long offerId, Long telegramId) {
    if (offerId == null || telegramId == null) {
      return PaymentReportResult.NOT_AVAILABLE;
    }

    PaymentOffer offer = paymentOfferRepository.findByIdForUpdate(offerId).orElse(null);
    if (offer == null || !telegramId.equals(offer.getUser().getUserTelegramId())) {
      return PaymentReportResult.NOT_AVAILABLE;
    }
    if (offer.getPaymentVerificationId() != null) {
      return PaymentReportResult.ALREADY_REPORTED;
    }
    if (offer.getExpiresAt() == null || !offer.getExpiresAt().isAfter(Instant.now())) {
      return PaymentReportResult.EXPIRED;
    }

    User user = userRepository.findByIdForUpdate(offer.getUser().getId()).orElse(null);
    if (user == null || !telegramId.equals(user.getUserTelegramId())) {
      return PaymentReportResult.NOT_AVAILABLE;
    }
    String paidUntilDate = offer.getPaidUntilDate().toString();
    if (paymentVerificationRepository.existsByUser_IdAndPaidUntilDateAndStatusIn(
        user.getId(), paidUntilDate, ACTIVE_VERIFICATION_STATUSES)) {
      return PaymentReportResult.EXISTING_VERIFICATION;
    }

    PaymentVerification verification = new PaymentVerification();
    verification.setPaidUntilDate(paidUntilDate);
    verification.setUser(user);
    verification.setPayerFullName(user.getFullName());
    verification.setPaidAmount(offer.getAmount());
    verification.setCurrency(PAYMENT_CURRENCY);
    verification.setStatus(VerificationStatus.PENDING);
    PaymentVerification savedVerification =
        paymentVerificationRepository.saveAndFlush(verification);

    offer.setPaymentVerificationId(savedVerification.getId());
    paymentOfferRepository.save(offer);
    return PaymentReportResult.CREATED;
  }

  private LocalDate resolvePaidUntilDate(
      CreatePaymentOfferRequestDto request,
      Subscription subscription) {
    LocalDate today = LocalDate.now(ZoneOffset.UTC);
    LocalDate currentEndDate = subscription.getEndDate()
        .withOffsetSameInstant(ZoneOffset.UTC)
        .toLocalDate();
    LocalDate baseDate = currentEndDate.isAfter(today) ? currentEndDate : today;

    if (request.getExtensionType() == PaymentOfferExtensionType.TARIFF) {
      Integer duration = subscription.getTariff().getDurationOfDays();
      if (duration == null || duration <= 0) {
        throw new BadRequestException("Selected user's tariff has no valid duration");
      }
      return baseDate.plusDays(duration);
    }

    if (request.getExtensionType() != PaymentOfferExtensionType.CUSTOM_DATE
        || request.getPaidUntilDate() == null
        || !request.getPaidUntilDate().isAfter(baseDate)) {
      throw new BadRequestException(
          "Custom subscription end date must be later than the current end date");
    }
    return request.getPaidUntilDate();
  }

  private void validatePaymentDetails(CreatePaymentOfferRequestDto request) {
    BigDecimal amount = request.getAmount();
    if (amount == null || amount.signum() <= 0
        || amount.stripTrailingZeros().scale() > MAX_AMOUNT_SCALE
        || amount.compareTo(MAX_PAYMENT_AMOUNT) > 0) {
      throw new BadRequestException("Amount must be positive and fit NUMERIC(19, 2)");
    }

    String bankName = request.getBankName();
    if (bankName == null || bankName.isBlank() || bankName.length() > MAX_BANK_NAME_LENGTH) {
      throw new BadRequestException("A valid bank name is required");
    }

    String requisites = request.getRequisites();
    if (requisites == null || requisites.isBlank()
        || requisites.length() > MAX_REQUISITES_LENGTH) {
      throw new BadRequestException("Valid payment requisites are required");
    }
  }
}