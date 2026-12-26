package com.smh.jobmatching.enums;

import java.util.Locale;
import java.util.Set;

/**
 * 岗位投递状态及其流转规则。
 */
public enum JobApplicationStatus {

    SUBMITTED,
    VIEWED,
    SCREENING,
    INTERVIEW,
    OFFER,
    REJECTED,
    WITHDRAWN;

    public boolean canTransitionTo(JobApplicationStatus target) {
        if (this == target) {
            return true;
        }
        return switch (this) {
            case SUBMITTED -> Set.of(VIEWED, SCREENING, REJECTED).contains(target);
            case VIEWED -> Set.of(SCREENING, INTERVIEW, REJECTED).contains(target);
            case SCREENING -> Set.of(INTERVIEW, REJECTED).contains(target);
            case INTERVIEW -> Set.of(OFFER, REJECTED).contains(target);
            case OFFER, REJECTED, WITHDRAWN -> false;
        };
    }

    public boolean isTerminal() {
        return this == OFFER || this == REJECTED || this == WITHDRAWN;
    }

    public static JobApplicationStatus from(String value) {
        return JobApplicationStatus.valueOf(value.trim().toUpperCase(Locale.ROOT));
    }
}
