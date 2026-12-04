package ru.maxow.mvpn.telegram.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Locale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.ReplyKeyboard;
import ru.maxow.mvpn.device.UserDevice;
import ru.maxow.mvpn.payment.paymentoffer.PaymentOfferDelivery;
import ru.maxow.mvpn.telegram.adapter.TelegramSenderService;
import ru.maxow.mvpn.user.User;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
@DisplayName("TelegramNotificationService - модульные тесты")
class TelegramNotificationServiceTest {

  @Mock
  private TelegramSenderService senderService;

  private final TelegramKeyboardFactory keyboardFactory = new TelegramKeyboardFactory();
  private TelegramNotificationService notificationService;

  @BeforeEach
  void setUp() {
    ResourceBundleMessageSource bundleSource = new ResourceBundleMessageSource();
    bundleSource.setBasenames("messages");
    bundleSource.setDefaultEncoding("UTF-8");
    bundleSource.setUseCodeAsDefaultMessage(true);
    bundleSource.setFallbackToSystemLocale(false);
    bundleSource.setDefaultLocale(Locale.forLanguageTag("ru"));

    notificationService = new TelegramNotificationService(
        senderService,
        keyboardFactory,
        bundleSource
    );
  }

  @Test
  @DisplayName("Уведомление отправляется при наличии telegramId у пользователя")
  void givenUserWithTelegramIdWhenNotifyThenSendMessage() {
    User user = new User();
    user.setId(10L);
    user.setUserTelegramId(999888777L);

    UserDevice device = new UserDevice();
    device.setDeviceModel("MaxowPC_x86_64");
    device.setOsName("Windows 11");
    device.setClientApp("Happ 4.5.4");
    device.setLastIsp("Ростелеком");
    device.setLastCity("Москва");
    device.setFirstSeenAt(OffsetDateTime.now());

    notificationService.notifyNewDeviceConnected(user, device);

    verify(senderService).sendMessage(
        eq("999888777"),
        contains("Подключено новое устройство"),
        any()
    );
  }

  @Test
  @DisplayName("Уведомление не отправляется при отсутствии telegramId у пользователя")
  void givenUserWithoutTelegramIdWhenNotifyThenDoNothing() {
    User user = new User();
    user.setId(10L);
    user.setUserTelegramId(null);

    UserDevice device = new UserDevice();
    notificationService.notifyNewDeviceConnected(user, device);

    verifyNoInteractions(senderService);
  }

  @Test
  @DisplayName("Payment offer includes the payment details and report button")
  void shouldSendPaymentOfferWithCallbackButton() {
    PaymentOfferDelivery offer = new PaymentOfferDelivery(
        12L,
        22L,
        "999888777",
        new BigDecimal("499.50"),
        "Example Bank",
        "+79990000000",
        LocalDate.of(2027, 1, 15),
        Instant.parse("2027-01-03T12:00:00Z"),
        "en"
    );
    when(senderService.trySendMessage(
        eq("999888777"),
        contains("499.5"),
        any(ReplyKeyboard.class)
    )).thenReturn(true);

    boolean sent = notificationService.sendPaymentOffer(offer);

    assertThat(sent).isTrue();
    verify(senderService).trySendMessage(
        eq("999888777"),
        contains("Subscription payment"),
        any(ReplyKeyboard.class)
    );
    verify(senderService).trySendMessage(
        eq("999888777"),
        contains("Pay before: *03.01.2027 12:00 UTC*"),
        any(ReplyKeyboard.class)
    );
  }

  @Test
  @DisplayName("Payment decisions are sent to the linked Telegram chat")
  void shouldNotifyUserAfterPaymentDecision() {
    User user = new User();
    user.setUserTelegramId(999888777L);
    user.setTelegramLanguageCode("en");

    notificationService.notifyPaymentApproved(user, LocalDate.of(2027, 1, 15));
    notificationService.notifyPaymentRejected(user, "Receipt is unreadable");

    verify(senderService).sendMessage(
        eq("999888777"),
        contains("Payment approved. Your subscription is extended until 2027-01-15")
    );
    verify(senderService).sendMessage(
        eq("999888777"),
        contains("Payment was not approved")
    );
  }
}
