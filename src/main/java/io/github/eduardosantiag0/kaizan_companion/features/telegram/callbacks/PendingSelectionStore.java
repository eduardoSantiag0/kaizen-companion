package io.github.eduardosantiag0.kaizan_companion.features.telegram.callbacks;

import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PendingSelectionStore {

    private final Map<SelectionKey, Set<String>> selections = new ConcurrentHashMap<>();

    public Set<String> toggle(SelectionKey key, String optionId) {
        Set<String> current = selections.computeIfAbsent(key, ignored -> ConcurrentHashMap.newKeySet());

        if (!current.add(optionId)) {
            current.remove(optionId);
        }

        return current;
    }

    public Set<String> get(SelectionKey key) {
        return selections.getOrDefault(key, Set.of());
    }

    public void clear(SelectionKey key) {
        selections.remove(key);
    }
}
