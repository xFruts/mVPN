package ru.maxow.mvpn.server;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import ru.maxow.mvpn.model.*;
import ru.maxow.mvpn.subscription.SubscriptionRepository;
import ru.maxow.mvpn.tariff.Tariff;
import ru.maxow.mvpn.tariff.TariffRepository;
import ru.maxow.mvpn.util.exception.NotFoundException;
import ru.maxow.mvpn.xui.config.ConfigCacheService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ServerService - Unit тесты (бизнес-логика)")
class ServerServiceTest {

  @Mock
  private ServerRepository serverRepository;

  @Mock
  private ServerMapper serverMapper;

  @Mock
  private ServerMonitoringService serverMonitoringService;

  @Mock
  private TariffRepository tariffRepository;

  @Mock
  private SubscriptionRepository subscriptionRepository;

  @Mock
  private ConfigCacheService configCacheService;

  @InjectMocks
  private ServerServiceImpl serverService;

  private Server testServer;

  @BeforeEach
  void setUp() {
    testServer = new Server();
    testServer.setId(1L);
    testServer.setName("Moscow-1");
    testServer.setLocation("RU-MOW");
    testServer.setIp("1.1.1.1");
    testServer.setStatus(ServerStatus.ACTIVE);
    testServer.setMaxUsers(200);
    testServer.setMaxTraffic(1000);
  }

  @Nested
  @DisplayName("Получение серверов (GET /v1/servers)")
  class GetServersTests {

    @Test
    @DisplayName("Должен вернуть страницу серверов без сортировки, если sort = null")
    void shouldReturnServersPageWithUnsortedWhenSortIsNull() {
      ListServerDto listDto = new ListServerDto();
      listDto.setId(1L);
      listDto.setName("Moscow-1");

      Page<Server> page = new PageImpl<>(
          List.of(testServer),
          PageRequest.of(0, 10, Sort.unsorted()),
          1
      );

      when(serverRepository.findAll(any(Specification.class), any(Pageable.class)))
          .thenReturn(page);
      when(serverMapper.toListDto(testServer)).thenReturn(listDto);

      PageListServerDto result = serverService.getServers(0, 10, null, null, null);

      assertThat(result).isNotNull();
      assertThat(result.getContent()).hasSize(1);
      assertThat(result.getContent().getFirst().getName()).isEqualTo("Moscow-1");
      assertThat(result.getTotalElements()).isEqualTo(1L);
      assertThat(result.getTotalPages()).isEqualTo(1);
      assertThat(result.getSize()).isEqualTo(10);
      assertThat(result.getNumber()).isEqualTo(0);

      ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
      verify(serverRepository).findAll(any(Specification.class), pageableCaptor.capture());
      assertThat(pageableCaptor.getValue().getSort().isUnsorted()).isTrue();
      verify(serverMapper).toListDto(testServer);
    }

    @Test
    @DisplayName("Должен применить sort-параметры с desc и asc")
    void shouldApplySortFromRequest() {
      when(serverRepository.findAll(any(Specification.class), any(Pageable.class)))
          .thenReturn(Page.empty());

      serverService.getServers(0, 20, List.of("name,desc", "location,asc"), null, null);

      ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
      verify(serverRepository).findAll(any(Specification.class), pageableCaptor.capture());

      Sort sort = pageableCaptor.getValue().getSort();
      assertThat(sort.getOrderFor("name")).isNotNull();
      assertThat(sort.getOrderFor("name").isDescending()).isTrue();
      assertThat(sort.getOrderFor("location")).isNotNull();
      assertThat(sort.getOrderFor("location").isAscending()).isTrue();
      assertThat(pageableCaptor.getValue().getPageNumber()).isEqualTo(0);
      assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(20);
    }
  }

  @Nested
  @DisplayName("Получение id/name/location (GET /v1/servers/name-and-location)")
  class GetServersNameAndLocationTests {

