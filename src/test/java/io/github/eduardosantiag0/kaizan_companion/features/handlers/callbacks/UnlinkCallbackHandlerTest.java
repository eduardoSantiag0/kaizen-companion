package io.github.eduardosantiag0.kaizan_companion.features.handlers.callbacks;

import io.github.eduardosantiag0.kaizan_companion.domain.entities.OAuthConnectionEntity;
import io.github.eduardosantiag0.kaizan_companion.domain.entities.TelegramChatEntity;
import io.github.eduardosantiag0.kaizan_companion.domain.entities.UserInfoEntity;
import io.github.eduardosantiag0.kaizan_companion.domain.repositories.OAuthConnectionRepository;
import io.github.eduardosantiag0.kaizan_companion.domain.repositories.TelegramChatRepository;
import io.github.eduardosantiag0.kaizan_companion.domain.repositories.UserInfoRepository;
import io.github.eduardosantiag0.kaizan_companion.features.notifications.NotificationService;
import io.github.eduardosantiag0.kaizan_companion.features.telegram.callbacks.PendingSelectionStore;
import io.github.eduardosantiag0.kaizan_companion.features.telegram.callbacks.SelectionKey;
import io.github.eduardosantiag0.kaizan_companion.support.TelegramFixtures;
import org.junit.jupiter.api.Test;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UnlinkCallbackHandlerTest {

    @Test
    void handleCallback_onSubmitWithDriveSelected_deletesStoredConnection_andClearsChatFlags() {
        TelegramChatRepository chatRepository = mock(TelegramChatRepository.class);
        UserInfoRepository userInfoRepository = mock(UserInfoRepository.class);
        OAuthConnectionRepository oAuthConnectionRepository = mock(OAuthConnectionRepository.class);
        NotificationService notificationService = mock(NotificationService.class);
        PendingSelectionStore selectionStore = new PendingSelectionStore();

        UnlinkCallbackHandler handler = new UnlinkCallbackHandler(
                chatRepository, userInfoRepository, oAuthConnectionRepository, notificationService, selectionStore);

        TelegramChatEntity chat = new TelegramChatEntity(1L, "Ana", "ana", "private", false);
        chat.setDriveLinked(true);
        chat.setDriveFolderId("some-folder-id");
        when(chatRepository.findById(1L)).thenReturn(Optional.of(chat));
        when(userInfoRepository.findByChat(chat)).thenReturn(Optional.of(new UserInfoEntity(chat)));

        OAuthConnectionEntity connection = mock(OAuthConnectionEntity.class);
        when(oAuthConnectionRepository.findByChat(chat)).thenReturn(Optional.of(connection));

        selectionStore.toggle(new SelectionKey(1L, 42), "drive");

        CallbackQuery query = TelegramFixtures.callbackQuery(1L, 42, "unlink:submit");

        assertDoesNotThrow(() -> handler.handleCallback(query));

        verify(oAuthConnectionRepository).delete(connection);
        assertFalse(chat.isDriveLinked());
        assertNull(chat.getDriveFolderId());
        verify(notificationService).editText(eq(1L), eq(42), argThat((String text) -> text.contains("UNLINKED")));
    }

    @Test
    void handleCallback_onSubmitWithNoSelection_unlinksNothing() {
        TelegramChatRepository chatRepository = mock(TelegramChatRepository.class);
        UserInfoRepository userInfoRepository = mock(UserInfoRepository.class);
        OAuthConnectionRepository oAuthConnectionRepository = mock(OAuthConnectionRepository.class);
        NotificationService notificationService = mock(NotificationService.class);
        PendingSelectionStore selectionStore = new PendingSelectionStore();

        UnlinkCallbackHandler handler = new UnlinkCallbackHandler(
                chatRepository, userInfoRepository, oAuthConnectionRepository, notificationService, selectionStore);

        TelegramChatEntity chat = new TelegramChatEntity(1L, "Ana", "ana", "private", false);
        when(chatRepository.findById(1L)).thenReturn(Optional.of(chat));
        when(userInfoRepository.findByChat(chat)).thenReturn(Optional.of(new UserInfoEntity(chat)));

        CallbackQuery query = TelegramFixtures.callbackQuery(1L, 42, "unlink:submit");

        assertDoesNotThrow(() -> handler.handleCallback(query));

        verify(oAuthConnectionRepository, never()).delete(org.mockito.ArgumentMatchers.any());
        verify(notificationService).editText(eq(1L), eq(42), argThat((String text) -> text.contains("NOTHING SELECTED")));
    }
}
