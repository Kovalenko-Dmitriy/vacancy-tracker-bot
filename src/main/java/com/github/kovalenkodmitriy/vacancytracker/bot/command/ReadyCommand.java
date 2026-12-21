package com.github.kovalenkodmitriy.vacancytracker.bot.command;

import com.github.kovalenkodmitriy.vacancytracker.bot.dto.IncomingMessage;
import com.github.kovalenkodmitriy.vacancytracker.bot.keyboard.KeyboardFactory;
import com.github.kovalenkodmitriy.vacancytracker.model.BotUser;
import com.github.kovalenkodmitriy.vacancytracker.model.FilterSettings;
import com.github.kovalenkodmitriy.vacancytracker.service.NotificationService;
import com.github.kovalenkodmitriy.vacancytracker.service.SchedulerService;
import com.github.kovalenkodmitriy.vacancytracker.service.UserService;
import org.telegram.telegrambots.meta.api.methods.botapimethods.BotApiMethod;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class ReadyCommand implements BotCommand {
    private final UserService userService;
    private final SchedulerService schedulerService;
    private final NotificationService notificationService;

    public ReadyCommand(UserService userService, SchedulerService schedulerService, NotificationService notificationService) {
        this.userService = userService;
        this.schedulerService = schedulerService;
        this.notificationService = notificationService;
    }

    @Override
    public boolean supports(IncomingMessage message) {
        return "/ready".equals(message.command());
    }

    @Override
    public BotApiMethod<? extends Serializable> execute(IncomingMessage message) {
        BotUser user = userService.getOrCreate(message.userId(), message.chatId());
        if (user.notificationSettings() == null) {
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text("Не задано время нотификации! Задайте его, нажав кнопку ниже")
                    .replyMarkup(KeyboardFactory.notifyMenu())
                    .build();
        }
        schedulerService.scheduleDaily(user, notificationService::sendNotifications);
        String filterInfo = formatFilters(user.filters());
        String text = "Запланировано выполнение задачи нотификации о найденных вакансиях на " +
                String.format("%02d:%02d", user.notificationSettings().hour(), user.notificationSettings().minute()) + ".\n" +
                "Будут искаться новые вакансии по следующим параметрам:\n" + filterInfo;
        return SendMessage.builder()
                .chatId(message.chatId())
                .text(text)
                .replyMarkup(KeyboardFactory.backToMenu())
                .build();
    }

    private String formatFilters(FilterSettings f) {
        List<String> parts = new ArrayList<>();
        if (f.regionCode() != null) {
            String label = "Код региона: " + f.regionCode();
            if (f.regionName() != null) label += " (" + f.regionName() + ")";
            parts.add(label);
        }
        if (f.minSalary() != null) parts.add("Минимальная зарплата: " + f.minSalary());
        if (f.minExperience() != null) parts.add("Минимальный опыт: " + f.minExperience() + " лет");
        if (f.keyword() != null && !f.keyword().isBlank()) parts.add("Ключевые слова: " + f.keyword());
        if (parts.isEmpty()) parts.add("Все вакансии");
        return String.join("\n", parts);
    }
}