    @Test
    @DisplayName("Должен вернуть список серверов с id, name и location")
    void shouldReturnServersNameAndLocation() {
      ListServerNameAndLocationDto dto = new ListServerNameAndLocationDto()
          .id(1L)
          .name("Moscow-1")
          .location("RU");

      when(serverRepository.findAll()).thenReturn(List.of(testServer));
      when(serverMapper.toNameAndLocationDto(testServer)).thenReturn(dto);

      List<ListServerNameAndLocationDto> result = serverService.getServersNameAndLocation();

      assertThat(result).hasSize(1);
      assertThat(result.getFirst().getId()).isEqualTo(1L);
      assertThat(result.getFirst().getName()).isEqualTo("Moscow-1");
      assertThat(result.getFirst().getLocation()).isEqualTo("RU");

      verify(serverRepository).findAll();
      verify(serverMapper).toNameAndLocationDto(testServer);
    }

    @Test
    @DisplayName("Должен вернуть пустой список, если серверов нет")
    void shouldReturnEmptyListWhenNoServers() {
      when(serverRepository.findAll()).thenReturn(List.of());

      List<ListServerNameAndLocationDto> result = serverService.getServersNameAndLocation();

      assertThat(result).isEmpty();
      verify(serverRepository).findAll();
      verifyNoInteractions(serverMapper);
    }
  }

  @Nested
  @DisplayName("Получение сервера по id (GET /v1/servers/{id})")
  class GetServerByIdTests {

    @Test
    @DisplayName("Должен вернуть сервер по id")
    void shouldReturnServerById() {
      GetServerResponseDto dto = new GetServerResponseDto();
      dto.setId(1L);
      dto.setName("Moscow-1");

      when(serverRepository.findById(1L)).thenReturn(Optional.of(testServer));
      when(serverMapper.toGetDto(testServer)).thenReturn(dto);

      GetServerResponseDto result = serverService.getServer(1L);

      assertThat(result).isNotNull();
      assertThat(result.getId()).isEqualTo(1L);
      assertThat(result.getName()).isEqualTo("Moscow-1");

      verify(serverRepository).findById(1L);
      verify(serverMapper).toGetDto(testServer);
    }

    @Test
    @DisplayName("Должен выбросить NotFoundException для несуществующего сервера")
    void shouldThrowNotFoundWhenServerIsMissing() {
      when(serverRepository.findById(404L)).thenReturn(Optional.empty());

      assertThatThrownBy(() -> serverService.getServer(404L))
          .isInstanceOf(NotFoundException.class)
          .satisfies(error -> {
            NotFoundException exception = (NotFoundException) error;
            assertThat(exception.getEntityName()).isEqualTo("Server");
            assertThat(exception.getIdentifier()).isEqualTo("404");
          });

      verify(serverRepository).findById(404L);
      verify(serverMapper, never()).toDto(any());
    }
  }

  @Nested
  @DisplayName("Получение серверов по списку id")
  class GetServersByIdsTests {

    @Test
    @DisplayName("Должен вернуть set серверов по id")
    void shouldReturnServersByIds() {
      Set<Server> expected = Set.of(testServer);
      when(serverRepository.findAllByIdIn(List.of(1L))).thenReturn(expected);

      Set<Server> result = serverService.getServersById(List.of(1L));

      assertThat(result).containsExactly(testServer);
      verify(serverRepository).findAllByIdIn(List.of(1L));
    }
  }

  @Nested
  @DisplayName("Создание сервера (POST /v1/servers)")
  class CreateServerTests {

    @Test
    @DisplayName("Должен успешно создать сервер")
    void shouldCreateServerSuccessfully() {
      CreateUpdateServerRequestDto request = new CreateUpdateServerRequestDto();
      request.setName("SPB-1");
      request.setLocation("RU-SPE");
      request.setIp("2.2.2.2");
      request.setStatus(ServerStatus.ACTIVE);
      request.setMaxUsers(300);
      request.setMaxTraffic(1500);

      Server savedServer = new Server();
      savedServer.setId(2L);
      savedServer.setName("SPB-1");

      ServerResponseDto response = new ServerResponseDto();
      response.setId(2L);
      response.setName("SPB-1");

      doAnswer(invocation -> {
        CreateUpdateServerRequestDto dto = invocation.getArgument(0);
        Server target = invocation.getArgument(1);
        target.setName(dto.getName());
        target.setLocation(dto.getLocation());
        target.setIp(dto.getIp());
        target.setStatus(dto.getStatus());
        target.setMaxUsers(dto.getMaxUsers());
        target.setMaxTraffic(dto.getMaxTraffic());
        return null;
      }).when(serverMapper).updateFromDto(eq(request), any(Server.class));
      when(serverRepository.save(any(Server.class))).thenReturn(savedServer);
      when(serverMapper.toDto(savedServer)).thenReturn(response);

      ServerResponseDto result = serverService.createServer(request);

      assertThat(result).isNotNull();
      assertThat(result.getId()).isEqualTo(2L);
      assertThat(result.getName()).isEqualTo("SPB-1");

      verify(serverMapper).updateFromDto(eq(request), any(Server.class));
      verify(serverRepository).save(any(Server.class));
      verify(serverMapper).toDto(savedServer);
    }
  }

