package io.github.eduardosantiag0.kaizan_companion.features.handlers.commands;

import io.github.eduardosantiag0.kaizan_companion.domain.entities.TelegramChatEntity;
import io.github.eduardosantiag0.kaizan_companion.domain.entities.UserInfoEntity;
import io.github.eduardosantiag0.kaizan_companion.domain.repositories.TelegramChatRepository;
import io.github.eduardosantiag0.kaizan_companion.domain.repositories.UserInfoRepository;
import io.github.eduardosantiag0.kaizan_companion.features.notifications.NotificationService;
import io.github.eduardosantiag0.kaizan_companion.features.notifications.replies.ReplyWithKeyboard;
import io.github.eduardosantiag0.kaizan_companion.features.notifications.replies.ReplyWithText;
import io.github.eduardosantiag0.kaizan_companion.features.telegram.callbacks.PendingSelectionStore;
import io.github.eduardosantiag0.kaizan_companion.features.telegram.callbacks.SelectionKey;
import io.github.eduardosantiag0.kaizan_companion.support.TelegramFixtures;
import org.junit.jupiter.api.Test;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.argThat;

class UnlinkCommandHandlerTest {

    @Test
    void executeCommand_withNoLinkedAccounts_repliesWithNothingLinked() {
        TelegramChatRepository chatRepository = mock(TelegramChatRepository.class);
        UserInfoRepository userInfoRepository = mock(UserInfoRepository.class);
        NotificationService notificationService = mock(NotificationService.class);
        PendingSelectionStore selectionStore = new PendingSelectionStore();

        TelegramChatEntity chat = new TelegramChatEntity(1L, "Ana", "ana", "private", false);
        when(chatRepository.findById(1L)).thenReturn(Optional.of(chat));
        when(userInfoRepository.findByChat(chat)).thenReturn(Optional.of(new UserInfoEntity(chat)));

        UnlinkCommandHandler handler = new UnlinkCommandHandler(
                chatRepository, userInfoRepository, notificationService, selectionStore);

        var update = TelegramFixtures.textUpdate(1L, "/unlink");

        assertDoesNotThrow(() -> handler.executeCommand(update));

        verify(notificationService).sendMessageToChat(argThat((ReplyWithText reply) ->
                reply.text().contains("NOTHING LINKED")));
    }

    @Test
    void executeCommand_withLinkedDrive_sendsKeyboardOfferingToUnlinkIt() {
        TelegramChatRepository chatRepository = mock(TelegramChatRepository.class);
        UserInfoRepository userInfoRepository = mock(UserInfoRepository.class);
        NotificationService notificationService = mock(NotificationService.class);
        PendingSelectionStore selectionStore = new PendingSelectionStore();

        TelegramChatEntity chat = new TelegramChatEntity(1L, "Ana", "ana", "private", false);
        chat.setDriveLinked(true);
        when(chatRepository.findById(1L)).thenReturn(Optional.of(chat));
        when(userInfoRepository.findByChat(chat)).thenReturn(Optional.of(new UserInfoEntity(chat)));
        when(notificationService.sendMessageToChat(any(ReplyWithKeyboard.class)))
                .thenReturn(Message.builder().messageId(42).build());

        UnlinkCommandHandler handler = new UnlinkCommandHandler(
                chatRepository, userInfoRepository, notificationService, selectionStore);

        var update = TelegramFixtures.textUpdate(1L, "/unlink");

        assertDoesNotThrow(() -> handler.executeCommand(update));

        verify(notificationService).sendMessageToChat(argThat((ReplyWithKeyboard reply) -> {
            List<InlineKeyboardButton> buttons = reply.keyboard().getKeyboard().stream()
                    .flatMap(List::stream)
                    .toList();

            boolean hasDriveOption = buttons.stream()
                    .anyMatch(button -> button.getCallbackData().equals("unlink:drive"));
            boolean hasSubmitButton = buttons.stream()
                    .anyMatch(button -> button.getCallbackData().equals("unlink:submit"));

            return hasDriveOption && hasSubmitButton;
        }));
    }

    @Test
    void executeCommand_withLinkedDrive_seedsTheSelectionStore_soTheFirstToggleNeedsNoDatabaseLookup() {
        TelegramChatRepository chatRepository = mock(TelegramChatRepository.class);
        UserInfoRepository userInfoRepository = mock(UserInfoRepository.class);
        NotificationService notificationService = mock(NotificationService.class);
        PendingSelectionStore selectionStore = new PendingSelectionStore();

        TelegramChatEntity chat = new TelegramChatEntity(1L, "Ana", "ana", "private", false);
        chat.setDriveLinked(true);
        when(chatRepository.findById(1L)).thenReturn(Optional.of(chat));
        when(userInfoRepository.findByChat(chat)).thenReturn(Optional.of(new UserInfoEntity(chat)));
        when(notificationService.sendMessageToChat(any(ReplyWithKeyboard.class)))
                .thenReturn(Message.builder().messageId(42).build());

        UnlinkCommandHandler handler = new UnlinkCommandHandler(
                chatRepository, userInfoRepository, notificationService, selectionStore);

        assertDoesNotThrow(() -> handler.executeCommand(TelegramFixtures.textUpdate(1L, "/unlink")));

        List<?> cachedOptions = selectionStore.optionsOrCompute(new SelectionKey(1L, 42),
                () -> { throw new AssertionError("options should already be cached"); });

        org.junit.jupiter.api.Assertions.assertEquals(1, cachedOptions.size());
    }
}
