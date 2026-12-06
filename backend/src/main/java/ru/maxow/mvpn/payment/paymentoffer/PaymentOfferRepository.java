package ru.maxow.mvpn.payment.paymentoffer;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/** Блокирует предложение при обработке повторного нажатия кнопки оплаты. */
@Repository
public interface PaymentOfferRepository extends JpaRepository<PaymentOffer, Long> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT offer FROM PaymentOffer offer JOIN FETCH offer.user WHERE offer.id = :id")
  Optional<PaymentOffer> findByIdForUpdate(@Param("id") Long id);
}