package ru.maxow.mvpn.user;

import java.util.UUID;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.maxow.mvpn.subscription.SubscriptionRepository;
import ru.maxow.mvpn.util.exception.NotFoundException;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
class ConfigCredentialRotationStore {

  UserRepository userRepository;
  SubscriptionRepository subscriptionRepository;

  @Transactional
  ConfigRotationSnapshot rotate(Long userId) {
    User user = userRepository.findByIdForUpdate(userId)
        .orElseThrow(() -> new NotFoundException("User", userId));
    ConfigRotationSnapshot snapshot = new ConfigRotationSnapshot(
        user.getId(),
        user.getFullName(),
        user.getUserTelegramId(),
        user.getTelegramLanguageCode(),
        subscriptionRepository.findAllServersByUserId(userId)
    );

    user.setXuiId(UUID.randomUUID());
    user.setXuiSubscription(UUID.randomUUID());
    user.setVerificationCode(generateUniqueVerificationCode());
    userRepository.saveAndFlush(user);
    return snapshot;
  }

  private UUID generateUniqueVerificationCode() {
    UUID verificationCode;
    do {
      verificationCode = UUID.randomUUID();
    } while (userRepository.existsByVerificationCode(verificationCode));
    return verificationCode;
  }
}