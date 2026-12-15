package ru.maxow.mvpn;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ru.maxow.mvpn.minio.MinioService;

@SpringBootTest
@ActiveProfiles("test")
class MVpnApplicationTests {

  @MockitoBean
  private MinioService minioService;

  @MockitoBean
  private ClientRegistrationRepository clientRegistrationRepository;

  @MockitoBean
  private JwtDecoder jwtDecoder;

  @Test
  void contextLoads() {
  }
}
