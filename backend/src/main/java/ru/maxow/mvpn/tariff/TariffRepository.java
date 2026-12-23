package ru.maxow.mvpn.tariff;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface TariffRepository extends JpaRepository<Tariff, Long> {

  @EntityGraph(attributePaths = "servers")
  @Query("""
      SELECT DISTINCT tariff
      FROM Tariff tariff
      JOIN tariff.servers server
      WHERE server.id IN :serverIds
      """)
  List<Tariff> findAllWithServersByServerIds(
      @Param("serverIds") List<Long> serverIds);
}
