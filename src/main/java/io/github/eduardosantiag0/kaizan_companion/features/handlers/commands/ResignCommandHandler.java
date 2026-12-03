package io.github.eduardosantiag0.kaizan_companion.features.handlers.commands;

import io.github.eduardosantiag0.kaizan_companion.domain.entities.AnalysisJobEntity;
import io.github.eduardosantiag0.kaizan_companion.domain.entities.JobStatus;
import io.github.eduardosantiag0.kaizan_companion.domain.entities.TelegramChatEntity;
import io.github.eduardosantiag0.kaizan_companion.domain.models.ECommands;
import io.github.eduardosantiag0.kaizan_companion.domain.repositories.AnalysisJobRepository;
import io.github.eduardosantiag0.kaizan_companion.domain.repositories.TelegramChatRepository;
import io.github.eduardosantiag0.kaizan_companion.features.handlers.ICommandHandler;
import io.github.eduardosantiag0.kaizan_companion.features.notifications.NotificationService;
import io.github.eduardosantiag0.kaizan_companion.features.notifications.replies.ReplyWithKeyboard;
import io.github.eduardosantiag0.kaizan_companion.features.notifications.replies.ReplyWithText;
import io.github.eduardosantiag0.kaizan_companion.features.telegram.callbacks.PendingSelectionStore;
import io.github.eduardosantiag0.kaizan_companion.features.telegram.callbacks.SelectionKey;
import io.github.eduardosantiag0.kaizan_companion.features.telegram.callbacks.ToggleKeyboardFactory;
import io.github.eduardosantiag0.kaizan_companion.utils.MessageFormatter;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Service
public class ResignCommandHandler implements ICommandHandler {

    public static final String CANCEL_SELECTED_LABEL = "🗑️ Cancel selected";

    private final NotificationService notificationService;
    private final AnalysisJobRepository jobRepository;
    private final TelegramChatRepository telegramChatRepository;
    private final PendingSelectionStore selectionStore;

    public ResignCommandHandler(NotificationService notificationService, AnalysisJobRepository jobRepository,
                                 TelegramChatRepository telegramChatRepository, PendingSelectionStore selectionStore) {
        this.notificationService = notificationService;
        this.jobRepository = jobRepository;
        this.telegramChatRepository = telegramChatRepository;
        this.selectionStore = selectionStore;
    }

    @Override
    public ECommands getCommand() {
        return ECommands.RESIGN;
    }

    @Override
    public void executeCommand(Update update) throws TelegramApiException, IOException {
        Long chatId = update.getMessage().getChatId();
        var chat = update.getMessage().getChat();

        TelegramChatEntity chatEntity = telegramChatRepository
                .findById(chatId)
                .orElseGet(() -> new TelegramChatEntity(
                        chatId,
                        chat.getFirstName(),
                        chat.getUserName(),
                        chat.getType(),
                        false
                ));

        List<AnalysisJobEntity> activeJobs = jobRepository.findByChatAndJobStatusIn(chatEntity, JobStatus.ACTIVE_STATUSES);

        if (activeJobs.isEmpty()) {
            notificationService.sendMessageToChat(new ReplyWithText(chatId, MessageFormatter.resignNoActiveJobs()));
            return;
        }

        List<ToggleKeyboardFactory.Option> options = activeJobs.stream().map(ResignCommandHandler::toOption).toList();

        Message sent = notificationService.sendMessageToChat(new ReplyWithKeyboard(
                chatId,
                MessageFormatter.resignPrompt(),
                buildKeyboard(activeJobs, Set.of())
        ));

        if (sent != null) {
            selectionStore.seed(new SelectionKey(chatId, sent.getMessageId()), options);
        }
    }

    public static ToggleKeyboardFactory.Option toOption(AnalysisJobEntity job) {
        return new ToggleKeyboardFactory.Option(job.getCorrelationId().toString(), MessageFormatter.jobOptionLabel(job));
    }

    public static InlineKeyboardMarkup buildKeyboard(
            List<AnalysisJobEntity> activeJobs, Set<String> selected) {
        List<ToggleKeyboardFactory.Option> options = activeJobs.stream().map(ResignCommandHandler::toOption).toList();
        return ToggleKeyboardFactory.build("resign", options, selected, CANCEL_SELECTED_LABEL);
    }
}
