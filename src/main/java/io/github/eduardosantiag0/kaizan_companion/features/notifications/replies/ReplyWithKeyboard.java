package io.github.eduardosantiag0.kaizan_companion.features.notifications.replies;

import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;

public record ReplyWithKeyboard(
        Long chatId,
        String text,
        InlineKeyboardMarkup keyboard
) {
}