  @Nested
  @DisplayName("Обновление сервера (PUT /v1/servers/{id})")
  class UpdateServerTests {

    @Test
    @DisplayName("Должен успешно обновить сервер")
    void shouldUpdateServerSuccessfully() {
      CreateUpdateServerRequestDto request = new CreateUpdateServerRequestDto();
      request.setName("Moscow-1-updated");
      request.setLocation("RU-MOW");
      request.setIp("1.1.1.2");
      request.setStatus(ServerStatus.MAINTENANCE);
      request.setMaxUsers(250);
      request.setMaxTraffic(1200);

      Server updated = new Server();
      updated.setId(1L);
      updated.setName("Moscow-1-updated");
      updated.setStatus(ServerStatus.MAINTENANCE);

      ServerResponseDto response = new ServerResponseDto();
      response.setId(1L);
      response.setName("Moscow-1-updated");
      response.setStatus(ServerStatus.MAINTENANCE);

      when(serverRepository.findById(1L)).thenReturn(Optional.of(testServer));
      doAnswer(invocation -> {
        CreateUpdateServerRequestDto dto = invocation.getArgument(0);
        Server target = invocation.getArgument(1);
        target.setName(dto.getName());
        target.setStatus(dto.getStatus());
        return null;
      }).when(serverMapper).updateFromDto(request, testServer);
      when(serverRepository.save(testServer)).thenReturn(updated);
      when(serverMapper.toDto(updated)).thenReturn(response);

      ServerResponseDto result = serverService.updateServer(1L, request);

      assertThat(result).isNotNull();
      assertThat(result.getId()).isEqualTo(1L);
      assertThat(result.getName()).isEqualTo("Moscow-1-updated");
      assertThat(result.getStatus()).isEqualTo(ServerStatus.MAINTENANCE);

      verify(serverRepository).findById(1L);
      verify(serverMapper).updateFromDto(request, testServer);
      verify(serverRepository).save(testServer);
      verify(serverMapper).toDto(updated);
    }

    @Test
    void shouldUpdateLinkedServersWhenFullUpdateChangesFormat() {
      testServer.setSubscriptionFormat(SubscriptionFormat.VLESS);
      CreateUpdateServerRequestDto request = new CreateUpdateServerRequestDto();
      request.setSubscriptionFormat(
          ru.maxow.mvpn.model.SubscriptionFormat.JSON);
      Server updated = new Server();
      updated.setId(1L);
      updated.setSubscriptionFormat(SubscriptionFormat.JSON);
      ServerResponseDto response = new ServerResponseDto();
      response.setSubscriptionFormat(
          ru.maxow.mvpn.model.SubscriptionFormat.JSON);

      when(serverMapper.toEntitySubscriptionFormat(
          ru.maxow.mvpn.model.SubscriptionFormat.JSON))
          .thenReturn(SubscriptionFormat.JSON);
      when(serverRepository.findById(1L))
          .thenReturn(Optional.of(testServer), Optional.of(updated));
      when(serverRepository.save(testServer)).thenReturn(testServer);
      when(serverRepository.findAllByIdIn(List.of(1L)))
          .thenReturn(Set.of(testServer));
      when(tariffRepository.findAllWithServersByServerIds(List.of(1L)))
          .thenReturn(List.of());
      when(serverRepository.updateSubscriptionFormat(
          List.of(1L), SubscriptionFormat.JSON)).thenReturn(1);
      when(subscriptionRepository.findUserIdsByServerIds(List.of(1L)))
          .thenReturn(List.of());
      when(serverMapper.toDto(updated)).thenReturn(response);

      ServerResponseDto result = serverService.updateServer(1L, request);

      assertThat(result.getSubscriptionFormat())
          .isEqualTo(ru.maxow.mvpn.model.SubscriptionFormat.JSON);
      verify(serverRepository).findAllForUpdate();
      verify(serverRepository).save(testServer);
      verify(serverRepository).updateSubscriptionFormat(
          List.of(1L), SubscriptionFormat.JSON);
      verify(serverMapper).toDto(updated);
    }

