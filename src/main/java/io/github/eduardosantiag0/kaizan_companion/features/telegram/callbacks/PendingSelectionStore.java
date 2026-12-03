package io.github.eduardosantiag0.kaizan_companion.features.telegram.callbacks;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

@Service
public class PendingSelectionStore {

    private record Entry(List<ToggleKeyboardFactory.Option> options, Set<String> selected) {
    }

    private final Map<SelectionKey, Entry> entries = new ConcurrentHashMap<>();

    /**
     * Options are fetched once per message (on the first toggle) and cached here, so every
     * following tap just redraws the keyboard from memory instead of re-querying the database.
     */
    public List<ToggleKeyboardFactory.Option> optionsOrCompute(SelectionKey key, Supplier<List<ToggleKeyboardFactory.Option>> loader) {
        return entries.computeIfAbsent(key, ignored -> new Entry(loader.get(), ConcurrentHashMap.newKeySet())).options();
    }

    public Set<String> toggle(SelectionKey key, String optionId) {
        Entry entry = entries.get(key);
        if (entry == null) {
            return Set.of();
        }

        if (!entry.selected().add(optionId)) {
            entry.selected().remove(optionId);
        }

        return entry.selected();
    }

    public Set<String> get(SelectionKey key) {
        Entry entry = entries.get(key);
        return entry == null ? Set.of() : entry.selected();
    }

    public void clear(SelectionKey key) {
        entries.remove(key);
    }
}
