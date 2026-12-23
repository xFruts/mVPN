package ru.maxow.mvpn.configuration;

import jakarta.servlet.http.HttpServletRequest;
import lombok.AccessLevel;
import lombok.experimental.FieldDefaults;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityCustomizer;
import org.springframework.security.oauth2.client.oidc.web.logout.OidcClientInitiatedLogoutSuccessHandler;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.MediaTypeRequestMatcher;
import org.springframework.security.web.util.matcher.NegatedRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestHeaderRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.accept.HeaderContentNegotiationStrategy;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import ru.maxow.mvpn.util.converter.KeycloakOAuth2UserService;
import ru.maxow.mvpn.util.converter.KeycloakRoleConverter;

/** Настраивает OIDC, JWT и RBAC для административных REST-маршрутов. */
@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(CorsProperties.class)
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SecurityConfig {

  private static final DefaultBearerTokenResolver BEARER_TOKEN_RESOLVER =
      new DefaultBearerTokenResolver();
  private static final RequestMatcher API_V1_REQUEST_MATCHER =
      PathPatternRequestMatcher.pathPattern("/v1/**");

  String issuerUri;
  String clientId;
  ClientRegistrationRepository clientRegistrationRepository;
  CorsProperties corsProperties;

  /** Создаёт конфигурацию с параметрами Keycloak и разрешёнными CORS-настройками. */
  public SecurityConfig(
      @Value("${spring.security.oauth2.client.provider.keycloak.issuer-uri}") String issuerUri,
      ClientRegistrationRepository clientRegistrationRepository,
      @Value("${app.keycloak.client-id}") String keycloakClientId,
      CorsProperties corsProperties
  ) {
    this.issuerUri = issuerUri;
    this.clientRegistrationRepository = clientRegistrationRepository;
    this.clientId = keycloakClientId;
    this.corsProperties = corsProperties;
  }

  @Bean
  public SecurityFilterChain securityFilterChain(HttpSecurity http) {
    http.cors(Customizer.withDefaults())
        .csrf(csrf -> csrf.requireCsrfProtectionMatcher(SecurityConfig::requiresCsrf));
    configureAuthorization(http);
    configureExceptionHandling(http);
    http.oauth2Login(oauth2 -> oauth2
            .userInfoEndpoint(userInfo -> userInfo
                .oidcUserService(keycloakOauth2UserService())))
        .logout(logout -> logout
            .logoutSuccessHandler(oidcLogoutSuccessHandler()));
    http.addFilter(bearerTokenAuthenticationFilter());
    return http.build();
  }

  private void configureAuthorization(HttpSecurity http) {
    http.authorizeHttpRequests(auth -> auth
        // Swagger UI и API документация
        .requestMatchers(
            "/v3/api-docs",
            "/v3/api-docs/**",
            "/swagger-ui/**",
            "/swagger-ui.html",
            "/swagger-resources/**",
            "/webjars/**"
        ).permitAll()
        .requestMatchers(
            "/api/openapi.yaml", "/api/components/**", "/api/paths/**"
        ).permitAll()
        .requestMatchers(
            "/actuator/health",
            "/actuator/info",
            "/actuator/prometheus"
        ).permitAll()
        .requestMatchers("/v1/config/**").permitAll()

        // API endpoints требующие роль VPN_ADMIN
        .requestMatchers(
            "/v1/users/**",
            "/v1/servers/**",
            "/v1/tariffs/**"
        ).hasRole("VPN_ADMIN")
        .requestMatchers("/v1/subscriptions/**", "/v1/promocodes/**").hasRole("VPN_ADMIN")
        .requestMatchers(
            "/v1/broadcasts/**",
            "/v1/payment-offers/**"
        ).hasRole("VPN_ADMIN")
        .requestMatchers("/v1/payment-verifications/**").hasRole("VPN_ADMIN")
        .anyRequest().authenticated());
  }

  private void configureExceptionHandling(HttpSecurity http) {
    RequestMatcher nonHtmlRequest = new NegatedRequestMatcher(
        new MediaTypeRequestMatcher(
            new HeaderContentNegotiationStrategy(), MediaType.TEXT_HTML));
    RequestMatcher xhrRequest = new RequestHeaderRequestMatcher(
        "X-Requested-With", "XMLHttpRequest");
    http.exceptionHandling(exceptions -> exceptions.defaultAuthenticationEntryPointFor(
        new BearerTokenAuthenticationEntryPoint(),
        new OrRequestMatcher(API_V1_REQUEST_MATCHER, nonHtmlRequest, xhrRequest)));
  }

  private static boolean isBearerApiRequest(HttpServletRequest request) {
    return API_V1_REQUEST_MATCHER.matches(request) && hasBearerToken(request);
  }

  private static boolean hasBearerToken(HttpServletRequest request) {
    return resolveBearerToken(request) != null;
  }

  private static boolean requiresCsrf(HttpServletRequest request) {
    return CsrfFilter.DEFAULT_CSRF_MATCHER.matches(request)
        && !isBearerApiRequest(request);
  }

  private BearerTokenAuthenticationFilter bearerTokenAuthenticationFilter() {
    JwtAuthenticationProvider provider = new JwtAuthenticationProvider(jwtDecoder());
    provider.setJwtAuthenticationConverter(jwtAuthenticationConverter());
    return new BearerTokenAuthenticationFilter(new ProviderManager(provider));
  }

  private static String resolveBearerToken(HttpServletRequest request) {
    try {
      return BEARER_TOKEN_RESOLVER.resolve(request);
    } catch (OAuth2AuthenticationException e) {
      return null;
    }
  }

  @Bean
  public WebSecurityCustomizer webSecurityCustomizer() {
    return web -> web.ignoring().requestMatchers("/favicon.ico", "/**/favicon.ico");
  }

  /** Создаёт CORS-конфигурацию из свойств приложения. */
  @Bean
  public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration configuration = new CorsConfiguration();
    configuration.setAllowedOrigins(corsProperties.getAllowedOrigins());
    configuration.setAllowedMethods(corsProperties.getAllowedMethods());
    configuration.setAllowedHeaders(corsProperties.getAllowedHeaders());
    configuration.setAllowCredentials(corsProperties.isAllowCredentials());

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", configuration);
    return source;
  }

  /** Преобразует роли Keycloak в authorities Spring Security. */
  @Bean
  public JwtAuthenticationConverter jwtAuthenticationConverter() {
    JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
    converter.setPrincipalClaimName("preferred_username");
    converter.setJwtGrantedAuthoritiesConverter(new KeycloakRoleConverter(clientId));
    return converter;
  }

  @Bean
  public JwtDecoder jwtDecoder() {
    return NimbusJwtDecoder.withIssuerLocation(issuerUri).build();
  }

  @Bean(name = "keycloakOAuth2UserService")
  public KeycloakOAuth2UserService keycloakOauth2UserService() {
    return new KeycloakOAuth2UserService(this.clientId);
  }

  private OidcClientInitiatedLogoutSuccessHandler oidcLogoutSuccessHandler() {
    OidcClientInitiatedLogoutSuccessHandler successHandler =
        new OidcClientInitiatedLogoutSuccessHandler(this.clientRegistrationRepository);
    successHandler.setPostLogoutRedirectUri("{baseUrl}/");
    return successHandler;
  }
}
