package com.github.kovalenkodmitriy.vacancytracker.service;

import com.github.kovalenkodmitriy.vacancytracker.model.NotificationSettings;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class SchedulerServiceTest {

    @Test
    void delayIsPositiveAndWithinDay() {
        NotificationSettings ns = new NotificationSettings(12, 0);
        Duration delay = SchedulerService.delayUntilNextRun(180, ns); // UTC+3
        assertThat(delay).isPositive();
        assertThat(delay).isLessThanOrEqualTo(Duration.ofHours(24));
    }

    @Test
    void delayForTargetInFutureIsWithinMinutes() {
        LocalTime nowUtc = LocalTime.now(ZoneOffset.UTC);
        LocalTime target = nowUtc.plusMinutes(5);
        NotificationSettings ns = new NotificationSettings(target.getHour(), target.getMinute());
        Duration delay = SchedulerService.delayUntilNextRun(0, ns);
        assertThat(delay).isBetween(Duration.ofMinutes(3), Duration.ofMinutes(7));
    }

    @Test
    void delayForTargetInPastIsAlmostDay() {
        LocalTime nowUtc = LocalTime.now(ZoneOffset.UTC);
        LocalTime target = nowUtc.minusMinutes(5);
        NotificationSettings ns = new NotificationSettings(target.getHour(), target.getMinute());
        Duration delay = SchedulerService.delayUntilNextRun(0, ns);
        assertThat(delay).isGreaterThan(Duration.ofHours(23));
        assertThat(delay).isLessThan(Duration.ofHours(24));
    }
}