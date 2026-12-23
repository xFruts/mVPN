package ru.maxow.mvpn.server;

import static ru.maxow.mvpn.server.ServerSpecifications.hasStatus;
import static ru.maxow.mvpn.server.ServerSpecifications.nameOrIpContains;
import static ru.maxow.mvpn.util.PaginationUtils.parseSorting;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import ru.maxow.mvpn.minio.MinioService;
import ru.maxow.mvpn.model.CreateUpdateServerRequestDto;
import ru.maxow.mvpn.model.GetServerResponseDto;
import ru.maxow.mvpn.model.ListServerNameAndLocationDto;
import ru.maxow.mvpn.model.PageListServerDto;
import ru.maxow.mvpn.model.ServerMetricsStatusDto;
import ru.maxow.mvpn.model.ServerResponseDto;
import ru.maxow.mvpn.model.ServerStatus;
import ru.maxow.mvpn.model.UpdateServerIpRequestDto;
import ru.maxow.mvpn.model.UpdateServerSubscriptionFormatRequestDto;
import ru.maxow.mvpn.model.UploadSshKeyResponseDto;
import ru.maxow.mvpn.subscription.SubscriptionRepository;
import ru.maxow.mvpn.tariff.Tariff;
import ru.maxow.mvpn.tariff.TariffRepository;
import ru.maxow.mvpn.util.exception.BadRequestException;
import ru.maxow.mvpn.util.exception.NotFoundException;
import ru.maxow.mvpn.xui.config.ConfigCacheService;

@Slf4j
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class ServerServiceImpl implements ServerService {

  ServerRepository serverRepository;
  ServerMapper serverMapper;
  MinioService minioService;
  ServerMonitoringService serverMonitoringService;
  TariffRepository tariffRepository;
  SubscriptionRepository subscriptionRepository;
  ConfigCacheService configCacheService;

  @Override
  public PageListServerDto getServers(Integer page, Integer size, List<String> sort,
                                      String status, String search) {

    Specification<Server> spec = Specification.where(hasStatus(status))
        .and(nameOrIpContains(search));

    Page<Server> servers = serverRepository.findAll(spec, PageRequest.of(
        page, size, parseSorting(sort)));

    return new PageListServerDto()
        .content(servers.getContent().stream().map(serverMapper::toListDto).toList())
        .totalElements(servers.getTotalElements())
        .totalPages(servers.getTotalPages())
        .size(servers.getSize())
        .number(servers.getNumber());
  }

  @Override
  public List<ListServerNameAndLocationDto> getServersNameAndLocation() {
    return serverRepository.findAll().stream()
        .map(serverMapper::toNameAndLocationDto)
        .toList();
  }

  @Override
  public GetServerResponseDto getServer(Long id) {
    return serverRepository
        .findById(id)
        .map(serverMapper::toGetDto)
        .orElseThrow(() -> new NotFoundException("Server", id));
  }

  @Override
  public Set<Server> getServersById(List<Long> ids) {
    return serverRepository.findAllByIdIn(ids);
  }

  @Override
  public ServerResponseDto createServer(CreateUpdateServerRequestDto request) {
    Server server = new Server();
    serverMapper.updateFromDto(request, server);
    server = serverRepository.save(server);
    return serverMapper.toDto(server);
  }

  @Override
  @Transactional
  public ServerResponseDto updateServer(Long id, CreateUpdateServerRequestDto request) {
    if (request.getSubscriptionFormat() != null) {
      serverRepository.findAllForUpdate();
    }
    Server server = serverRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Server", id));
    SubscriptionFormat requestedFormat = request.getSubscriptionFormat() == null
        ? null
        : serverMapper.toEntitySubscriptionFormat(request.getSubscriptionFormat());

    serverMapper.updateFromDto(request, server);
    server = serverRepository.save(server);
    if (requestedFormat != null) {
      updateLinkedSubscriptionFormat(server, requestedFormat);
      server = serverRepository.findById(id)
          .orElseThrow(() -> new NotFoundException("Server", id));
    }
    return serverMapper.toDto(server);
  }

  @Override
  public ServerResponseDto updateServerStatus(Long id, ServerStatus status) {
    Server server = serverRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Server", id));

    server.setStatus(status);
    server = serverRepository.save(server);
    return serverMapper.toDto(server);
  }

  @Override
  public void refreshServerMetrics() {
    serverMonitoringService.refreshServersMetrics();
  }

  @Override
  public ServerMetricsStatusDto getServerMetricsStatus() {
    return new ServerMetricsStatusDto()
        .inProgress(serverMonitoringService.isMetricsUpdateInProgress());
  }

  @Override
  public ServerResponseDto updateServerIp(Long id, UpdateServerIpRequestDto request) {
    Server server = serverRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Server", id));

    server.setIp(request.getIp());
    server = serverRepository.save(server);
    return serverMapper.toDto(server);
  }

  @Override
  @Transactional
  public ServerResponseDto updateServerSubscriptionFormat(
      Long id, UpdateServerSubscriptionFormatRequestDto request) {
    serverRepository.findAllForUpdate();
    Server server = serverRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Server", id));
    SubscriptionFormat format = serverMapper.toEntitySubscriptionFormat(
        request.getSubscriptionFormat());

    updateLinkedSubscriptionFormat(server, format);
    Server updatedServer = serverRepository.findById(id)
        .orElseThrow(() -> new NotFoundException("Server", id));
    return serverMapper.toDto(updatedServer);
  }

  private void updateLinkedSubscriptionFormat(
      Server server, SubscriptionFormat format) {
    List<Long> affectedIds = collectAffectedServerIds(server);
    serverRepository.updateSubscriptionFormat(affectedIds, format);
    evictAffectedUsers(affectedIds);
  }

  private void evictAffectedUsers(List<Long> affectedIds) {
    List<Long> userIds = subscriptionRepository.findUserIdsByServerIds(affectedIds);
    configCacheService.evictAfterCommit(userIds);
  }

  private List<Long> collectAffectedServerIds(Server server) {
    Set<Long> affectedIds = new LinkedHashSet<>();
    Set<Long> pendingIds = new LinkedHashSet<>();
    Set<Long> processedTariffIds = new LinkedHashSet<>();
    affectedIds.add(server.getId());
    pendingIds.add(server.getId());

    while (!pendingIds.isEmpty()) {
      List<Long> batch = List.copyOf(pendingIds);
      pendingIds.clear();
      Set<Server> batchServers = serverRepository.findAllByIdIn(batch);
      for (Server current : batchServers) {
        affectedIds.add(current.getId());
      }

      List<Tariff> tariffs = tariffRepository.findAllWithServersByServerIds(batch);
      for (Tariff tariff : tariffs) {
        if (!processedTariffIds.add(tariff.getId())) {
          continue;
        }
        for (Server linked : tariff.getServers()) {
          if (!affectedIds.contains(linked.getId())) {
            pendingIds.add(linked.getId());
          }
        }
      }
    }

    return affectedIds.stream().sorted().toList();
  }

  @Override
  public UploadSshKeyResponseDto uploadServerSshKey(MultipartFile file) {
    if (file == null || file.isEmpty()) {
      throw new BadRequestException("SSH key file is required");
    }

    String objectKey = minioService.uploadFile(file);
    return new UploadSshKeyResponseDto().objectKey(objectKey);
  }

  @Override
  @Transactional
  public void deleteServer(Long id) {
    try {
      serverRepository.deleteById(id);
    } catch (EmptyResultDataAccessException e) {
      throw new NotFoundException("Server", id);
    }
  }
}
