package io.github.eduardosantiag0.kaizan_companion.features.handlers.commands;

import io.github.eduardosantiag0.kaizan_companion.domain.entities.TelegramChatEntity;
import io.github.eduardosantiag0.kaizan_companion.domain.entities.UserInfoEntity;
import io.github.eduardosantiag0.kaizan_companion.domain.models.ECommands;
import io.github.eduardosantiag0.kaizan_companion.domain.repositories.TelegramChatRepository;
import io.github.eduardosantiag0.kaizan_companion.domain.repositories.UserInfoRepository;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Service
public class UnlinkCommandHandler implements ICommandHandler {

    private final TelegramChatRepository telegramChatRepository;
    private final UserInfoRepository userInfoRepository;
    private final NotificationService notificationService;
    private final PendingSelectionStore selectionStore;

    public UnlinkCommandHandler(TelegramChatRepository telegramChatRepository, UserInfoRepository userInfoRepository,
                                 NotificationService notificationService, PendingSelectionStore selectionStore) {
        this.telegramChatRepository = telegramChatRepository;
        this.userInfoRepository = userInfoRepository;
        this.notificationService = notificationService;
        this.selectionStore = selectionStore;
    }

    @Override
    public ECommands getCommand() {
        return ECommands.UNLINK;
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

        UserInfoEntity userInfo = userInfoRepository.findByChat(chatEntity).orElse(null);

        List<String> linkedTargets = linkedTargets(chatEntity, userInfo);

        if (linkedTargets.isEmpty()) {
            notificationService.sendMessageToChat(new ReplyWithText(chatId, MessageFormatter.unlinkNoLinkedAccounts()));
            return;
        }

        Message sent = notificationService.sendMessageToChat(new ReplyWithKeyboard(
                chatId,
                MessageFormatter.unlinkPrompt(),
                buildKeyboard(linkedTargets, Set.of())
        ));

        if (sent != null) {
            selectionStore.seed(new SelectionKey(chatId, sent.getMessageId()), toOptions(linkedTargets));
        }
    }

    public static List<String> linkedTargets(TelegramChatEntity chat, UserInfoEntity userInfo) {
        List<String> targets = new ArrayList<>();

        if (userInfo != null && userInfo.getEmailAddress() != null) {
            targets.add("email");
        }
        if (userInfo != null && userInfo.getOgsAccountName() != null) {
            targets.add("ogs");
        }
        if (chat.isDriveLinked()) {
            targets.add("drive");
        }

        return targets;
    }

    public static List<ToggleKeyboardFactory.Option> toOptions(List<String> targets) {
        return targets.stream()
                .map(target -> new ToggleKeyboardFactory.Option(target, MessageFormatter.unlinkOptionLabel(target)))
                .toList();
    }

    public static InlineKeyboardMarkup buildKeyboard(List<String> targets, Set<String> selected) {
        return ToggleKeyboardFactory.build("unlink", toOptions(targets), selected, "✅ Unlink selected");
    }
}
