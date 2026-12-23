package ru.maxow.mvpn.server;

import org.springframework.web.multipart.MultipartFile;
import ru.maxow.mvpn.model.*;

import java.util.List;
import java.util.Set;

public interface ServerService {
  PageListServerDto getServers(
      Integer page, Integer size, List<String> sort, String status, String search);

  List<ListServerNameAndLocationDto> getServersNameAndLocation();

  GetServerResponseDto getServer(Long id);

  // For service use only
  Set<Server> getServersById(List<Long> ids);

  ServerResponseDto createServer(CreateUpdateServerRequestDto request);

  ServerResponseDto updateServer(Long id, CreateUpdateServerRequestDto request);

  ServerResponseDto updateServerStatus(Long id, ServerStatus status);

  void refreshServerMetrics();

  ServerMetricsStatusDto getServerMetricsStatus();

  ServerResponseDto updateServerIp(Long id, UpdateServerIpRequestDto request);

  ServerResponseDto updateServerSubscriptionFormat(
      Long id, UpdateServerSubscriptionFormatRequestDto request);

  UploadSshKeyResponseDto uploadServerSshKey(MultipartFile file);

  void deleteServer(Long id);
}
