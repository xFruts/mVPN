package ru.maxow.mvpn.server;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.FieldDefaults;
import ru.maxow.mvpn.model.ServerStatus;
import ru.maxow.mvpn.util.converter.AttributeEncryptor;

@Entity
@Table(name = "servers")
@Getter
@Setter
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Server {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long id;

  // For admin panel
  String name;

  String location;

  String ip;

  ServerStatus status;

  Integer load;

  Integer usage;

  Integer maxUsers;

  Integer maxTraffic; // in GB

  String ping;

  Double uptime;

  String countryEmoji;

  //For connect to server and 3x-ui
  @Convert(converter = AttributeEncryptor.class)
  String login;

  @Convert(converter = AttributeEncryptor.class)
  String password;

  @Enumerated(EnumType.STRING)
  @Column(name = "ssh_auth_type")
  SshAuthType sshAuthType = SshAuthType.PASSWORD;

  @Column(name = "ssh_private_key_object_key")
  String sshPrivateKeyObjectKey;

  @Enumerated(EnumType.STRING)
  SubscriptionFormat subscriptionFormat = SubscriptionFormat.VLESS;

  @Convert(converter = AttributeEncryptor.class)
  String xuiLogin;

  @Convert(converter = AttributeEncryptor.class)
  String xuiPassword;

  @Convert(converter = AttributeEncryptor.class)
  String xuiAuthToken = null;

  Integer port;
  String webBasePath;

  //For uptime calculation
  Long successfulChecks = 0L;
  Long failedChecks = 0L;

  @Column(name = "host_key", columnDefinition = "TEXT")
  private String hostKey;

  @Column(name = "last_error_code", length = 64)
  String lastErrorCode;

  @Column(name = "last_error", length = 1000)
  String lastError;

  public SubscriptionFormat getSubscriptionFormat() {
    return subscriptionFormat == null ? SubscriptionFormat.VLESS : subscriptionFormat;
  }
}
