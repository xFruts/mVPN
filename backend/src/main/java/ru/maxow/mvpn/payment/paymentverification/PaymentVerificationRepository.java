package ru.maxow.mvpn.payment.paymentverification;

import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.maxow.mvpn.model.VerificationStatus;

/** Хранилище заявок на оплату и их агрегатной статистики. */
@Repository
public interface PaymentVerificationRepository
    extends JpaRepository<PaymentVerification, Long>,
        JpaSpecificationExecutor<PaymentVerification> {

  long countByStatus(VerificationStatus status);

  @Query("SELECT COALESCE(SUM(p.paidAmount), 0) FROM PaymentVerification p "
      + "WHERE p.status = :status")
  BigDecimal sumPaidAmountByStatus(@Param("status") VerificationStatus status);

  boolean existsByUser_IdAndPaidUntilDateAndStatusIn(
      Long userId,
      String paidUntilDate,
      Collection<VerificationStatus> statuses);

  /** Блокирует заявку, чтобы параллельные решения администратора не перезаписывали статус. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT verification FROM PaymentVerification verification WHERE verification.id = :id")
  Optional<PaymentVerification> findByIdForUpdate(@Param("id") Long id);
}
