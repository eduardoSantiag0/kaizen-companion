package io.github.eduardosantiag0.kaizan_companion.domain.entities;

import java.util.EnumSet;
import java.util.Set;

public enum JobStatus {
    ANALYSIS_REQUESTED,
    SUBMITTING,
    CANCELLED,
    FAILED,
    IN_QUEUE,
    COMPLETED,
    TIMED_OUT;

    public static final Set<JobStatus> ACTIVE_STATUSES = EnumSet.of(ANALYSIS_REQUESTED, IN_QUEUE);

    public String getName() {
        return this.name();
    }
}

