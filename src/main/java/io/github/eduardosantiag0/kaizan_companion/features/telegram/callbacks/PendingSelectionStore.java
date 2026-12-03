package io.github.eduardosantiag0.kaizan_companion.features.telegram.callbacks;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

@Service
public class PendingSelectionStore {

    private record Entry(List<ToggleKeyboardFactory.Option> options, Set<String> selected, Instant lastActivity) {
    }

    private final Map<SelectionKey, Entry> entries = new ConcurrentHashMap<>();

    /**
     * Seeds the cache with the options shown on the keyboard as soon as it is sent, so even the
     * very first tap on a freshly sent keyboard redraws from memory instead of hitting the database.
     */
    public void seed(SelectionKey key, List<ToggleKeyboardFactory.Option> options) {
        entries.put(key, new Entry(options, ConcurrentHashMap.newKeySet(), Instant.now()));
    }

    /**
     * Fallback for keyboards that were not seeded (e.g. sent before this cache existed): options
     * are fetched once, on the first toggle, and cached here.
     */
    public List<ToggleKeyboardFactory.Option> optionsOrCompute(SelectionKey key, Supplier<List<ToggleKeyboardFactory.Option>> loader) {
        return entries.computeIfAbsent(key, ignored -> new Entry(loader.get(), ConcurrentHashMap.newKeySet(), Instant.now())).options();
    }

    public Set<String> toggle(SelectionKey key, String optionId) {
        Entry entry = entries.get(key);
        if (entry == null) {
            return Set.of();
        }

        if (!entry.selected().add(optionId)) {
            entry.selected().remove(optionId);
        }

        entries.put(key, new Entry(entry.options(), entry.selected(), Instant.now()));
        return entry.selected();
    }

    public Set<String> get(SelectionKey key) {
        Entry entry = entries.get(key);
        return entry == null ? Set.of() : entry.selected();
    }

    public void clear(SelectionKey key) {
        entries.remove(key);
    }

    /**
     * Removes and returns the keys of every session that has had no toggle/submit for longer
     * than maxIdle, so the caller can let the user know the keyboard is no longer active.
     */
    public List<SelectionKey> expireIdleSince(Duration maxIdle) {
        Instant threshold = Instant.now().minus(maxIdle);
        List<SelectionKey> expired = new ArrayList<>();

        entries.forEach((key, entry) -> {
            if (entry.lastActivity().isBefore(threshold)) {
                expired.add(key);
            }
        });

        expired.forEach(entries::remove);
        return expired;
    }
}
