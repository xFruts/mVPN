package ru.maxow.mvpn.payment.paymentverification;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import ru.maxow.mvpn.model.VerificationStatus;
import ru.maxow.mvpn.user.User;

/** Заявка, связывающая факт оплаты с проверкой администратора и сроком подписки. */
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(
    name = "payment_verifications",
    indexes = {
        @Index(columnList = "status"),
        @Index(columnList = "user_id")
    }
)
@FieldDefaults(level = AccessLevel.PRIVATE)
public class PaymentVerification {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long id;

  @Column(name = "paid_until_date", nullable = false, length = 10)
  String paidUntilDate; // YYYY-MM-DD

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id", nullable = false)
  User user;

  @Column(name = "payer_full_name", nullable = false, length = 200)
  String payerFullName;

  @Column(name = "paid_amount", nullable = false, precision = 19, scale = 2)
  BigDecimal paidAmount;

  @Column(name = "currency", nullable = false, length = 3)
  String currency; // RUB

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, length = 50)
  VerificationStatus status;

  @Column(name = "user_comment", length = 1000)
  String userComment;

  @Column(name = "admin_comment", length = 1000)
  String adminComment;

  @Column(name = "created_at", nullable = false, updatable = false)
  Instant createdAt;

  @Column(name = "verified_at")
  Instant verifiedAt;

  @Column(name = "verified_by")
  Long verifiedBy;

  @PrePersist
  void onCreate() {
    if (createdAt == null) {
      createdAt = Instant.now();
    }
  }
}
