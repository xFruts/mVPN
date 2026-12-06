package ru.maxow.mvpn.payment.paymentoffer;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import ru.maxow.mvpn.user.User;

/** Сохраняет условия оплаты до ответа пользователя в Telegram. */
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(
    name = "payment_offers",
    uniqueConstraints = @UniqueConstraint(columnNames = "payment_verification_id")
)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PaymentOffer {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  User user;

  @Column(name = "payment_verification_id")
  Long paymentVerificationId;

  @Column(nullable = false, precision = 19, scale = 2)
  BigDecimal amount;

  @Column(name = "paid_until_date", nullable = false)
  LocalDate paidUntilDate;

  @Column(name = "expires_at", nullable = false)
  Instant expiresAt;

  @Column(name = "created_at", nullable = false, updatable = false)
  Instant createdAt;

  @PrePersist
  void onCreate() {
    if (createdAt == null) {
      createdAt = Instant.now();
    }
  }
}