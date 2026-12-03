package io.github.eduardosantiag0.kaizan_companion.infra.schedulers;

import io.github.eduardosantiag0.kaizan_companion.features.notifications.NotificationService;
import io.github.eduardosantiag0.kaizan_companion.features.telegram.callbacks.PendingSelectionStore;
import io.github.eduardosantiag0.kaizan_companion.features.telegram.callbacks.SelectionKey;
import io.github.eduardosantiag0.kaizan_companion.utils.MessageFormatter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

import java.time.Duration;
import java.util.List;

@Component
@Slf4j
public class PendingSelectionExpirerScheduler {

    private static final Duration MAX_IDLE = Duration.ofMinutes(5);
    private static final InlineKeyboardMarkup NO_KEYBOARD = InlineKeyboardMarkup.builder().keyboard(List.of()).build();

    private final PendingSelectionStore selectionStore;
    private final NotificationService notificationService;

    public PendingSelectionExpirerScheduler(PendingSelectionStore selectionStore, NotificationService notificationService) {
        this.selectionStore = selectionStore;
        this.notificationService = notificationService;
    }

    @Scheduled(fixedDelay = 60000)
    public void expireIdleSelections() {
        for (SelectionKey key : selectionStore.expireIdleSince(MAX_IDLE)) {
            try {
                notificationService.editText(key.chatId(), key.messageId(), MessageFormatter.selectionExpired(), NO_KEYBOARD);
            } catch (RuntimeException e) {
                log.warn("Failed to mark selection as expired for chat {} message {}", key.chatId(), key.messageId(), e);
            }
        }
    }
}
