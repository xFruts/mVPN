package ru.maxow.mvpn.configuration;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import javax.sql.DataSource;
import liquibase.integration.spring.SpringLiquibase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ru.maxow.mvpn.minio.MinioService;
import ru.maxow.mvpn.model.BroadcastRequestDto;

/**
 * Контрактные тесты валидации миграций Liquibase и соответствия схеме JPA.
 * Гарантируют, что чейнджлоги объявлены корректно, синтаксически валидны
 * и синхронизированы с сущностями Hibernate JPA.
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(LiquibaseSchemaValidationTest.SchemaInitConfiguration.class)
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:liquibase_validation_db;DB_CLOSE_DELAY=-1",
    "spring.liquibase.enabled=true",
    "spring.liquibase.change-log=classpath:db/changelog/db.changelog-master.yaml",
    "spring.jpa.hibernate.ddl-auto=validate"
})
@DisplayName("Liquibase Migrations & JPA Schema Validation Contract Test")
class LiquibaseSchemaValidationTest {

  @TestConfiguration
  static class SchemaInitConfiguration {
    @Bean
    public static BeanPostProcessor dataSourceBaseSchemaInitializer() {
      return new BeanPostProcessor() {
        @Override
        public Object postProcessAfterInitialization(Object bean, String beanName) {
          if (bean instanceof DataSource dataSource) {
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator(
                new ClassPathResource("db/schema-base-test.sql")
            );
            populator.execute(dataSource);
          }
          return bean;
        }
      };
    }
  }

  @MockitoBean
  private MinioService minioService;

  @MockitoBean
  private ClientRegistrationRepository clientRegistrationRepository;

  @MockitoBean
  private JwtDecoder jwtDecoder;

  @MockitoBean
  private KafkaTemplate<String, BroadcastRequestDto> kafkaTemplate;

  @Autowired
  private DataSource dataSource;

  @Test
  @DisplayName("Verify master changelog includes every changeset file in changes directory")
  void masterChangelogShouldIncludeAllChangesetFiles() throws IOException {
    Path changesDir = Paths.get("src/main/resources/db/changelog/changes");
    if (!Files.exists(changesDir)) {
      changesDir = Paths.get("backend/src/main/resources/db/changelog/changes");
    }
    assertThat(Files.exists(changesDir))
        .as("Changeset directory must exist")
        .isTrue();

    Path masterChangelog = Paths.get("src/main/resources/db/changelog/db.changelog-master.yaml");
    if (!Files.exists(masterChangelog)) {
      masterChangelog = Paths.get(
          "backend/src/main/resources/db/changelog/db.changelog-master.yaml"
      );
    }
    assertThat(Files.exists(masterChangelog))
        .as("Master changelog must exist")
        .isTrue();

    String masterContent = Files.readString(masterChangelog, StandardCharsets.UTF_8);

    try (Stream<Path> stream = Files.list(changesDir)) {
      List<String> changeFiles = stream
          .filter(Files::isRegularFile)
          .map(p -> p.getFileName().toString())
          .filter(name -> name.endsWith(".yaml") || name.endsWith(".yml") || name.endsWith(".sql"))
          .toList();

      assertThat(changeFiles)
          .as("Changeset directory must contain changelog files")
          .isNotEmpty();

      for (String changeFile : changeFiles) {
        assertThat(masterContent)
            .as("Master changelog must include changeset file: %s", changeFile)
            .contains(changeFile);
      }
    }
  }

  @Test
  @DisplayName("Удаляет таблицу настроек платежей из legacy-схемы")
  void masterChangelogShouldDropLegacyPaymentSettings() throws SQLException {
    try (Connection connection = dataSource.getConnection();
        PreparedStatement query = connection.prepareStatement(
            "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES "
                + "WHERE TABLE_NAME = 'PAYMENT_SETTINGS'")) {
      try (ResultSet result = query.executeQuery()) {
        assertThat(result.next()).isTrue();
        assertThat(result.getInt(1)).isZero();
      }
    }
  }

  @Test
  @DisplayName("Verify Liquibase executes cleanly on a completely empty database")
  void liquibaseShouldExecuteCleanlyOnFreshDatabase() throws Exception {
    DriverManagerDataSource freshDs = new DriverManagerDataSource();
    freshDs.setDriverClassName("org.h2.Driver");
    freshDs.setUrl("jdbc:h2:mem:fresh_liquibase_test_db;MODE=PostgreSQL;DB_CLOSE_DELAY=-1");
    freshDs.setUsername("sa");
    freshDs.setPassword("");

    SpringLiquibase springLiquibase = new SpringLiquibase();
    springLiquibase.setDataSource(freshDs);
    springLiquibase.setChangeLog("classpath:db/changelog/db.changelog-master.yaml");
    springLiquibase.setResourceLoader(new DefaultResourceLoader());
    springLiquibase.afterPropertiesSet();

    Set<String> tableNames = new HashSet<>();
    try (Connection connection = freshDs.getConnection()) {
      DatabaseMetaData metaData = connection.getMetaData();
      try (ResultSet tables = metaData.getTables(null, null, "%", new String[] {"TABLE"})) {
        while (tables.next()) {
          tableNames.add(tables.getString("TABLE_NAME").toLowerCase());
        }
      }
    }

    assertThat(tableNames).contains(
        "databasechangelog",
        "subscription_traffic_state",
        "subscription_server_traffic"
    );
  }

  @Test
  @DisplayName("Не должен повторно создавать существующий FK user_devices")
  void liquibaseShouldSkipExistingUserDevicesForeignKey() throws Exception {
    DriverManagerDataSource existingSchemaDs = new DriverManagerDataSource();
    existingSchemaDs.setDriverClassName("org.h2.Driver");
    existingSchemaDs.setUrl(
        "jdbc:h2:mem:existing_user_devices_fk_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"
    );
    existingSchemaDs.setUsername("sa");
    existingSchemaDs.setPassword("");

    try (Connection connection = existingSchemaDs.getConnection();
        Statement statement = connection.createStatement()) {
      statement.execute("CREATE TABLE users (id BIGINT PRIMARY KEY)");
      statement.execute("CREATE TABLE user_devices (id BIGINT PRIMARY KEY, "
          + "user_id BIGINT NOT NULL, device_fingerprint VARCHAR(128) NOT NULL, "
          + "CONSTRAINT fk_user_devices_user_id FOREIGN KEY (user_id) REFERENCES users (id) "
          + "ON DELETE CASCADE)");
    }

    SpringLiquibase springLiquibase = new SpringLiquibase();
    springLiquibase.setDataSource(existingSchemaDs);
    springLiquibase.setChangeLog(
        "classpath:db/changelog/changes/006-create-user-devices.yaml"
    );
    springLiquibase.setResourceLoader(new DefaultResourceLoader());
    springLiquibase.afterPropertiesSet();

    Set<String> foreignKeys = new HashSet<>();
    try (Connection connection = existingSchemaDs.getConnection()) {
      DatabaseMetaData metaData = connection.getMetaData();
      try (ResultSet keys = metaData.getImportedKeys(null, null, "USER_DEVICES")) {
        while (keys.next()) {
          foreignKeys.add(keys.getString("FK_NAME"));
        }
      }
    }

    assertThat(foreignKeys).containsExactly("FK_USER_DEVICES_USER_ID");
  }

  @Test
  @DisplayName("Backfills expiration for existing payment offers")
  void liquibaseShouldBackfillExistingPaymentOfferExpiration() throws Exception {
    DriverManagerDataSource existingOffersDs = new DriverManagerDataSource();
    existingOffersDs.setDriverClassName("org.h2.Driver");
    existingOffersDs.setUrl(
        "jdbc:h2:mem:existing_payment_offer_expiration_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"
    );
    existingOffersDs.setUsername("sa");
    existingOffersDs.setPassword("");

    OffsetDateTime createdAt = OffsetDateTime.of(2026, 12, 1, 12, 0, 0, 0, ZoneOffset.UTC);
    try (Connection connection = existingOffersDs.getConnection();
        Statement statement = connection.createStatement()) {
      statement.execute("CREATE TABLE payment_offers (id BIGINT PRIMARY KEY, "
          + "created_at TIMESTAMP WITH TIME ZONE NOT NULL, "
          + "expires_at TIMESTAMP WITH TIME ZONE)");
      try (PreparedStatement insert = connection.prepareStatement(
          "INSERT INTO payment_offers (id, created_at) VALUES (?, ?)")) {
        insert.setLong(1, 1L);
        insert.setObject(2, createdAt);
        insert.executeUpdate();
      }
    }

    SpringLiquibase springLiquibase = new SpringLiquibase();
    springLiquibase.setDataSource(existingOffersDs);
    springLiquibase.setChangeLog(
        "classpath:db/changelog/changes/009-payment-offer-expiration.yaml"
    );
    springLiquibase.setResourceLoader(new DefaultResourceLoader());
    springLiquibase.afterPropertiesSet();

    try (Connection connection = existingOffersDs.getConnection();
        PreparedStatement query = connection.prepareStatement(
            "SELECT expires_at FROM payment_offers WHERE id = ?")) {
      query.setLong(1, 1L);
      try (ResultSet result = query.executeQuery()) {
        assertThat(result.next()).isTrue();
        assertThat(result.getObject("expires_at", OffsetDateTime.class))
            .isEqualTo(createdAt.plusDays(3));
      }
    }
  }

  @Test
  @DisplayName("Удаляет устаревшие настройки платежей вместе с таблицей")
  void shouldDropLegacyPaymentSettingsAndItsRecords() throws Exception {
    DriverManagerDataSource legacySettingsDs = new DriverManagerDataSource();
    legacySettingsDs.setDriverClassName("org.h2.Driver");
    legacySettingsDs.setUrl(
        "jdbc:h2:mem:legacy_payment_settings_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"
    );
    legacySettingsDs.setUsername("sa");
    legacySettingsDs.setPassword("");

    try (Connection connection = legacySettingsDs.getConnection();
        Statement statement = connection.createStatement()) {
      statement.execute("CREATE TABLE payment_settings ("
          + "id BIGINT PRIMARY KEY, billing_month VARCHAR(7) NOT NULL, "
          + "expected_amount NUMERIC(19, 2) NOT NULL, bank_name VARCHAR(100) NOT NULL, "
          + "requisites VARCHAR(500) NOT NULL, created_by BIGINT, "
          + "created_at TIMESTAMP WITH TIME ZONE NOT NULL)");
      statement.execute("INSERT INTO payment_settings VALUES "
          + "(1, '2026-12', 75.00, 'Example Bank', '+70000000000', 1, CURRENT_TIMESTAMP)");
    }

    SpringLiquibase springLiquibase = new SpringLiquibase();
    springLiquibase.setDataSource(legacySettingsDs);
    springLiquibase.setChangeLog(
        "classpath:db/changelog/changes/011-drop-payment-settings.yaml"
    );
    springLiquibase.setResourceLoader(new DefaultResourceLoader());
    springLiquibase.afterPropertiesSet();

    try (Connection connection = legacySettingsDs.getConnection();
        PreparedStatement query = connection.prepareStatement(
            "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES "
                + "WHERE TABLE_NAME = 'PAYMENT_SETTINGS'")) {
      try (ResultSet result = query.executeQuery()) {
        assertThat(result.next()).isTrue();
        assertThat(result.getInt(1)).isZero();
      }
    }
  }

  @Test
  @DisplayName("Allows another payment verification after a previous rejection")
  void shouldAllowRetryForSameUserAndSubscriptionPeriod() throws Exception {
    try (Connection connection = dataSource.getConnection()) {
      connection.setAutoCommit(false);
      try {
        long userId = insertRetryTestUser(connection);
        insertRejectedVerification(connection, userId);
        insertRejectedVerification(connection, userId);

        try (PreparedStatement statement = connection.prepareStatement(
            "SELECT COUNT(*) FROM payment_verifications "
                + "WHERE user_id = ? AND paid_until_date = ?")) {
          statement.setLong(1, userId);
          statement.setString(2, "2030-01-15");
          try (ResultSet result = statement.executeQuery()) {
            assertThat(result.next()).isTrue();
            assertThat(result.getInt(1)).isEqualTo(2);
          }
        }
      } finally {
        connection.rollback();
      }
    }
  }

  private long insertRetryTestUser(Connection connection) throws SQLException {
    try (PreparedStatement statement = connection.prepareStatement(
        "INSERT INTO users (full_name, role) VALUES (?, ?)",
        Statement.RETURN_GENERATED_KEYS)) {
      statement.setString(1, "payment-retry-" + UUID.randomUUID());
      statement.setString(2, "REGULAR");
      statement.executeUpdate();
      try (ResultSet keys = statement.getGeneratedKeys()) {
        assertThat(keys.next()).isTrue();
        return keys.getLong(1);
      }
    }
  }

  private void insertRejectedVerification(Connection connection, long userId)
      throws SQLException {
    String sql = "INSERT INTO payment_verifications "
        + "(paid_until_date, user_id, payer_full_name, paid_amount, currency, status, created_at) "
        + "VALUES (?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)";
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.setString(1, "2030-01-15");
      statement.setLong(2, userId);
      statement.setString(3, "Retry Test");
      statement.setBigDecimal(4, new java.math.BigDecimal("500.00"));
      statement.setString(5, "RUB");
      statement.setString(6, "REJECTED");
      statement.executeUpdate();
    }
  }

  @Test
  @DisplayName("Verify Liquibase migrations applied base alterations and created traffic tables")
  void shouldVerifyLiquibaseAppliedAllSchemaModifications() throws Exception {
    Set<String> tableNames = new HashSet<>();
    Set<String> userColumns = new HashSet<>();

    try (Connection connection = dataSource.getConnection()) {
      DatabaseMetaData metaData = connection.getMetaData();

      try (ResultSet tables = metaData.getTables(null, null, "%", new String[] {"TABLE"})) {
        while (tables.next()) {
          tableNames.add(tables.getString("TABLE_NAME").toLowerCase());
        }
      }

      try (ResultSet columns = metaData.getColumns(null, null, "users", "%")) {
        while (columns.next()) {
          userColumns.add(columns.getString("COLUMN_NAME").toLowerCase());
        }
      }
      if (userColumns.isEmpty()) {
        try (ResultSet columns = metaData.getColumns(null, null, "USERS", "%")) {
          while (columns.next()) {
            userColumns.add(columns.getString("COLUMN_NAME").toLowerCase());
          }
        }
      }
    }

    // 1. Проверяем наличие служебной таблицы истории миграций Liquibase
    assertThat(tableNames).contains("databasechangelog");

    // 2. Проверяем создание таблиц учета трафика миграцией 004-traffic-tables.yaml
    assertThat(tableNames).contains(
        "subscription_traffic_state",
        "subscription_server_traffic"
    );

    // 3. Проверяем добавление колонок is_deleted (001) и telegram_username (005)
    assertThat(userColumns).contains(
        "is_deleted",
        "telegram_username"
    );
  }
}
