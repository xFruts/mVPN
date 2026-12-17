package ru.maxow.mvpn.payment.paymentverification;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Set;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.maxow.mvpn.model.CreateUpdatePaymentVerificationDto;
import ru.maxow.mvpn.model.PageListPaymentVerificationDto;
import ru.maxow.mvpn.model.PaymentVerificationResponseDto;
import ru.maxow.mvpn.model.PaymentVerificationStatsDto;
import ru.maxow.mvpn.model.VerificationStatus;
import ru.maxow.mvpn.user.User;
import ru.maxow.mvpn.user.UserRepository;
import ru.maxow.mvpn.util.PaginationUtils;
import ru.maxow.mvpn.util.exception.BadRequestException;
import ru.maxow.mvpn.util.exception.NotFoundException;

/** Применяет состояния заявки, блокируя повторную модерацию. */
@Service
@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PaymentVerificationServiceImpl implements PaymentVerificationService {

  private static final List<VerificationStatus> ACTIVE_VERIFICATION_STATUSES = List.of(
      VerificationStatus.PENDING,
      VerificationStatus.APPROVED
  );

  private static final Set<String> ALLOWED_SORT_PROPERTIES = Set.of(
      "id",
      "createdAt",
      "status",
      "paidAmount",
      "paidUntilDate",
      "payerFullName",
      "verifiedAt",
      "currency",
      "user.fullName"
  );

  private static final Sort DEFAULT_SORT = Sort.by(Sort.Order.desc("createdAt"));

  PaymentVerificationMapper mapper;
  PaymentVerificationRepository repository;
  UserRepository userRepository;

  @Override
  @Transactional(readOnly = true)
  public PageListPaymentVerificationDto getAllAsPage(
      Integer page,
      Integer size,
      List<String> sort,
      VerificationStatus status,
      String fullName,
      OffsetDateTime createdFrom,
      OffsetDateTime createdTo) {

    Instant defaultFrom = status == VerificationStatus.PENDING
        ? null
        : ZonedDateTime.now(ZoneOffset.UTC)
            .withDayOfMonth(1)
            .toLocalDate()
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant();

    Instant effectiveFrom = createdFrom != null ? createdFrom.toInstant() : defaultFrom;
    Instant effectiveTo = createdTo != null ? createdTo.toInstant() : Instant.now();

    if (effectiveFrom != null && effectiveFrom.isAfter(effectiveTo)) {
      throw new BadRequestException("createdFrom must be earlier than createdTo");
    }

    Specification<PaymentVerification> spec = Specification
        .where(PaymentVerificationSpecifications.createdAtFrom(effectiveFrom))
        .and(PaymentVerificationSpecifications.createdAtTo(effectiveTo))
        .and(PaymentVerificationSpecifications.hasStatus(status))
        .and(PaymentVerificationSpecifications.fullNameContains(fullName));

    Page<PaymentVerification> verifications = repository.findAll(
        spec,
        PageRequest.of(
            page,
            size,
            PaginationUtils.parseSorting(sort, ALLOWED_SORT_PROPERTIES, DEFAULT_SORT)));

    return new PageListPaymentVerificationDto()
        .content(verifications.getContent().stream().map(mapper::toDto).toList())
        .totalElements(verifications.getTotalElements())
        .totalPages(verifications.getTotalPages())
        .size(verifications.getSize())
        .number(verifications.getNumber());
  }

  @Override
  @Transactional(readOnly = true)
  public PaymentVerificationStatsDto getPaymentVerificationStats() {
    return new PaymentVerificationStatsDto()
        .pendingCount(repository.countByStatus(VerificationStatus.PENDING))
        .pendingAmount(repository.sumPaidAmountByStatus(VerificationStatus.PENDING).doubleValue());
  }

  @Override
  @Transactional
  public PaymentVerificationResponseDto create(CreateUpdatePaymentVerificationDto dto) {
    PaymentVerification verification = mapper.toEntity(dto);
    User user = userRepository.findByIdForUpdate(dto.getUserId())
        .orElseThrow(() -> new NotFoundException("User", dto.getUserId()));
    if (repository.existsByUser_IdAndPaidUntilDateAndStatusIn(
        user.getId(), dto.getPaidUntilDate().toString(), ACTIVE_VERIFICATION_STATUSES)) {
      throw new BadRequestException(
          "An active payment verification already exists for this subscription period");
    }

    verification.setUser(user);
    verification.setStatus(VerificationStatus.PENDING);
    verification.setCurrency(dto.getCurrency());
    verification.setCreatedAt(Instant.now());
    repository.save(verification);
    log.info("Payment verification with id: {} has been created", verification.getId());
    return mapper.toDto(verification);
  }

  @Override
  @Transactional
  public PaymentVerificationResponseDto approve(Long id, String adminComment) {
    PaymentVerification verification = repository.findByIdForUpdate(id)
        .orElseThrow(() -> new NotFoundException("Payment verification", id));
    ensurePending(verification, id);
    verification.setStatus(VerificationStatus.APPROVED);
    verification.setVerifiedAt(Instant.now());
    if (adminComment != null && !adminComment.isBlank()) {
      verification.setAdminComment(adminComment);
    }
    repository.save(verification);
    log.info("Payment verification with id: {} has been approved", id);
    return mapper.toDto(verification);
  }

  @Override
  @Transactional
  public PaymentVerificationResponseDto reject(Long id, String rejectReason) {
    PaymentVerification verification = repository.findByIdForUpdate(id)
        .orElseThrow(() -> new NotFoundException("Payment verification", id));
    ensurePending(verification, id);
    verification.setStatus(VerificationStatus.REJECTED);
    verification.setVerifiedAt(Instant.now());
    if (rejectReason != null && !rejectReason.isBlank()) {
      verification.setAdminComment(rejectReason);
    }
    repository.save(verification);
    log.info("Payment verification with id: {} has been rejected", id);
    return mapper.toDto(verification);
  }

  private void ensurePending(PaymentVerification verification, Long id) {
    if (verification.getStatus() != VerificationStatus.PENDING) {
      throw new BadRequestException(
          "Payment verification " + id + " has already been reviewed");
    }
  }
}
