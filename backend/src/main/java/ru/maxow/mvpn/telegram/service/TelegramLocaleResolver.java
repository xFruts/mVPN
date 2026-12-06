package ru.maxow.mvpn.telegram.service;

import java.util.Locale;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.User;

/**
 * Определяет языковую локаль пользователя на основе метаданных обновления.
 * По умолчанию используется русский язык (для СНГ и при отсутствии кода).
 */
public final class TelegramLocaleResolver {

  public static final Locale LOCALE_RU = Locale.forLanguageTag("ru");
  public static final Locale LOCALE_EN = Locale.ENGLISH;

  private TelegramLocaleResolver() {}

  /**
   * Определяет {@link Locale} из входящего обновления Telegram.
   *
   * @param update входящее обновление
   * @return определенная локаль
   */
  public static Locale resolveLocale(Update update) {
    User from = extractUser(update);
    return resolveLocaleForLanguageCode(from == null ? null : from.getLanguageCode());
  }

  public static Locale resolveLocaleForLanguageCode(String languageCode) {
    if (languageCode == null || languageCode.isBlank()) {
      return LOCALE_RU;
    }

    String code = languageCode.trim().toLowerCase(Locale.ROOT);
    if (code.startsWith("en")) {
      return LOCALE_EN;
    }
    return LOCALE_RU;
  }

  public static User extractUser(Update update) {
    if (update == null) {
      return null;
    }
    if (update.hasMessage() && update.getMessage().getFrom() != null) {
      return update.getMessage().getFrom();
    }
    if (update.hasCallbackQuery() && update.getCallbackQuery().getFrom() != null) {
      return update.getCallbackQuery().getFrom();
    }
    return null;
  }
}
