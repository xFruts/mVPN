package ru.maxow.mvpn.telegram.handlers;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.telegram.telegrambots.meta.api.methods.BotApiMethod;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Chat;
import org.telegram.telegrambots.meta.api.objects.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.User;
import ru.maxow.mvpn.payment.paymentoffer.PaymentOfferService;
import ru.maxow.mvpn.payment.paymentoffer.PaymentReportResult;
import ru.maxow.mvpn.telegram.service.TelegramKeyboardFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("PaymentOfferCallbackHandler - localization")
class PaymentOfferCallbackHandlerTest {

  @Mock
  private PaymentOfferService paymentOfferService;

  @Test
  @DisplayName("Returns an English expiration message for English Telegram users")
  void shouldLocalizeExpiredOfferResponse() {
    ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
    messageSource.setBasenames("messages");
    messageSource.setDefaultEncoding("UTF-8");
    messageSource.setFallbackToSystemLocale(false);
    PaymentOfferCallbackHandler handler = new PaymentOfferCallbackHandler(
        paymentOfferService,
        messageSource
    );
    Update update = englishPaymentReportUpdate();
    when(paymentOfferService.reportPayment(44L, 987654L))
        .thenReturn(PaymentReportResult.EXPIRED);

    List<BotApiMethod<?>> response = handler.handle(update);

    assertThat(((SendMessage) response.get(0)).getText())
        .contains("This payment offer has expired");
  }

  private Update englishPaymentReportUpdate() {
    User telegramUser = new User();
    telegramUser.setId(987654L);
    telegramUser.setLanguageCode("en");

    Chat chat = new Chat();
    chat.setId(987654L);
    Message message = new Message();
    message.setChat(chat);

    CallbackQuery callback = new CallbackQuery();
    callback.setData(TelegramKeyboardFactory.CB_PAYMENT_REPORT_PREFIX + "44");
    callback.setFrom(telegramUser);
    callback.setMessage(message);

    Update update = new Update();
    update.setCallbackQuery(callback);
    return update;
  }
}