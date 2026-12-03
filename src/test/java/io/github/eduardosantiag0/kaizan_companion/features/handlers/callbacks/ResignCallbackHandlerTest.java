package io.github.eduardosantiag0.kaizan_companion.features.handlers.callbacks;

import io.github.eduardosantiag0.kaizan_companion.domain.entities.AnalysisJobEntity;
import io.github.eduardosantiag0.kaizan_companion.domain.entities.JobStatus;
import io.github.eduardosantiag0.kaizan_companion.domain.entities.TelegramChatEntity;
import io.github.eduardosantiag0.kaizan_companion.domain.repositories.AnalysisJobRepository;
import io.github.eduardosantiag0.kaizan_companion.domain.repositories.TelegramChatRepository;
import io.github.eduardosantiag0.kaizan_companion.features.analysis.JobCancellationService;
import io.github.eduardosantiag0.kaizan_companion.features.notifications.NotificationService;
import io.github.eduardosantiag0.kaizan_companion.features.telegram.callbacks.PendingSelectionStore;
import io.github.eduardosantiag0.kaizan_companion.support.TelegramFixtures;
import org.junit.jupiter.api.Test;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ResignCallbackHandlerTest {

    @Test
    void handleCallback_onToggle_marksOptionSelected_andRedrawsKeyboard_withoutCancelling() {
        NotificationService notificationService = mock(NotificationService.class);
        AnalysisJobRepository jobRepository = mock(AnalysisJobRepository.class);
        TelegramChatRepository telegramChatRepository = mock(TelegramChatRepository.class);
        JobCancellationService jobCancellationService = mock(JobCancellationService.class);
        PendingSelectionStore selectionStore = new PendingSelectionStore();

        ResignCallbackHandler handler = new ResignCallbackHandler(
                notificationService, jobRepository, telegramChatRepository, jobCancellationService, selectionStore);

        TelegramChatEntity chat = new TelegramChatEntity(1L, "Ana", "ana", "private", false);
        UUID correlationId = UUID.randomUUID();
        AnalysisJobEntity job = new AnalysisJobEntity(chat, Instant.now(), correlationId);
        job.setJobStatus(JobStatus.IN_QUEUE);

        when(telegramChatRepository.findById(1L)).thenReturn(Optional.of(chat));
        when(jobRepository.findByChatAndJobStatusIn(chat, JobStatus.ACTIVE_STATUSES)).thenReturn(List.of(job));

        CallbackQuery query = TelegramFixtures.callbackQuery(1L, 42, "resign:" + correlationId);

        assertDoesNotThrow(() -> handler.handleCallback(query));

        verify(notificationService).answerCallback("callback-1");
        verify(notificationService).editKeyboard(eq(1L), eq(42), argThat((InlineKeyboardMarkup markup) -> {
            List<InlineKeyboardButton> buttons = markup.getKeyboard().stream().flatMap(List::stream).toList();
            return buttons.stream().anyMatch(button ->
                    button.getCallbackData().equals("resign:" + correlationId) && button.getText().startsWith("●"));
        }));
        verify(jobCancellationService, never()).cancel(any());
    }

    @Test
    void handleCallback_onSecondToggleOfTheSameMessage_doesNotHitTheDatabaseAgain() {
        NotificationService notificationService = mock(NotificationService.class);
        AnalysisJobRepository jobRepository = mock(AnalysisJobRepository.class);
        TelegramChatRepository telegramChatRepository = mock(TelegramChatRepository.class);
        JobCancellationService jobCancellationService = mock(JobCancellationService.class);
        PendingSelectionStore selectionStore = new PendingSelectionStore();

        ResignCallbackHandler handler = new ResignCallbackHandler(
                notificationService, jobRepository, telegramChatRepository, jobCancellationService, selectionStore);

        TelegramChatEntity chat = new TelegramChatEntity(1L, "Ana", "ana", "private", false);
        UUID firstJobId = UUID.randomUUID();
        UUID secondJobId = UUID.randomUUID();
        AnalysisJobEntity firstJob = new AnalysisJobEntity(chat, Instant.now(), firstJobId);
        firstJob.setJobStatus(JobStatus.IN_QUEUE);
        AnalysisJobEntity secondJob = new AnalysisJobEntity(chat, Instant.now(), secondJobId);
        secondJob.setJobStatus(JobStatus.IN_QUEUE);

        when(telegramChatRepository.findById(1L)).thenReturn(Optional.of(chat));
        when(jobRepository.findByChatAndJobStatusIn(chat, JobStatus.ACTIVE_STATUSES))
                .thenReturn(List.of(firstJob, secondJob));

        assertDoesNotThrow(() -> handler.handleCallback(TelegramFixtures.callbackQuery(1L, 42, "resign:" + firstJobId)));
        assertDoesNotThrow(() -> handler.handleCallback(TelegramFixtures.callbackQuery(1L, 42, "resign:" + secondJobId)));

        verify(jobRepository, org.mockito.Mockito.times(1)).findByChatAndJobStatusIn(chat, JobStatus.ACTIVE_STATUSES);
        verify(telegramChatRepository, org.mockito.Mockito.times(1)).findById(1L);
    }

    @Test
    void handleCallback_onSubmitWithSelection_cancelsOnlyTheSelectedJob() {
        NotificationService notificationService = mock(NotificationService.class);
        AnalysisJobRepository jobRepository = mock(AnalysisJobRepository.class);
        TelegramChatRepository telegramChatRepository = mock(TelegramChatRepository.class);
        JobCancellationService jobCancellationService = mock(JobCancellationService.class);
        PendingSelectionStore selectionStore = new PendingSelectionStore();

        ResignCallbackHandler handler = new ResignCallbackHandler(
                notificationService, jobRepository, telegramChatRepository, jobCancellationService, selectionStore);

        TelegramChatEntity chat = new TelegramChatEntity(1L, "Ana", "ana", "private", false);
        UUID selectedId = UUID.randomUUID();
        UUID otherId = UUID.randomUUID();
        AnalysisJobEntity selectedJob = new AnalysisJobEntity(chat, Instant.now(), selectedId);
        selectedJob.setJobStatus(JobStatus.IN_QUEUE);
        AnalysisJobEntity otherJob = new AnalysisJobEntity(chat, Instant.now(), otherId);
        otherJob.setJobStatus(JobStatus.IN_QUEUE);

        when(telegramChatRepository.findById(1L)).thenReturn(Optional.of(chat));
        when(jobRepository.findByChatAndJobStatusIn(chat, JobStatus.ACTIVE_STATUSES))
                .thenReturn(List.of(selectedJob, otherJob));
        when(jobCancellationService.cancel(selectedJob)).thenReturn(true);

        assertDoesNotThrow(() -> handler.handleCallback(TelegramFixtures.callbackQuery(1L, 42, "resign:" + selectedId)));

        CallbackQuery query = TelegramFixtures.callbackQuery(1L, 42, "resign:submit");

        assertDoesNotThrow(() -> handler.handleCallback(query));

        verify(jobCancellationService).cancel(selectedJob);
        verify(jobCancellationService, never()).cancel(otherJob);
        verify(notificationService).editText(eq(1L), eq(42), argThat((String text) -> text.contains("CANCELLATION COMPLETE")));
    }

    @Test
    void handleCallback_onSubmitWithNoSelection_cancelsNothing() {
        NotificationService notificationService = mock(NotificationService.class);
        AnalysisJobRepository jobRepository = mock(AnalysisJobRepository.class);
        TelegramChatRepository telegramChatRepository = mock(TelegramChatRepository.class);
        JobCancellationService jobCancellationService = mock(JobCancellationService.class);
        PendingSelectionStore selectionStore = new PendingSelectionStore();

        ResignCallbackHandler handler = new ResignCallbackHandler(
                notificationService, jobRepository, telegramChatRepository, jobCancellationService, selectionStore);

        TelegramChatEntity chat = new TelegramChatEntity(1L, "Ana", "ana", "private", false);
        when(telegramChatRepository.findById(1L)).thenReturn(Optional.of(chat));
        when(jobRepository.findByChatAndJobStatusIn(chat, JobStatus.ACTIVE_STATUSES)).thenReturn(List.of());

        CallbackQuery query = TelegramFixtures.callbackQuery(1L, 42, "resign:submit");

        assertDoesNotThrow(() -> handler.handleCallback(query));

        verify(jobCancellationService, never()).cancel(any());
        verify(notificationService).editText(eq(1L), eq(42), argThat((String text) -> text.contains("NOTHING SELECTED")));
    }
}
