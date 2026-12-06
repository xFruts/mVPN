package ru.maxow.mvpn.user;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.maxow.mvpn.model.UserRole;

/**
 * Spring Data JPA репозиторий для сущности {@link User}.
 */
public interface UserRepository
    extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

  Optional<User> findByVerificationCode(UUID code);

  boolean existsByVerificationCode(UUID code);

  boolean existsByFullName(String fullName);

  Optional<User> findByUserTelegramId(Long telegramId);

  Optional<User> findByTelegramUsernameIgnoreCase(String telegramUsername);

  List<User> findAllByRole(UserRole role);

  List<User> findByUserTelegramIdIn(List<Long> ids);

  /** Сериализует callback-обработку платежей одного пользователя. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT user FROM User user WHERE user.id = :id")
  Optional<User> findByIdForUpdate(@Param("id") Long id);
}
