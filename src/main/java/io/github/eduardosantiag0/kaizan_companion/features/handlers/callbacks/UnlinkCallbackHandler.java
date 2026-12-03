package io.github.eduardosantiag0.kaizan_companion.features.handlers.callbacks;

import io.github.eduardosantiag0.kaizan_companion.domain.entities.TelegramChatEntity;
import io.github.eduardosantiag0.kaizan_companion.domain.entities.UserInfoEntity;
import io.github.eduardosantiag0.kaizan_companion.domain.repositories.OAuthConnectionRepository;
import io.github.eduardosantiag0.kaizan_companion.domain.repositories.TelegramChatRepository;
import io.github.eduardosantiag0.kaizan_companion.domain.repositories.UserInfoRepository;
import io.github.eduardosantiag0.kaizan_companion.features.handlers.ICallbackHandler;
import io.github.eduardosantiag0.kaizan_companion.features.handlers.commands.UnlinkCommandHandler;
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
public class UnlinkCallbackHandler implements ICallbackHandler {

    private static final String PREFIX = "unlink";

    private final TelegramChatRepository telegramChatRepository;
    private final UserInfoRepository userInfoRepository;
    private final OAuthConnectionRepository oAuthConnectionRepository;
    private final NotificationService notificationService;
    private final PendingSelectionStore selectionStore;

    public UnlinkCallbackHandler(TelegramChatRepository telegramChatRepository, UserInfoRepository userInfoRepository,
                                  OAuthConnectionRepository oAuthConnectionRepository, NotificationService notificationService,
                                  PendingSelectionStore selectionStore) {
        this.telegramChatRepository = telegramChatRepository;
        this.userInfoRepository = userInfoRepository;
        this.oAuthConnectionRepository = oAuthConnectionRepository;
        this.notificationService = notificationService;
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
                ToggleKeyboardFactory.build(PREFIX, options, selected, "✅ Unlink selected"));
    }

    private List<ToggleKeyboardFactory.Option> loadOptions(Long chatId) {
        TelegramChatEntity chatEntity = telegramChatRepository.findById(chatId).orElse(null);
        if (chatEntity == null) {
            return List.of();
        }

        UserInfoEntity userInfo = userInfoRepository.findByChat(chatEntity).orElse(null);
        return UnlinkCommandHandler.toOptions(UnlinkCommandHandler.linkedTargets(chatEntity, userInfo));
    }

    private void submit(SelectionKey key, Long chatId, Integer messageId) {
        Set<String> selected = selectionStore.get(key);
        selectionStore.clear(key);

        TelegramChatEntity chatEntity = telegramChatRepository.findById(chatId).orElse(null);
        UserInfoEntity userInfo = chatEntity == null ? null : userInfoRepository.findByChat(chatEntity).orElse(null);

        List<String> unlinked = new ArrayList<>();

        if (selected.contains("email") && userInfo != null) {
            userInfo.setEmailAddress(null);
            unlinked.add("email");
        }

        if (selected.contains("ogs") && userInfo != null) {
            userInfo.setOgsAccountName(null);
            userInfo.setOgsAccountId(null);
            unlinked.add("ogs");
        }

        if (userInfo != null && (unlinked.contains("email") || unlinked.contains("ogs"))) {
            userInfoRepository.save(userInfo);
        }

        if (selected.contains("drive") && chatEntity != null) {
            oAuthConnectionRepository.findByChat(chatEntity).ifPresent(oAuthConnectionRepository::delete);
            chatEntity.setDriveFolderId(null);
            chatEntity.setDriveLinked(false);
            telegramChatRepository.save(chatEntity);
            unlinked.add("drive");
        }

        notificationService.editText(chatId, messageId, MessageFormatter.unlinkConfirmation(unlinked));
    }
}
