package io.github.eduardosantiag0.kaizan_companion.features.handlers;

import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

public interface ICallbackHandler {
    String getPrefix();
    void handleCallback(CallbackQuery query) throws TelegramApiException;
}
