package com.github.kovalenkodmitriy.vacancytracker.service;

import com.github.kovalenkodmitriy.vacancytracker.model.BotUser;
import com.github.kovalenkodmitriy.vacancytracker.model.NotificationSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;




public class SchedulerService {
    private static final Logger log = LoggerFactory.getLogger(SchedulerService.class);
    private static final long DAY_SECONDS = TimeUnit.DAYS.toSeconds(1);

    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "vacancy-scheduler");
                t.setDaemon(true);
                return t;
            });

    private final Map<Long, ScheduledFuture<?>> tasks = new ConcurrentHashMap<>();

    /** Рассчитывает задержку до следующего срабатывания с учётом смещения UTC. */
    public static Duration delayUntilNextRun(int offsetMinutes, NotificationSettings ns) {
        ZoneOffset offset = ZoneOffset.ofTotalSeconds(offsetMinutes * 60);
        Instant now = Instant.now();
        var nowLocal = now.atOffset(offset);
        var targetLocal = nowLocal.toLocalDate().atTime(LocalTime.of(ns.hour(), ns.minute()))
                .atOffset(offset);
        if (!targetLocal.isAfter(nowLocal)) {
            targetLocal = targetLocal.plusDays(1);
        }
        return Duration.between(now, targetLocal.toInstant());
    }

    public synchronized void scheduleDaily(BotUser user, Consumer<BotUser> task) {
        cancel(user.userId());
        if (user.notificationSettings() == null) return;

        Duration delay = delayUntilNextRun(user.timezoneOffsetMinutes(), user.notificationSettings());
        long initialSeconds = Math.max(1, delay.getSeconds());

        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(() -> {
            try {
                task.accept(user);
            } catch (Exception e) {
                log.error("Ошибка при выполнении задачи для пользователя {}", user.userId(), e);
            }
        }, initialSeconds, DAY_SECONDS, TimeUnit.SECONDS);

        tasks.put(user.userId(), future);
        log.info("Задача для пользователя {} запланирована через {} сек", user.userId(), initialSeconds);
    }

    public synchronized void cancel(Long userId) {
        ScheduledFuture<?> f = tasks.remove(userId);
        if (f != null) f.cancel(false);
    }

    public void shutdown() {
        scheduler.shutdownNow();
    }
}