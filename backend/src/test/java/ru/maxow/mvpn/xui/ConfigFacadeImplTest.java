package ru.maxow.mvpn.xui;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.MessageSource;
import ru.maxow.mvpn.device.UserDeviceService;
import ru.maxow.mvpn.model.ServerStatus;
import ru.maxow.mvpn.model.SubscriptionStatus;
import ru.maxow.mvpn.server.Server;
import ru.maxow.mvpn.server.SubscriptionFormat;
import ru.maxow.mvpn.subscription.Subscription;
import ru.maxow.mvpn.subscription.SubscriptionRepository;
import ru.maxow.mvpn.subscription.traffic.SubscriptionTrafficState;
import ru.maxow.mvpn.subscription.traffic.SubscriptionTrafficStateService;
import ru.maxow.mvpn.tariff.Tariff;
import ru.maxow.mvpn.user.User;
import ru.maxow.mvpn.user.UserRepository;
import ru.maxow.mvpn.util.exception.BadRequestException;
import ru.maxow.mvpn.util.exception.NotFoundException;
import ru.maxow.mvpn.util.exception.XuiUnavailableException;
import ru.maxow.mvpn.xui.config.ConfigCacheService;
import ru.maxow.mvpn.xui.config.ConfigFacadeImpl;
import ru.maxow.mvpn.xui.config.ConfigSyncService;
import ru.maxow.mvpn.xui.dto.SubscriptionConfigPayload;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
@DisplayName("ConfigFacadeImpl - Unit тесты")
class ConfigFacadeImplTest {

  @Mock
  private XuiPanelService xuiPanelService;
  @Mock
  private UserRepository userRepository;
  @Mock
  private SubscriptionRepository subscriptionRepository;
  @Mock
  private SubscriptionTrafficStateService trafficStateService;
  @Mock
  private ConfigCacheService configCacheService;
  @Mock
  private ConfigSyncService configSyncService;
  @Mock
  private UserDeviceService userDeviceService;
  @Mock
  private MessageSource messageSource;

  private final AtomicLong revision = new AtomicLong();

  @InjectMocks
  private ConfigFacadeImpl configFacade;

  @BeforeEach
  void setUp() throws Exception {
    java.lang.reflect.Field field = ConfigFacadeImpl.class.getDeclaredField("objectMapper");
    field.setAccessible(true);
    field.set(configFacade, new ObjectMapper());
    revision.set(0);

    org.mockito.Mockito.lenient()
        .when(configCacheService.getRevision(anyLong()))
        .thenAnswer(invocation -> revision.get());
    org.mockito.Mockito.lenient()
        .when(configCacheService.putIfRevision(
            anyLong(), any(SubscriptionConfigPayload.class), anyLong()))
        .thenAnswer(invocation -> {
          long expectedRevision = invocation.getArgument(2);
          if (revision.get() != expectedRevision) {
            return false;
          }
          revision.incrementAndGet();
          return true;
        });

    SubscriptionTrafficState defaultTrafficState = new SubscriptionTrafficState();
    defaultTrafficState.setUsedBytes(0L);
    org.mockito.Mockito.lenient()
        .when(trafficStateService.syncTrafficForSubscription(
            any(User.class), any(Subscription.class)))
        .thenReturn(defaultTrafficState);

    org.mockito.Mockito.lenient()
        .when(configCacheService.get(anyLong()))
        .thenReturn(null);
    org.mockito.Mockito.lenient()
        .doNothing()
        .when(configSyncService)
        .asyncSyncSubscription(any(UUID.class));
  }

  @Test
  @DisplayName("Должен выбросить NotFoundException, если пользователь не найден")
  void shouldThrowWhenUserNotFound() {
    UUID code = UUID.randomUUID();
    when(userRepository.findByVerificationCode(code)).thenReturn(Optional.empty());
    assertThatThrownBy(() -> configFacade.getSubscriptionConfig(code))
        .isInstanceOf(NotFoundException.class);
  }

  @Test
  @DisplayName("Должен вернуть base64-конфиг, пропуская серверы с ошибками")
  void shouldReturnBase64ConfigAndSkipUnavailableServers() {
    UUID code = UUID.randomUUID();
    User user = user(100L, "ivanov");
    Server server1 = server(1L, "Moscow-1");
    Server server2 = server(2L, "SPB-1");
    Subscription subscription = activeSubscription(user, Set.of(server1, server2));

    when(userRepository.findByVerificationCode(code)).thenReturn(Optional.of(user));
    when(subscriptionRepository.findFirstByUser_IdOrderByStartDateDesc(user.getId()))
        .thenReturn(Optional.of(subscription));
    doThrow(new XuiUnavailableException("xui temporarily unavailable"))
        .when(xuiPanelService).createOrUpdateClient(server1, user, subscription);
    doNothing().when(xuiPanelService).createOrUpdateClient(server2, user, subscription);
    when(xuiPanelService.getVlessConfig(server2, user)).thenReturn("vless://ok-2");

    SubscriptionConfigPayload payload = configFacade.getSubscriptionConfig(code);
    String decoded = new String(
        Base64.getDecoder().decode(payload.body()), StandardCharsets.UTF_8);

    assertThat(payload.format()).isEqualTo(SubscriptionFormat.VLESS);
    assertThat(decoded).isEqualTo("vless://ok-2");
  }

