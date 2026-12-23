package ru.maxow.mvpn.subscription;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.maxow.mvpn.server.Server;
import ru.maxow.mvpn.user.User;

/**
 * Spring Data JPA репозиторий для сущности {@link Subscription}.
 */
@Repository
public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {

  List<Subscription> findByUser_IdOrderByStartDateDesc(Long userId);

  Optional<Subscription> findFirstByUser_IdOrderByStartDateDesc(Long userId);

  Optional<Subscription> findFirstByUserOrderByStartDateDesc(User user);

  @EntityGraph(attributePaths = "tariff")
  Optional<Subscription> findFirstWithTariffByUserOrderByStartDateDesc(User user);

  @EntityGraph(attributePaths = "tariff")
  @Query("""
      SELECT subscription
      FROM Subscription subscription
      WHERE subscription.user.id IN :userIds
      ORDER BY subscription.user.id ASC, subscription.startDate DESC
      """)
  List<Subscription> findAllWithTariffByUserIds(@Param("userIds") List<Long> userIds);

  @EntityGraph(attributePaths = {"tariff", "tariff.servers"})
  Optional<Subscription> findWithTariffAndServersById(Long id);

  @Query("""
      SELECT DISTINCT server
      FROM Subscription subscription
      JOIN subscription.tariff.servers server
      WHERE subscription.user.id = :userId
      """)
  List<Server> findAllServersByUserId(@Param("userId") Long userId);

  @Query("""
      SELECT DISTINCT subscription.user.id
      FROM Subscription subscription
      WHERE subscription.tariff.id IN :tariffIds
      """)
  List<Long> findUserIdsByTariffIds(@Param("tariffIds") List<Long> tariffIds);

  @Query("""
      SELECT DISTINCT subscription.user.id
      FROM Subscription subscription
      JOIN subscription.tariff.servers server
      WHERE server.id IN :serverIds
      """)
  List<Long> findUserIdsByServerIds(@Param("serverIds") List<Long> serverIds);

  default Optional<Subscription> findFirstWithTariffAndServersByUser_IdOrderByStartDateDesc(
      Long userId
  ) {
    return findFirstByUser_IdOrderByStartDateDesc(userId)
        .flatMap(subscription -> findWithTariffAndServersById(subscription.getId()));
  }
}
