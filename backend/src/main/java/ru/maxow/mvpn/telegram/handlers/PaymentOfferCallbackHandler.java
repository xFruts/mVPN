package ru.maxow.mvpn.telegram.handlers;

import java.util.List;
import java.util.Locale;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.context.MessageSource;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.methods.BotApiMethod;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import ru.maxow.mvpn.payment.paymentoffer.PaymentOfferService;
import ru.maxow.mvpn.payment.paymentoffer.PaymentReportResult;
import ru.maxow.mvpn.telegram.service.TelegramKeyboardFactory;
import ru.maxow.mvpn.telegram.service.TelegramLocaleResolver;
import ru.maxow.mvpn.telegram.util.TelegramUpdateUtils;

/** Проверяет владельца Telegram callback до создания заявки на оплату. */
@Component
@Order(0)
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class PaymentOfferCallbackHandler implements CommandHandler {

  PaymentOfferService paymentOfferService;
  MessageSource messageSource;

  @Override
  public boolean supports(Update update) {
    return update != null
        && update.hasCallbackQuery()
        && update.getCallbackQuery().getData() != null
        && update.getCallbackQuery().getData()
            .startsWith(TelegramKeyboardFactory.CB_PAYMENT_REPORT_PREFIX);
  }

  @Override
  public List<BotApiMethod<?>> handle(Update update) {
    Long chatId = TelegramUpdateUtils.extractChatId(update);
    if (chatId == null) {
      return List.of();
    }

    String callbackData = update.getCallbackQuery().getData();
    String offerIdText = callbackData.substring(
        TelegramKeyboardFactory.CB_PAYMENT_REPORT_PREFIX.length());
    String responseKey;
    try {
      Long offerId = Long.parseLong(offerIdText);
      Long telegramUserId = update.getCallbackQuery().getFrom() == null
          ? null
          : update.getCallbackQuery().getFrom().getId();
      PaymentReportResult result = paymentOfferService.reportPayment(offerId, telegramUserId);
      responseKey = responseKey(result);
    } catch (NumberFormatException exception) {
      responseKey = "bot.payment.unavailable";
    }

    Locale locale = TelegramLocaleResolver.resolveLocale(update);
    String response = messageSource.getMessage(responseKey, null, locale);
    return List.of(SendMessage.builder()
        .chatId(chatId.toString())
        .text(response)
        .build());
  }

  private String responseKey(PaymentReportResult result) {
    return switch (result) {
      case CREATED -> "bot.payment.reported";
      case ALREADY_REPORTED -> "bot.payment.already-reported";
      case EXISTING_VERIFICATION -> "bot.payment.existing-verification";
      case EXPIRED -> "bot.payment.expired";
      case NOT_AVAILABLE -> "bot.payment.unavailable";
    };
  }
}