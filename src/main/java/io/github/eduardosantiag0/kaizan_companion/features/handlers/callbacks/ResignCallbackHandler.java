package io.github.eduardosantiag0.kaizan_companion.features.handlers.callbacks;

import io.github.eduardosantiag0.kaizan_companion.domain.entities.AnalysisJobEntity;
import io.github.eduardosantiag0.kaizan_companion.domain.entities.JobStatus;
import io.github.eduardosantiag0.kaizan_companion.domain.entities.TelegramChatEntity;
import io.github.eduardosantiag0.kaizan_companion.domain.repositories.AnalysisJobRepository;
import io.github.eduardosantiag0.kaizan_companion.domain.repositories.TelegramChatRepository;
import io.github.eduardosantiag0.kaizan_companion.features.analysis.JobCancellationService;
import io.github.eduardosantiag0.kaizan_companion.features.handlers.ICallbackHandler;
import io.github.eduardosantiag0.kaizan_companion.features.handlers.commands.ResignCommandHandler;
import io.github.eduardosantiag0.kaizan_companion.features.notifications.NotificationService;
import io.github.eduardosantiag0.kaizan_companion.features.telegram.callbacks.PendingSelectionStore;
import io.github.eduardosantiag0.kaizan_companion.features.telegram.callbacks.SelectionKey;
import io.github.eduardosantiag0.kaizan_companion.features.telegram.callbacks.ToggleKeyboardFactory;
import io.github.eduardosantiag0.kaizan_companion.utils.MessageFormatter;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class ResignCallbackHandler implements ICallbackHandler {

    private static final String PREFIX = "resign";

    private final NotificationService notificationService;
    private final AnalysisJobRepository jobRepository;
    private final TelegramChatRepository telegramChatRepository;
    private final JobCancellationService jobCancellationService;
    private final PendingSelectionStore selectionStore;

    public ResignCallbackHandler(NotificationService notificationService, AnalysisJobRepository jobRepository,
                                  TelegramChatRepository telegramChatRepository, JobCancellationService jobCancellationService,
                                  PendingSelectionStore selectionStore) {
        this.notificationService = notificationService;
        this.jobRepository = jobRepository;
        this.telegramChatRepository = telegramChatRepository;
        this.jobCancellationService = jobCancellationService;
        this.selectionStore = selectionStore;
    }

    @Override
    public String getPrefix() {
        return PREFIX;
    }

    @Override
    public void handleCallback(CallbackQuery query) throws TelegramApiException {
        notificationService.answerCallback(query.getId());

        Long chatId = query.getMessage().getChatId();
        Integer messageId = query.getMessage().getMessageId();
        SelectionKey key = new SelectionKey(chatId, messageId);
        String action = query.getData().split(":", 2)[1];

        if ("submit".equals(action)) {
            submit(key, chatId, messageId);
            return;
        }

        List<ToggleKeyboardFactory.Option> options = selectionStore.optionsOrCompute(key, () -> loadOptions(chatId));
        Set<String> selected = selectionStore.toggle(key, action);
        notificationService.editKeyboard(chatId, messageId,
                ToggleKeyboardFactory.build(PREFIX, options, selected, ResignCommandHandler.CANCEL_SELECTED_LABEL));
    }

    private List<ToggleKeyboardFactory.Option> loadOptions(Long chatId) {
        TelegramChatEntity chatEntity = telegramChatRepository.findById(chatId).orElse(null);
        if (chatEntity == null) {
            return List.of();
        }

        List<AnalysisJobEntity> activeJobs = jobRepository.findByChatAndJobStatusIn(chatEntity, JobStatus.ACTIVE_STATUSES);
        return activeJobs.stream().map(ResignCommandHandler::toOption).toList();
    }

    private void submit(SelectionKey key, Long chatId, Integer messageId) {
        Set<String> selected = selectionStore.get(key);
        selectionStore.clear(key);

        TelegramChatEntity chatEntity = telegramChatRepository.findById(chatId).orElse(null);
        List<AnalysisJobEntity> activeJobs = chatEntity == null
                ? List.of()
                : jobRepository.findByChatAndJobStatusIn(chatEntity, JobStatus.ACTIVE_STATUSES);

        List<AnalysisJobEntity> cancelled = new ArrayList<>();
        List<AnalysisJobEntity> failed = new ArrayList<>();

        for (AnalysisJobEntity job : activeJobs) {
            if (!selected.contains(job.getCorrelationId().toString())) {
                continue;
            }

            if (jobCancellationService.cancel(job)) {
                cancelled.add(job);
            } else {
                failed.add(job);
            }
        }

        notificationService.editText(chatId, messageId, MessageFormatter.resignConfirmation(cancelled, failed));
    }
}
