package ru.maxow.mvpn.server;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import ru.maxow.mvpn.minio.MinioService;
import ru.maxow.mvpn.model.CreateUpdateRequestTariffPlanDto;
import ru.maxow.mvpn.model.ServerStatus;
import ru.maxow.mvpn.model.UpdateServerSubscriptionFormatRequestDto;
import ru.maxow.mvpn.subscription.SubscriptionRepository;
import ru.maxow.mvpn.subscription.traffic.SubscriptionTrafficStateService;
import ru.maxow.mvpn.tariff.Tariff;
import ru.maxow.mvpn.tariff.TariffRepository;
import ru.maxow.mvpn.tariff.TariffService;
import ru.maxow.mvpn.user.UserRepository;
import ru.maxow.mvpn.util.exception.BadRequestException;
import ru.maxow.mvpn.xui.XuiPanelService;

@SpringBootTest
@ActiveProfiles("test")
class ServerTariffConcurrencyTest {

  private static final int LATCH_PARTICIPANTS = 1;
  private static final int WORKER_COUNT = 2;
  private static final int MAXIMUM_DEVICES = 5;
  private static final int TRAFFIC_LIMIT_GB = 100;
  private static final int TARIFF_DURATION_DAYS = 30;
  private static final long LOCK_WAIT_SECONDS = 5L;
  private static final long BLOCKED_UPDATE_MILLIS = 200L;
  private static final long TASK_WAIT_SECONDS = 10L;

  @Autowired
  private ServerRepository serverRepository;
  @Autowired
  private TariffRepository tariffRepository;
  @Autowired
  private SubscriptionRepository subscriptionRepository;
  @Autowired
  private UserRepository userRepository;
  @Autowired
  private ServerService serverService;
  @Autowired
  private TariffService tariffService;
  @Autowired
  private PlatformTransactionManager transactionManager;

  @MockitoBean
  private MinioService minioService;
  @MockitoBean
  private XuiPanelService xuiPanelService;
  @MockitoBean
  private SubscriptionTrafficStateService trafficStateService;
  @MockitoBean
  private ClientRegistrationRepository clientRegistrationRepository;
  @MockitoBean
  private JwtDecoder jwtDecoder;

  private Server firstServer;
  private Server secondServer;
  private Tariff tariff;

  @BeforeEach
  void setUp() {
    subscriptionRepository.deleteAll();
    tariffRepository.deleteAll();
    serverRepository.deleteAll();
    userRepository.deleteAll();

    firstServer = server("first", SubscriptionFormat.VLESS);
    secondServer = server("second", SubscriptionFormat.VLESS);
    firstServer = serverRepository.save(firstServer);
    secondServer = serverRepository.save(secondServer);

    tariff = new Tariff();
    tariff.setName("Concurrency_" + UUID.randomUUID());
    tariff.setMaxDevices(MAXIMUM_DEVICES);
    tariff.setTrafficLimitGb(TRAFFIC_LIMIT_GB);
    tariff.setDurationOfDays(TARIFF_DURATION_DAYS);
    tariff.setServers(Set.of(firstServer));
    tariff = tariffRepository.save(tariff);
  }

