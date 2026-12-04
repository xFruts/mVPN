package ru.maxow.mvpn.telegram.service;

import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.User;
import ru.maxow.mvpn.user.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("TelegramLocalePreferenceService - unit tests")
class TelegramLocalePreferenceServiceTest {

  @Mock
  private UserRepository userRepository;

  @Test
  @DisplayName("Stores English preference for a linked Telegram account")
  void shouldRememberEnglishPreference() {
    Long telegramId = 987654L;
    ru.maxow.mvpn.user.User appUser = new ru.maxow.mvpn.user.User();
    User telegramUser = new User();
    telegramUser.setId(telegramId);
    telegramUser.setLanguageCode("en-US");
    Message message = new Message();
    message.setFrom(telegramUser);
    Update update = new Update();
    update.setMessage(message);
    when(userRepository.findByUserTelegramId(telegramId)).thenReturn(Optional.of(appUser));

    new TelegramLocalePreferenceService(userRepository).rememberLocale(update);

    assertThat(appUser.getTelegramLanguageCode()).isEqualTo("en");
  }
}