    @Test
    @DisplayName("Должен выбросить NotFoundException при обновлении несуществующего сервера")
    void shouldThrowNotFoundOnUpdateForNonExistentServer() {
      CreateUpdateServerRequestDto request = new CreateUpdateServerRequestDto();
      request.setName("missing");

      when(serverRepository.findById(999L)).thenReturn(Optional.empty());

      assertThatThrownBy(() -> serverService.updateServer(999L, request))
          .isInstanceOf(NotFoundException.class)
          .satisfies(error -> {
            NotFoundException exception = (NotFoundException) error;
            assertThat(exception.getEntityName()).isEqualTo("Server");
            assertThat(exception.getIdentifier()).isEqualTo("999");
          });

      verify(serverRepository).findById(999L);
      verify(serverRepository, never()).save(any());
      verify(serverMapper, never()).toDto(any());
    }
  }

  @Nested
  @DisplayName("Обновление IP сервера (PATCH /v1/servers/{id}/ip)")
  class UpdateServerIpTests {

    @Test
    @DisplayName("Должен изменить IP, сохранив остальные данные сервера")
    void shouldUpdateIpWithoutChangingOtherServerFields() {
      testServer.setCountryEmoji("🇷🇺");
      testServer.setLogin("test-ssh-login");
      testServer.setPassword("test-ssh-password");
      testServer.setSshPrivateKeyObjectKey("test-ssh-key");
      testServer.setXuiLogin("test-xui-login");
      testServer.setXuiPassword("test-xui-password");
      testServer.setXuiAuthToken("test-xui-token");
      testServer.setPort(2053);
      testServer.setWebBasePath("test-panel-path");
      UpdateServerIpRequestDto request = new UpdateServerIpRequestDto();
      request.setIp("2.2.2.2");

      ServerResponseDto response = new ServerResponseDto();
      response.setId(1L);
      response.setIp("2.2.2.2");

      when(serverRepository.findById(1L)).thenReturn(Optional.of(testServer));
      when(serverRepository.save(testServer)).thenReturn(testServer);
      when(serverMapper.toDto(testServer)).thenReturn(response);

      ServerResponseDto result = serverService.updateServerIp(1L, request);

      assertThat(result.getIp()).isEqualTo("2.2.2.2");
      assertThat(testServer.getIp()).isEqualTo("2.2.2.2");
      assertThat(testServer.getName()).isEqualTo("Moscow-1");
      assertThat(testServer.getLocation()).isEqualTo("RU-MOW");
      assertThat(testServer.getStatus()).isEqualTo(ServerStatus.ACTIVE);
      assertThat(testServer.getMaxUsers()).isEqualTo(200);
      assertThat(testServer.getMaxTraffic()).isEqualTo(1000);
      assertThat(testServer.getCountryEmoji()).isEqualTo("🇷🇺");
      assertThat(testServer.getLogin()).isEqualTo("test-ssh-login");
      assertThat(testServer.getPassword()).isEqualTo("test-ssh-password");
      assertThat(testServer.getSshPrivateKeyObjectKey()).isEqualTo("test-ssh-key");
      assertThat(testServer.getXuiLogin()).isEqualTo("test-xui-login");
      assertThat(testServer.getXuiPassword()).isEqualTo("test-xui-password");
      assertThat(testServer.getXuiAuthToken()).isEqualTo("test-xui-token");
      assertThat(testServer.getPort()).isEqualTo(2053);
      assertThat(testServer.getWebBasePath()).isEqualTo("test-panel-path");

      verify(serverRepository).findById(1L);
      verify(serverRepository).save(testServer);
      verify(serverMapper).toDto(testServer);
    }

