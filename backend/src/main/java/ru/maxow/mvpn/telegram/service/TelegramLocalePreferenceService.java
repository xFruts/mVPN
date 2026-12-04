package ru.maxow.mvpn.telegram.service;

import java.util.Locale;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.telegram.telegrambots.meta.api.objects.User;
import org.telegram.telegrambots.meta.api.objects.Update;
import ru.maxow.mvpn.user.UserRepository;

/** Сохраняет язык Telegram для последующих исходящих уведомлений. */
@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class TelegramLocalePreferenceService {

  UserRepository userRepository;

  @Transactional
  public void rememberLocale(Update update) {
    User telegramUser = TelegramLocaleResolver.extractUser(update);
    if (telegramUser == null || telegramUser.getId() == null
        || telegramUser.getLanguageCode() == null
        || telegramUser.getLanguageCode().isBlank()) {
      return;
    }

    Locale locale = TelegramLocaleResolver.resolveLocaleForLanguageCode(
        telegramUser.getLanguageCode());
    String languageCode = locale.toLanguageTag();
    userRepository.findByUserTelegramId(telegramUser.getId())
        .filter(user -> !languageCode.equals(user.getTelegramLanguageCode()))
        .ifPresent(user -> user.setTelegramLanguageCode(languageCode));
  }
}