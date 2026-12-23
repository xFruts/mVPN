package ru.maxow.mvpn.telegram.monitoring;

import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@FunctionalInterface
public interface TelegramApiProbe {

  void check() throws TelegramApiException;
}