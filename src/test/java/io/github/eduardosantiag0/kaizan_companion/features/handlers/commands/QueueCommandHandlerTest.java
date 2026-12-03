package io.github.eduardosantiag0.kaizan_companion.features.handlers.commands;

import io.github.eduardosantiag0.kaizan_companion.domain.entities.AnalysisJobEntity;
import io.github.eduardosantiag0.kaizan_companion.domain.entities.JobStatus;
import io.github.eduardosantiag0.kaizan_companion.domain.entities.TelegramChatEntity;
import io.github.eduardosantiag0.kaizan_companion.domain.repositories.AnalysisJobRepository;
import io.github.eduardosantiag0.kaizan_companion.domain.repositories.TelegramChatRepository;
import io.github.eduardosantiag0.kaizan_companion.features.notifications.NotificationService;
import io.github.eduardosantiag0.kaizan_companion.features.notifications.replies.ReplyWithKeyboard;
import io.github.eduardosantiag0.kaizan_companion.features.notifications.replies.ReplyWithText;
import io.github.eduardosantiag0.kaizan_companion.support.TelegramFixtures;
import org.junit.jupiter.api.Test;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class QueueCommandHandlerTest {

    @Test
    void executeCommand_withNoActiveJobs_repliesWithPlainText_withoutAKeyboard() {
        AnalysisJobRepository jobRepository = mock(AnalysisJobRepository.class);
        TelegramChatRepository telegramChatRepository = mock(TelegramChatRepository.class);
        NotificationService notificationService = mock(NotificationService.class);
        QueueCommandHandler handler = new QueueCommandHandler(jobRepository, telegramChatRepository, notificationService);

        TelegramChatEntity chat = new TelegramChatEntity(1L, "Ana", "ana", "private", false);
        when(telegramChatRepository.findById(1L)).thenReturn(Optional.of(chat));
        when(jobRepository.findByChatAndJobStatusIn(chat, JobStatus.ACTIVE_STATUSES)).thenReturn(List.of());

        var update = TelegramFixtures.textUpdate(1L, "/queue");

        assertDoesNotThrow(() -> handler.executeCommand(update));

        verify(notificationService).sendMessageToChat(argThat((ReplyWithText reply) ->
                reply.text().contains("QUEUE IS EMPTY")));
    }

    @Test
    void executeCommand_withActiveJobs_attachesACancelKeyboardToTheListing() {
        AnalysisJobRepository jobRepository = mock(AnalysisJobRepository.class);
        TelegramChatRepository telegramChatRepository = mock(TelegramChatRepository.class);
        NotificationService notificationService = mock(NotificationService.class);
        QueueCommandHandler handler = new QueueCommandHandler(jobRepository, telegramChatRepository, notificationService);

        TelegramChatEntity chat = new TelegramChatEntity(1L, "Ana", "ana", "private", false);
        UUID correlationId = UUID.randomUUID();
        AnalysisJobEntity job = new AnalysisJobEntity(chat, Instant.now(), correlationId);
        job.setJobStatus(JobStatus.IN_QUEUE);

        when(telegramChatRepository.findById(1L)).thenReturn(Optional.of(chat));
        when(jobRepository.findByChatAndJobStatusIn(chat, JobStatus.ACTIVE_STATUSES)).thenReturn(List.of(job));

        var update = TelegramFixtures.textUpdate(1L, "/queue");

        assertDoesNotThrow(() -> handler.executeCommand(update));

        verify(notificationService).sendMessageToChat(argThat((ReplyWithKeyboard reply) -> {
            List<InlineKeyboardButton> buttons = reply.keyboard().getKeyboard().stream()
                    .flatMap(List::stream)
                    .toList();

            boolean hasOptionButton = buttons.stream()
                    .anyMatch(button -> button.getCallbackData().equals("resign:" + correlationId));
            boolean hasSubmitButton = buttons.stream()
                    .anyMatch(button -> button.getCallbackData().equals("resign:submit"));

            return hasOptionButton && hasSubmitButton && reply.text().contains("KAIZEN QUEUE");
        }));
    }
}
