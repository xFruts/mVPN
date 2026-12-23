package ru.maxow.mvpn.server;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Set;

@Repository
public interface ServerRepository
    extends JpaRepository<Server, Long>, JpaSpecificationExecutor<Server> {

  Set<Server> findAllByIdIn(List<Long> ids);

  // Serializes format changes with tariff membership changes across application instances.
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("SELECT server FROM Server server ORDER BY server.id")
  List<Server> findAllForUpdate();

  @Modifying(clearAutomatically = true, flushAutomatically = true)
  @Query("""
      UPDATE Server server
      SET server.subscriptionFormat = :subscriptionFormat
      WHERE server.id IN :serverIds
      """)
  int updateSubscriptionFormat(
      @Param("serverIds") List<Long> serverIds,
      @Param("subscriptionFormat") SubscriptionFormat subscriptionFormat);
}
