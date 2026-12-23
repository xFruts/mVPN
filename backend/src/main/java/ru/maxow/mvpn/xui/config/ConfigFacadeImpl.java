package ru.maxow.mvpn.xui.config;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;
import ru.maxow.mvpn.device.UserDeviceService;
import ru.maxow.mvpn.model.ServerStatus;
import ru.maxow.mvpn.server.Server;
import ru.maxow.mvpn.server.SubscriptionFormat;
import ru.maxow.mvpn.subscription.Subscription;
import ru.maxow.mvpn.subscription.SubscriptionRepository;
import ru.maxow.mvpn.subscription.traffic.SubscriptionTrafficState;
import ru.maxow.mvpn.subscription.traffic.SubscriptionTrafficStateService;
import ru.maxow.mvpn.user.User;
import ru.maxow.mvpn.user.UserRepository;
import ru.maxow.mvpn.util.exception.BadRequestException;
import ru.maxow.mvpn.util.exception.NotFoundException;
import ru.maxow.mvpn.util.exception.XuiUnavailableException;
import ru.maxow.mvpn.xui.XuiPanelService;
import ru.maxow.mvpn.xui.dto.SubscriptionConfigPayload;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ConfigFacadeImpl implements ConfigFacade {

  private static final int MAX_CACHE_RETRY_ATTEMPTS = 2;

  XuiPanelService xuiPanelService;
  UserRepository userRepository;
  SubscriptionRepository subscriptionRepository;
  SubscriptionTrafficStateService trafficStateService;
  ObjectMapper objectMapper;
  ConfigCacheService configCacheService;
  ConfigSyncService configSyncService;
  UserDeviceService userDeviceService;
  MessageSource messageSource;

  @Override
  public SubscriptionConfigPayload getSubscriptionConfig(UUID verificationCode) {
    return getSubscriptionConfig(verificationCode, 0);
  }

  private SubscriptionConfigPayload getSubscriptionConfig(
      UUID verificationCode, int attempt) {
    User user = userRepository.findByVerificationCode(verificationCode)
        .orElseThrow(() -> new NotFoundException("User by verification code"));
    long cacheRevision = configCacheService.getRevision(user.getId());

    Subscription subscription = subscriptionRepository
        .findFirstWithTariffAndServersByUser_IdOrderByStartDateDesc(user.getId())
        .or(() -> subscriptionRepository.findFirstByUser_IdOrderByStartDateDesc(user.getId()))
        .orElseThrow(() -> new NotFoundException("Subscription for user"));

    if (!subscription.isActive()) {
      throw new BadRequestException("Subscription is not active or expired for user");
    }

    long trafficLimitBytes = subscription.getTrafficLimitBytes();
    SubscriptionTrafficState cachedTrafficState = trafficStateService
        .getTrafficStateBySubscriptionId(subscription.getId())
        .orElse(null);
    if (cachedTrafficState != null && cachedTrafficState.isLimitExceeded(trafficLimitBytes)) {
      throw new BadRequestException("Traffic limit exceeded for subscription");
    }

    SubscriptionConfigPayload cached = configCacheService.get(user.getId());
    if (cached != null) {
      if (configCacheService.getRevision(user.getId()) == cacheRevision) {
        log.debug("Returning cached payload for verificationCode={}", verificationCode);
        configSyncService.asyncSyncSubscription(verificationCode);
        if (configCacheService.getRevision(user.getId()) == cacheRevision) {
          return withSubscriptionInfo(cached, subscription, cachedTrafficState);
        }
      }
      if (attempt < MAX_CACHE_RETRY_ATTEMPTS) {
        return getSubscriptionConfig(verificationCode, attempt + 1);
      }
      throw configurationChanged();
    }

    SubscriptionTrafficState trafficState =
        trafficStateService.syncTrafficForSubscription(user, subscription);
    if (trafficState != null && trafficState.isLimitExceeded(trafficLimitBytes)) {
      throw new BadRequestException("Traffic limit exceeded for subscription");
    }

    List<ResolvedServerConfig> configs = getActiveServersByUserSubscription(subscription)
        .stream()
        .map(server -> {
          try {
            xuiPanelService.createOrUpdateClient(server, user, subscription);

            SubscriptionFormat format = server.getSubscriptionFormat();
            String config = format == SubscriptionFormat.JSON
                ? xuiPanelService.getJsonConfig(server, user)
                : xuiPanelService.getVlessConfig(server, user);
            return new ResolvedServerConfig(server, config, format);
          } catch (XuiUnavailableException e) {
            log.warn("XUI is unavailable for server {}: {}", server, e.getMessage());
            return null;
          } catch (RuntimeException e) {
            log.error("Unexpected error getting config from server {}: {}",
                server, e.getMessage(), e);
            return null;
          }
        })
        .filter(java.util.Objects::nonNull)
        .toList();

    if (configs.isEmpty()) {
      throw new NotFoundException("No configs found for user");
    }

    String subscriptionInfo = formatSubscriptionInfo(subscription, trafficState);
    SubscriptionConfigPayload payload = resolvePayload(configs, subscriptionInfo);
    boolean stored = false;
    try {
      stored = configCacheService.putIfRevision(user.getId(), payload, cacheRevision);
    } catch (Exception e) {
      log.warn("Failed caching config for userId={}: {}", user.getId(), e.getMessage());
    }
    if (stored && configCacheService.getRevision(user.getId()) == cacheRevision + 1) {
      return payload;
    }

    if (attempt < MAX_CACHE_RETRY_ATTEMPTS) {
      return getSubscriptionConfig(verificationCode, attempt + 1);
    }
    throw configurationChanged();
  }

  private SubscriptionConfigPayload withSubscriptionInfo(
      SubscriptionConfigPayload payload, Subscription subscription,
      SubscriptionTrafficState trafficState) {
    return new SubscriptionConfigPayload(
        payload.body(), payload.format(),
        formatSubscriptionInfo(subscription, trafficState));
  }

  private BadRequestException configurationChanged() {
    return new BadRequestException(messageSource.getMessage(
        "subscription.config.changed", null, LocaleContextHolder.getLocale()));
  }

  private String formatSubscriptionInfo(
      Subscription subscription,
      SubscriptionTrafficState trafficState) {
    long trafficLimitBytes = subscription.getTrafficLimitBytes();
    long expireSec = subscription.getEndDate().toInstant().getEpochSecond();
    long upload = trafficState != null ? trafficState.getEffectiveUploadBytes() : 0L;
    long download = trafficState != null ? trafficState.getEffectiveDownloadBytes() : 0L;

    return String.format(
        "upload=%d; download=%d; total=%d; expire=%d",
        upload,
        download,
        trafficLimitBytes,
        expireSec
    );
  }

  private List<Server> getActiveServersByUserSubscription(Subscription subscription) {
    return subscription.getTariff().getServers().stream()
        .filter(server -> server.getStatus() == ServerStatus.ACTIVE)
        .toList();
  }

  private SubscriptionConfigPayload resolvePayload(
      List<ResolvedServerConfig> configs,
      String subscriptionInfo) {
    Set<SubscriptionFormat> formats = configs.stream()
        .map(ResolvedServerConfig::format)
        .collect(Collectors.toSet());

    if (formats.size() > 1) {
      throw new BadRequestException(messageSource.getMessage(
          "subscription.config.mixedFormats", null, LocaleContextHolder.getLocale()));
    }

    SubscriptionFormat format = formats.iterator().next();

    if (format == SubscriptionFormat.JSON) {
      try {
        ArrayNode jsonArray = objectMapper.createArrayNode();
        for (ResolvedServerConfig cfg : configs) {
          try {
            jsonArray.add(objectMapper.readTree(cfg.config()));
          } catch (Exception e) {
            log.warn("Failed to parse JSON for server {}, skipping. Error: {}",
                cfg.server().getId(), e.getMessage());
          }
        }

        if (jsonArray.isEmpty()) {
          throw new BadRequestException("No valid JSON configs found to combine");
        }

        String combinedConfigs = objectMapper.writeValueAsString(jsonArray);
        log.debug("Combined {} JSON configs into array", jsonArray.size());
        return new SubscriptionConfigPayload(
            combinedConfigs, SubscriptionFormat.JSON, subscriptionInfo);
      } catch (BadRequestException e) {
        throw e;
      } catch (Exception e) {
        log.error("Failed to combine JSON configs", e);
        throw new BadRequestException("Failed to combine JSON configs: " + e.getMessage());
      }
    }

    String combinedConfigs = configs.stream()
        .map(ResolvedServerConfig::config)
        .collect(Collectors.joining("\n"));
    String encoded = Base64.getEncoder().encodeToString(
        combinedConfigs.getBytes(StandardCharsets.UTF_8));
    return new SubscriptionConfigPayload(encoded, SubscriptionFormat.VLESS, subscriptionInfo);
  }

  @Override
  public void recordDeviceAccess(
      UUID verificationCode,
      String userAgent,
      String clientIp,
      String hwid
  ) {
    if (userDeviceService != null) {
      userDeviceService.recordAccessSafely(verificationCode, userAgent, clientIp, hwid);
    }
  }
}
