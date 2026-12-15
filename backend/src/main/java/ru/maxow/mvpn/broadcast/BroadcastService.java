package ru.maxow.mvpn.broadcast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.maxow.mvpn.model.BroadcastFailureDto;
import ru.maxow.mvpn.model.BroadcastRequestDto;
import ru.maxow.mvpn.model.BroadcastResponseDto;
import ru.maxow.mvpn.model.TargetAudience;
import ru.maxow.mvpn.model.UserRole;
import ru.maxow.mvpn.telegram.adapter.TelegramSenderService;
import ru.maxow.mvpn.user.User;
import ru.maxow.mvpn.user.UserService;

@Service
@Slf4j
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class BroadcastService {

  private static final long TELEGRAM_SEND_INTERVAL_MS = 100L;

  UserService userService;
  TelegramSenderService telegramSenderService;

  public BroadcastResponseDto sendBroadcast(BroadcastRequestDto request) {
    List<Recipient> recipients = resolveRecipients(request);
    List<BroadcastFailureDto> failures = new ArrayList<>();
    int messagesSent = deliverMessages(recipients, request.getMessage(), failures);

    log.info("Broadcast completed: recipients={}, sent={}, failed={}",
        recipients.size(), messagesSent, failures.size());

    return new BroadcastResponseDto()
        .recipientsCount(recipients.size())
        .messagesSent(messagesSent)
        .messagesFailed(failures.size())
        .failedRecipients(failures);
  }

  private List<Recipient> resolveRecipients(BroadcastRequestDto request) {
    TargetAudience audience = request.getTargetAudience();
    if (audience == TargetAudience.CUSTOM_LIST) {
      return resolveCustomRecipients(request.getCustomUserIds());
    }

    List<User> users = switch (audience) {
      case ALL -> userService.findAll();
      case REGULAR -> userService.getUsersByRole(UserRole.REGULAR);
      case VIP -> userService.getUsersByRole(UserRole.SPECIAL);
      case ADMIN -> userService.getUsersByRole(UserRole.ADMIN);
      case CUSTOM_LIST -> List.of();
    };
    return users.stream()
        .map(user -> new Recipient(user, user.getId()))
        .toList();
  }

  private List<Recipient> resolveCustomRecipients(Set<Long> requestedUserIds) {
    if (requestedUserIds == null || requestedUserIds.isEmpty()) {
      return List.of();
    }

    List<Long> userIds = List.copyOf(requestedUserIds);
    Map<Long, User> usersById = new HashMap<>();
    for (User user : userService.getUsersByIds(userIds)) {
      usersById.putIfAbsent(user.getId(), user);
    }

    return userIds.stream()
        .map(userId -> new Recipient(usersById.get(userId), userId))
        .toList();
  }

  private int deliverMessages(
      List<Recipient> recipients,
      String message,
      List<BroadcastFailureDto> failures
  ) {
    int messagesSent = 0;
    for (int index = 0; index < recipients.size(); index++) {
      Recipient recipient = recipients.get(index);
      User user = recipient.user();
      if (user == null) {
        failures.add(toFailure(recipient, BroadcastFailureDto.FailureReasonEnum.USER_NOT_FOUND));
        continue;
      }
      Long telegramId = user.getUserTelegramId();
      if (telegramId == null) {
        failures.add(toFailure(
            recipient,
            BroadcastFailureDto.FailureReasonEnum.TELEGRAM_ID_NOT_LINKED));
        continue;
      }
      if (Thread.currentThread().isInterrupted()) {
        failures.add(toFailure(
            recipient,
            BroadcastFailureDto.FailureReasonEnum.DELIVERY_INTERRUPTED));
        continue;
      }

      try {
        if (telegramSenderService.trySendMessage(
            telegramId.toString(), message, null)) {
          messagesSent++;
        } else {
          failures.add(toFailure(
              recipient,
              BroadcastFailureDto.FailureReasonEnum.TELEGRAM_DELIVERY_FAILED));
        }
      } catch (RuntimeException exception) {
        log.warn("Unexpected Telegram delivery error for user id={}", user.getId(), exception);
        failures.add(toFailure(
            recipient,
            BroadcastFailureDto.FailureReasonEnum.TELEGRAM_DELIVERY_FAILED));
      }

      if (index < recipients.size() - 1 && !Thread.currentThread().isInterrupted()) {
        pauseBetweenMessages();
      }
    }
    return messagesSent;
  }

  private void pauseBetweenMessages() {
    try {
      Thread.sleep(TELEGRAM_SEND_INTERVAL_MS);
    } catch (InterruptedException exception) {
      Thread.currentThread().interrupt();
    }
  }

  private BroadcastFailureDto toFailure(
      Recipient recipient,
      BroadcastFailureDto.FailureReasonEnum reason
  ) {
    User user = recipient.user();
    return new BroadcastFailureDto()
        .userId(recipient.userId())
        .fullName(user == null ? null : user.getFullName())
        .telegramUsername(user == null ? null : user.getTelegramUsername())
        .telegramId(user == null ? null : user.getUserTelegramId())
        .failureReason(reason);
  }

  private record Recipient(User user, Long userId) {
  }
}