    @Test
    @DisplayName("Должен выбросить NotFoundException для неизвестного сервера")
    void shouldThrowNotFoundWhenUpdatingIpForNonExistentServer() {
      UpdateServerIpRequestDto request = new UpdateServerIpRequestDto();
      request.setIp("2.2.2.2");
      when(serverRepository.findById(999L)).thenReturn(Optional.empty());

      assertThatThrownBy(() -> serverService.updateServerIp(999L, request))
          .isInstanceOf(NotFoundException.class)
          .satisfies(error -> {
            NotFoundException exception = (NotFoundException) error;
            assertThat(exception.getEntityName()).isEqualTo("Server");
            assertThat(exception.getIdentifier()).isEqualTo("999");
          });

      verify(serverRepository).findById(999L);
      verify(serverRepository, never()).save(any());
      verify(serverMapper, never()).toDto(any());
    }
  }

  @Nested
  @DisplayName("Обновление формата подписки сервера")
  class UpdateServerSubscriptionFormatTests {

    @Test
    void shouldUpdateLinkedServersAndEvictAffectedCaches() {
      testServer.setSubscriptionFormat(SubscriptionFormat.VLESS);
      Server secondServer = new Server();
      secondServer.setId(2L);
      secondServer.setSubscriptionFormat(SubscriptionFormat.VLESS);
      Server thirdServer = new Server();
      thirdServer.setId(3L);
      thirdServer.setSubscriptionFormat(SubscriptionFormat.VLESS);

      Tariff firstTariff = new Tariff();
      firstTariff.setId(10L);
      firstTariff.setServers(Set.of(testServer, secondServer));
      Tariff secondTariff = new Tariff();
      secondTariff.setId(11L);
      secondTariff.setServers(Set.of(secondServer, thirdServer));

      UpdateServerSubscriptionFormatRequestDto request =
          new UpdateServerSubscriptionFormatRequestDto();
      request.setSubscriptionFormat(
          ru.maxow.mvpn.model.SubscriptionFormat.JSON);
      Server updatedServer = new Server();
      updatedServer.setId(1L);
      updatedServer.setSubscriptionFormat(SubscriptionFormat.JSON);
      ServerResponseDto response = new ServerResponseDto();
      response.setSubscriptionFormat(
          ru.maxow.mvpn.model.SubscriptionFormat.JSON);

      when(serverMapper.toEntitySubscriptionFormat(
          ru.maxow.mvpn.model.SubscriptionFormat.JSON))
          .thenReturn(SubscriptionFormat.JSON);
      when(serverRepository.findById(1L))
          .thenReturn(Optional.of(testServer), Optional.of(updatedServer));
      when(serverRepository.findAllByIdIn(List.of(1L)))
          .thenReturn(Set.of(testServer));
      when(tariffRepository.findAllWithServersByServerIds(List.of(1L)))
          .thenReturn(List.of(firstTariff));
      when(serverRepository.findAllByIdIn(List.of(2L)))
          .thenReturn(Set.of(secondServer));
      when(tariffRepository.findAllWithServersByServerIds(List.of(2L)))
          .thenReturn(List.of(firstTariff, secondTariff));
      when(serverRepository.findAllByIdIn(List.of(3L)))
          .thenReturn(Set.of(thirdServer));
      when(tariffRepository.findAllWithServersByServerIds(List.of(3L)))
          .thenReturn(List.of(secondTariff));
      when(serverRepository.updateSubscriptionFormat(
          List.of(1L, 2L, 3L), SubscriptionFormat.JSON)).thenReturn(3);
      when(subscriptionRepository.findUserIdsByServerIds(List.of(1L, 2L, 3L)))
          .thenReturn(List.of(42L, 43L));
      when(serverMapper.toDto(updatedServer)).thenReturn(response);

      ServerResponseDto result =
          serverService.updateServerSubscriptionFormat(1L, request);

      assertThat(result.getSubscriptionFormat())
          .isEqualTo(ru.maxow.mvpn.model.SubscriptionFormat.JSON);
      assertThat(testServer.getIp()).isEqualTo("1.1.1.1");
      assertThat(testServer.getName()).isEqualTo("Moscow-1");
      verify(serverRepository).findAllForUpdate();
      verify(serverRepository).updateSubscriptionFormat(
          List.of(1L, 2L, 3L), SubscriptionFormat.JSON);
      verify(serverRepository, never()).save(any());
      verify(configCacheService).evictAfterCommit(List.of(42L, 43L));
      verify(serverMapper).toDto(updatedServer);
    }

