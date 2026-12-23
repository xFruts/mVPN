package ru.maxow.mvpn.tariff;

import java.util.List;
import java.util.Set;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.maxow.mvpn.model.CreateUpdateRequestTariffPlanDto;
import ru.maxow.mvpn.model.TariffPlanResponseDto;
import ru.maxow.mvpn.server.Server;
import ru.maxow.mvpn.server.ServerRepository;
import ru.maxow.mvpn.server.ServerService;
import ru.maxow.mvpn.subscription.SubscriptionRepository;
import ru.maxow.mvpn.util.exception.BadRequestException;
import ru.maxow.mvpn.util.exception.NotFoundException;
import ru.maxow.mvpn.xui.config.ConfigCacheService;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TariffServiceImpl implements TariffService {

  TariffRepository tariffPlanRepository;
  TariffMapper tariffMapper;
  ServerService serverService;
  ServerRepository serverRepository;
  MessageSource messageSource;
  SubscriptionRepository subscriptionRepository;
  ConfigCacheService configCacheService;

  @Override
  @Transactional
  public TariffPlanResponseDto createTariffPlan(CreateUpdateRequestTariffPlanDto dto) {
    serverRepository.findAllForUpdate();
    Tariff tariff = new Tariff();
    tariffMapper.updateFromDto(dto, tariff);

    if (dto.getServerIds().isEmpty()) {
      throw new BadRequestException("ServerIds is empty");
    }
    for (Long serverId : dto.getServerIds()) {
      if (!serverRepository.existsById(serverId)) {
        throw new NotFoundException("Server", serverId);
      }
    }
    updateServers(tariff, dto.getServerIds());
    Tariff createdTariff = tariffPlanRepository.save(tariff);
    evictTariffUsersAfterCommit(createdTariff.getId());
    return tariffMapper.toResponseDto(createdTariff);
  }

  @Override
  @Transactional
  public TariffPlanResponseDto updateTariffPlan(Long id, CreateUpdateRequestTariffPlanDto dto) {
    serverRepository.findAllForUpdate();
    Tariff existingTariff = tariffPlanRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Tariff", id));

    tariffMapper.updateFromDto(dto, existingTariff);

    if (dto.getServerIds().isEmpty()) {
      throw new BadRequestException("ServerIds is empty");
    }
    for (Long serverId : dto.getServerIds()) {
      if (!serverRepository.existsById(serverId)) {
        throw new NotFoundException("Server", serverId);
      }
    }

    updateServers(existingTariff, dto.getServerIds());
    Tariff updatedTariff = tariffPlanRepository.save(existingTariff);
    evictTariffUsersAfterCommit(updatedTariff.getId());
    return tariffMapper.toResponseDto(updatedTariff);
  }

  private void evictTariffUsersAfterCommit(Long tariffId) {
    List<Long> userIds = subscriptionRepository.findUserIdsByTariffIds(List.of(tariffId));
    configCacheService.evictAfterCommit(userIds);
  }

  private void updateServers(Tariff tariff, List<Long> serverIds) {
    Set<Server> servers = serverService.getServersById(serverIds);
    long formats = servers.stream()
        .map(Server::getSubscriptionFormat)
        .distinct()
        .count();
    if (formats > 1) {
      throw new BadRequestException(messageSource.getMessage(
          "tariff.servers.mixedFormats", null, LocaleContextHolder.getLocale()));
    }
    tariff.setServers(servers);
  }

  @Override
  @Transactional(readOnly = true)
  public List<TariffPlanResponseDto> getAllTariffPlans() {
    return tariffPlanRepository.findAll().stream()
        .map(tariffMapper::toResponseDto)
        .toList();
  }

  @Override
  @Transactional(readOnly = true)
  public TariffPlanResponseDto getTariffPlanById(Long id) {
    return tariffPlanRepository.findById(id)
        .map(tariffMapper::toResponseDto)
        .orElseThrow(() -> new NotFoundException("Tariff", id));
  }

  @Override
  @Transactional
  public void deleteTariffPlan(Long id) {
    if (tariffPlanRepository.existsById(id)) {
      tariffPlanRepository.deleteById(id);
    } else {
      throw new NotFoundException("Tariff", id);
    }
  }
}
