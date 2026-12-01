package com.carrental.fleet.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.carrental.platform.RuleViolation;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class RentalRulesTest {

    private static final ZoneId WARSAW = ZoneId.of("Europe/Warsaw");
    private static final RentalRules RULES = new RentalRules(Duration.ofHours(2), Duration.ofHours(24), 30, 365);
    private static final Instant NOW = LocalDateTime.of(2026, 3, 1, 9, 0).atZone(WARSAW).toInstant();

    @Test
    void aDayAcrossTheSwitchToSummerTimeEndsAtTheSameLocalTime() {
        Period period = RULES.periodFor(LocalDateTime.of(2026, 3, 28, 10, 0), 1, WARSAW, NOW);

        assertThat(period.end()).isEqualTo(LocalDateTime.of(2026, 3, 29, 10, 0).atZone(WARSAW).toInstant());
        assertThat(period.duration()).isEqualTo(Duration.ofHours(23));
    }

    @Test
    void rejectsAStartInThePast() {
        assertThatThrownBy(() -> RULES.periodFor(LocalDateTime.of(2026, 2, 28, 10, 0), 1, WARSAW, NOW))
                .isInstanceOf(RuleViolation.class)
                .hasMessage("Start is in the past");
    }

    @Test
    void rejectsZeroOrMoreThanThirtyDays() {
        LocalDateTime start = LocalDateTime.of(2026, 3, 2, 10, 0);

        assertThatThrownBy(() -> RULES.periodFor(start, 0, WARSAW, NOW)).isInstanceOf(RuleViolation.class);
        assertThatThrownBy(() -> RULES.periodFor(start, 31, WARSAW, NOW)).isInstanceOf(RuleViolation.class);
    }

    @Test
    void rejectsAStartMoreThanAYearAhead() {
        assertThatThrownBy(() -> RULES.periodFor(LocalDateTime.of(2027, 3, 3, 10, 0), 1, WARSAW, NOW))
                .isInstanceOf(RuleViolation.class)
                .hasMessageContaining("365 days ahead");
    }
}