  @Test
  void shouldHoldServerLocksUntilTransactionCommit() throws Exception {
    CountDownLatch lockHeld = new CountDownLatch(LATCH_PARTICIPANTS);
    CountDownLatch release = new CountDownLatch(LATCH_PARTICIPANTS);
    CountDownLatch secondAcquired = new CountDownLatch(LATCH_PARTICIPANTS);
    ExecutorService executor = Executors.newFixedThreadPool(WORKER_COUNT);
    TransactionTemplate transactions = new TransactionTemplate(transactionManager);

    try {
      final Future<?> first = executor.submit(() -> transactions.executeWithoutResult(status -> {
        serverRepository.findAllForUpdate();
        lockHeld.countDown();
        await(release);
      }));
      assertThat(lockHeld.await(LOCK_WAIT_SECONDS, TimeUnit.SECONDS)).isTrue();

      CountDownLatch secondAttemptStarted = new CountDownLatch(LATCH_PARTICIPANTS);
      final Future<?> second = executor.submit(() -> transactions.executeWithoutResult(status -> {
        secondAttemptStarted.countDown();
        serverRepository.findAllForUpdate();
        secondAcquired.countDown();
      }));
      assertThat(secondAttemptStarted.await(LOCK_WAIT_SECONDS, TimeUnit.SECONDS)).isTrue();
      assertThat(secondAcquired.await(BLOCKED_UPDATE_MILLIS, TimeUnit.MILLISECONDS))
          .isFalse();

      release.countDown();
      assertThat(secondAcquired.await(LOCK_WAIT_SECONDS, TimeUnit.SECONDS)).isTrue();
      first.get(TASK_WAIT_SECONDS, TimeUnit.SECONDS);
      second.get(TASK_WAIT_SECONDS, TimeUnit.SECONDS);
    } finally {
      release.countDown();
      executor.shutdownNow();
    }
  }

  @Test
  void shouldKeepTariffFormatsConsistentDuringConcurrentUpdates() throws Exception {
    UpdateServerSubscriptionFormatRequestDto formatRequest =
        new UpdateServerSubscriptionFormatRequestDto(
            ru.maxow.mvpn.model.SubscriptionFormat.JSON);
    CreateUpdateRequestTariffPlanDto tariffRequest = new CreateUpdateRequestTariffPlanDto();
    tariffRequest.setName(tariff.getName());
    tariffRequest.setMaxDevices(tariff.getMaxDevices());
    tariffRequest.setTrafficLimitGb(tariff.getTrafficLimitGb());
    tariffRequest.setDurationOfDays(tariff.getDurationOfDays());
    tariffRequest.setServerIds(List.of(firstServer.getId(), secondServer.getId()));

    CountDownLatch start = new CountDownLatch(LATCH_PARTICIPANTS);
    ExecutorService executor = Executors.newFixedThreadPool(WORKER_COUNT);
    try {
      Future<?> formatUpdate = executor.submit(() -> {
        await(start);
        serverService.updateServerSubscriptionFormat(firstServer.getId(), formatRequest);
      });
      Future<?> membershipUpdate = executor.submit(() -> {
        await(start);
        tariffService.updateTariffPlan(tariff.getId(), tariffRequest);
      });
      start.countDown();

      Throwable formatError = executionError(formatUpdate);
      Throwable membershipError = executionError(membershipUpdate);
      assertThat(formatError).isNull();
      assertThat(membershipError == null || membershipError instanceof BadRequestException)
          .isTrue();

      Server updatedFirst = serverRepository.findById(firstServer.getId()).orElseThrow();
      assertThat(updatedFirst.getSubscriptionFormat()).isEqualTo(SubscriptionFormat.JSON);
      Tariff current = tariffRepository
          .findAllWithServersByServerIds(List.of(firstServer.getId()))
          .stream()
          .filter(item -> item.getId().equals(tariff.getId()))
          .findFirst()
          .orElseThrow();
      assertThat(current.getServers()).allMatch(server ->
          server.getSubscriptionFormat() == SubscriptionFormat.JSON);
    } finally {
      executor.shutdownNow();
    }
  }

  private static Server server(String name, SubscriptionFormat format) {
    Server server = new Server();
    server.setName(name);
    server.setIp("127.0.0.1");
    server.setStatus(ServerStatus.ACTIVE);
    server.setSubscriptionFormat(format);
    return server;
  }

  private static Throwable executionError(Future<?> future) throws Exception {
    try {
      future.get(TASK_WAIT_SECONDS, TimeUnit.SECONDS);
      return null;
    } catch (ExecutionException exception) {
      return exception.getCause();
    }
  }

  private static void await(CountDownLatch latch) {
    try {
      latch.await();
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(exception);
    }
  }
}