    @Test
    void shouldThrowNotFoundWhenUpdatingFormatForMissingServer() {
      UpdateServerSubscriptionFormatRequestDto request =
          new UpdateServerSubscriptionFormatRequestDto();
      request.setSubscriptionFormat(
          ru.maxow.mvpn.model.SubscriptionFormat.JSON);
      when(serverRepository.findById(999L)).thenReturn(Optional.empty());

      assertThatThrownBy(
          () -> serverService.updateServerSubscriptionFormat(999L, request))
          .isInstanceOf(NotFoundException.class);

      verify(serverRepository).findById(999L);
      verify(serverRepository, never()).updateSubscriptionFormat(any(), any());
      verify(serverRepository, never()).save(any());
      verify(serverMapper, never()).toDto(any());
    }
  }

  @Nested
  @DisplayName("Обновление статуса сервера (PATCH /v1/servers/{id}/status)")
  class UpdateServerStatusTests {

    @Test
    @DisplayName("Должен успешно обновить статус сервера")
    void shouldUpdateServerStatusSuccessfully() {
      Server saved = new Server();
      saved.setId(1L);
      saved.setStatus(ServerStatus.INACTIVE);

      ServerResponseDto response = new ServerResponseDto();
      response.setId(1L);
      response.setStatus(ServerStatus.INACTIVE);

      when(serverRepository.findById(1L)).thenReturn(Optional.of(testServer));
      when(serverRepository.save(testServer)).thenReturn(saved);
      when(serverMapper.toDto(saved)).thenReturn(response);

      ServerResponseDto result = serverService.updateServerStatus(1L, ServerStatus.INACTIVE);

      assertThat(result).isNotNull();
      assertThat(result.getStatus()).isEqualTo(ServerStatus.INACTIVE);
      assertThat(testServer.getStatus()).isEqualTo(ServerStatus.INACTIVE);

      verify(serverRepository).findById(1L);
      verify(serverRepository).save(testServer);
      verify(serverMapper).toDto(saved);
    }

    @Test
    @DisplayName("Updating a missing server status throws NotFoundException")
    void shouldThrowNotFoundWhenUpdateStatusForNonExistentServer() {
      when(serverRepository.findById(999L)).thenReturn(Optional.empty());

      assertThatThrownBy(() -> serverService.updateServerStatus(999L, ServerStatus.ACTIVE))
          .isInstanceOf(NotFoundException.class)
          .satisfies(error -> {
            NotFoundException exception = (NotFoundException) error;
            assertThat(exception.getEntityName()).isEqualTo("Server");
            assertThat(exception.getIdentifier()).isEqualTo("999");
          });

      verify(serverRepository).findById(999L);
      verify(serverRepository, never()).save(any());
      verify(serverMapper, never()).toDto(any());
    }
  }

  @Nested
  @DisplayName("Обновление метрик (POST /v1/servers/refresh-metrics)")
  class RefreshServerMetricsTests {

    @Test
    void shouldStartMonitoringUpdate() {
      serverService.refreshServerMetrics();

      verify(serverMonitoringService).refreshServersMetrics();
    }

    @Test
    void shouldReturnMetricsStatus() {
      when(serverMonitoringService.isMetricsUpdateInProgress()).thenReturn(true);

      ServerMetricsStatusDto result = serverService.getServerMetricsStatus();

      assertThat(result.getInProgress()).isTrue();
    }
  }

  @Nested
  @DisplayName("Удаление сервера (DELETE /v1/servers/{id})")
  class DeleteServerTests {

    @Test
    @DisplayName("Должен успешно удалить сервер")
    void shouldDeleteServerSuccessfully() {
      doNothing().when(serverRepository).deleteById(1L);

      serverService.deleteServer(1L);

      verify(serverRepository).deleteById(1L);
    }

    @Test
    @DisplayName("Должен выбросить NotFoundException при удалении несуществующего сервера")
    void shouldThrowNotFoundOnDeleteForNonExistentServer() {
      doThrow(new EmptyResultDataAccessException(1)).when(serverRepository).deleteById(999L);

      assertThatThrownBy(() -> serverService.deleteServer(999L))
          .isInstanceOf(NotFoundException.class)
          .satisfies(error -> {
            NotFoundException exception = (NotFoundException) error;
            assertThat(exception.getEntityName()).isEqualTo("Server");
            assertThat(exception.getIdentifier()).isEqualTo("999");
          });

      verify(serverRepository).deleteById(999L);
    }
  }
}

