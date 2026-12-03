package io.github.eduardosantiag0.kaizan_companion.features.telegram.callbacks;

import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class ToggleKeyboardFactory {

    public record Option(String id, String label) {
    }

    private ToggleKeyboardFactory() {
    }

    public static InlineKeyboardMarkup build(String prefix, List<Option> options, Set<String> selected, String submitLabel) {
        List<InlineKeyboardRow> rows = new ArrayList<>();

        for (Option option : options) {
            rows.add(new InlineKeyboardRow(toggleButton(prefix, option, selected.contains(option.id()))));
        }

        rows.add(new InlineKeyboardRow(InlineKeyboardButton.builder()
                .text(submitLabel)
                .callbackData(prefix + ":submit")
                .build()));

        return InlineKeyboardMarkup.builder().keyboard(rows).build();
    }

    private static InlineKeyboardButton toggleButton(String prefix, Option option, boolean selected) {
        String checkbox = selected ? "☑ " : "☐ ";

        return InlineKeyboardButton.builder()
                .text(checkbox + option.label())
                .callbackData(prefix + ":" + option.id())
                .build();
    }
}
