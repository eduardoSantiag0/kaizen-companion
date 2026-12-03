package io.github.eduardosantiag0.kaizan_companion.features.notifications;

import io.github.eduardosantiag0.kaizan_companion.exceptions.telegram.ChatNotificationException;
import io.github.eduardosantiag0.kaizan_companion.features.notifications.replies.ReplyWithFile;
import io.github.eduardosantiag0.kaizan_companion.features.notifications.replies.ReplyWithKeyboard;
import io.github.eduardosantiag0.kaizan_companion.features.notifications.replies.ReplyWithText;
import io.github.eduardosantiag0.kaizan_companion.utils.FilenamePattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import org.telegram.telegrambots.meta.api.methods.send.SendDocument;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageReplyMarkup;
import org.telegram.telegrambots.meta.api.methods.updatingmessages.EditMessageText;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.io.ByteArrayInputStream;

@Service
@Slf4j
public class NotificationService {

    private final TelegramClient telegramClient;

    private final PopUpService popUpService;

    public NotificationService(TelegramClient telegramClient, PopUpService popUpService) {
        this.telegramClient = telegramClient;
        this.popUpService = popUpService;
    }


    @Retryable(
            retryFor = TelegramApiException.class,
            maxAttempts = 3,
            backoff = @Backoff(
                    delay = 1000,
                    multiplier = 2.0,
                    maxDelay = 10000
            )
    )
    public void sendMessageToChat(ReplyWithFile message) {

        String fileName = FilenamePattern.resolveFileName(message.gameBytes(), message.phase(), message.id());

        SendDocument request = SendDocument.builder()
                .chatId(message.chatId())
                .document(new InputFile(new ByteArrayInputStream(message.gameBytes()), fileName))
                .caption(message.text())
                .build();
        try {
            telegramClient.execute(request);
            log.info("Arquivo enviado com sucesso para o chat {}", message.chatId());

        } catch (TelegramApiException e) {
            log.error("Failed to send file to chat {}", message.chatId(), e);
            throw new ChatNotificationException(
                    "Could not deliver analysis file to chat " + message.chatId(), e
            );
        }
    }

    public void notifyAnalysisReady(Long chatId) {
        popUpService.execute(chatId);
    }

    @Retryable(
            retryFor = TelegramApiException.class,
            maxAttempts = 3,
            backoff = @Backoff(
                    delay = 1000,
                    multiplier = 2.0,
                    maxDelay = 10000
            )
    )
    public void sendMessageToChat(ReplyWithText message) {
        dispatch(message.chatId(), message.text());
    }

    public void sendErrorMessage(ReplyWithText message) {
        dispatch(message.chatId(), message.text());
    }

    public Message sendMessageToChat(ReplyWithKeyboard message) {
        SendMessage request = SendMessage.builder()
                .chatId(message.chatId())
                .text(message.text())
                .replyMarkup(message.keyboard())
                .build();

        try {
            Message sent = telegramClient.execute(request);
            log.info("Mensagem com teclado enviada com sucesso para o chat {}", message.chatId());
            return sent;
        } catch (TelegramApiException e) {
            log.error("Failed to send keyboard message to chat {}", message.chatId(), e);
            throw new ChatNotificationException(
                    "Could not deliver keyboard message to chat " + message.chatId(), e
            );
        }
    }

    public void answerCallback(String callbackQueryId) {
        AnswerCallbackQuery request = AnswerCallbackQuery.builder()
                .callbackQueryId(callbackQueryId)
                .build();

        try {
            telegramClient.execute(request);
        } catch (TelegramApiException e) {
            log.error("Failed to answer callback query {}", callbackQueryId, e);
        }
    }

    public void editKeyboard(Long chatId, Integer messageId, InlineKeyboardMarkup keyboard) {
        EditMessageReplyMarkup request = EditMessageReplyMarkup.builder()
                .chatId(chatId)
                .messageId(messageId)
                .replyMarkup(keyboard)
                .build();

        try {
            telegramClient.execute(request);
        } catch (TelegramApiException e) {
            log.error("Failed to update keyboard for chat {} message {}", chatId, messageId, e);
            throw new ChatNotificationException(
                    "Could not update keyboard for chat " + chatId, e
            );
        }
    }

    public void editText(Long chatId, Integer messageId, String text) {
        editText(chatId, messageId, text, null);
    }

    public void editText(Long chatId, Integer messageId, String text, InlineKeyboardMarkup keyboard) {
        EditMessageText request = EditMessageText.builder()
                .chatId(chatId)
                .messageId(messageId)
                .text(text)
                .replyMarkup(keyboard)
                .build();

        try {
            telegramClient.execute(request);
        } catch (TelegramApiException e) {
            log.error("Failed to update message text for chat {} message {}", chatId, messageId, e);
            throw new ChatNotificationException(
                    "Could not update message for chat " + chatId, e
            );
        }
    }

    private void dispatch(Long chatId, String text) {
        SendMessage request = SendMessage.builder()
                .chatId(chatId)
                .text(text)
                .disableWebPagePreview(true)
                .build();

        try {
            telegramClient.execute(request);
            log.info("Mensagem enviada com sucesso para o chat {}", chatId);
        } catch (TelegramApiException e) {
            log.error("Failed to send message to chat {}", chatId, e);
            throw new ChatNotificationException(
                    "Could not deliver message to chat " + chatId, e
            );
        }
    }
}