  @Test
  void shouldCacheWithRevisionCapturedBeforeSubscriptionRead() {
    UUID code = UUID.randomUUID();
    User user = user(101L, "concurrent");
    Server server = server(1L, "Moscow-1");
    Subscription subscription = activeSubscription(user, Set.of(server));
    revision.set(10L);

    when(userRepository.findByVerificationCode(code)).thenReturn(Optional.of(user));
    when(subscriptionRepository.findFirstByUser_IdOrderByStartDateDesc(user.getId()))
        .thenAnswer(invocation -> {
          revision.set(11L);
          return Optional.of(subscription);
        });
    doNothing().when(xuiPanelService)
        .createOrUpdateClient(server, user, subscription);
    when(xuiPanelService.getVlessConfig(server, user)).thenReturn("vless://test");

    configFacade.getSubscriptionConfig(code);

    verify(configCacheService).putIfRevision(
        eq(user.getId()), any(SubscriptionConfigPayload.class), eq(10L));
  }

  @Test
  void shouldRetryWithFreshSnapshotWhenRevisionChangesDuringGeneration() {
    UUID code = UUID.randomUUID();
    User user = user(102L, "cached-fresh");
    Server server = server(1L, "Moscow-1");
    Subscription subscription = activeSubscription(user, Set.of(server));
    SubscriptionConfigPayload current = new SubscriptionConfigPayload(
        "fresh", SubscriptionFormat.VLESS, null);

    when(userRepository.findByVerificationCode(code)).thenReturn(Optional.of(user));
    when(subscriptionRepository.findFirstByUser_IdOrderByStartDateDesc(user.getId()))
        .thenReturn(Optional.of(subscription));
    when(configCacheService.get(user.getId())).thenReturn(null, current);
    when(configCacheService.putIfRevision(
        eq(user.getId()), any(SubscriptionConfigPayload.class), anyLong()))
        .thenReturn(false);
    doNothing().when(xuiPanelService)
        .createOrUpdateClient(server, user, subscription);
    when(xuiPanelService.getVlessConfig(server, user)).thenReturn("vless://stale");

    SubscriptionConfigPayload result = configFacade.getSubscriptionConfig(code);

    assertThat(result.body()).isEqualTo("fresh");
    verify(subscriptionRepository, times(2))
        .findFirstByUser_IdOrderByStartDateDesc(user.getId());
  }

  @Test
  void shouldRetryWhenRevisionChangesAndCacheRemainsEmpty() {
    UUID code = UUID.randomUUID();
    User user = user(103L, "retry");
    Server server = server(1L, "Moscow-1");
    Subscription subscription = activeSubscription(user, Set.of(server));
    revision.set(10L);

    when(userRepository.findByVerificationCode(code)).thenReturn(Optional.of(user));
    when(subscriptionRepository.findFirstByUser_IdOrderByStartDateDesc(user.getId()))
        .thenReturn(Optional.of(subscription));
    doNothing().when(xuiPanelService)
        .createOrUpdateClient(server, user, subscription);
    when(xuiPanelService.getVlessConfig(server, user)).thenAnswer(invocation -> {
      revision.compareAndSet(10L, 11L);
      return "vless://fresh";
    });

    SubscriptionConfigPayload result = configFacade.getSubscriptionConfig(code);
    String decoded = new String(
        Base64.getDecoder().decode(result.body()), StandardCharsets.UTF_8);

    assertThat(decoded).isEqualTo("vless://fresh");
    verify(xuiPanelService, times(2)).getVlessConfig(server, user);
  }

  @Test
  void shouldRevalidateCacheHitAfterAsyncRefresh() {
    UUID code = UUID.randomUUID();
    User user = user(104L, "async-race");
    Server server = server(1L, "Moscow-1");
    Subscription subscription = activeSubscription(user, Set.of(server));
    SubscriptionConfigPayload cached = new SubscriptionConfigPayload(
        "cached", SubscriptionFormat.VLESS, null);

    when(userRepository.findByVerificationCode(code)).thenReturn(Optional.of(user));
    when(subscriptionRepository.findFirstByUser_IdOrderByStartDateDesc(user.getId()))
        .thenReturn(Optional.of(subscription));
    when(configCacheService.get(user.getId())).thenReturn(cached);
    doAnswer(invocation -> {
      revision.compareAndSet(0L, 1L);
      return null;
    }).when(configSyncService).asyncSyncSubscription(code);

    SubscriptionConfigPayload result = configFacade.getSubscriptionConfig(code);

    assertThat(result.body()).isEqualTo("cached");
    verify(configSyncService, times(2)).asyncSyncSubscription(code);
  }

  private User user(Long id, String fullName) {
    User user = new User();
    user.setId(id);
    user.setFullName(fullName);
    return user;
  }

  private Server server(Long id, String name) {
    Server server = new Server();
    server.setId(id);
    server.setName(name);
    server.setStatus(ServerStatus.ACTIVE);
    return server;
  }

  private Subscription activeSubscription(User user, Set<Server> servers) {
    Tariff tariff = new Tariff();
    tariff.setServers(servers);
    tariff.setTrafficLimitGb(100);
    Subscription subscription = new Subscription();
    subscription.setUser(user);
    subscription.setStatus(SubscriptionStatus.ACTIVE);
    subscription.setEndDate(OffsetDateTime.now().plusDays(30));
    subscription.setTariff(tariff);
    return subscription;
  }

  @Test
  @DisplayName("recordDeviceAccess делегирует вызов в UserDeviceService")
  void shouldDelegateRecordDeviceAccessToUserDeviceService() {
    UUID code = UUID.randomUUID();
    configFacade.recordDeviceAccess(code, "Happ/4.8.0", "1.2.3.4", "hwid-123");

    verify(userDeviceService).recordAccessSafely(code, "Happ/4.8.0", "1.2.3.4", "hwid-123");
  }
}
