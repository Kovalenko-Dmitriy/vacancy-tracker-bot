package com.github.kovalenkodmitriy.vacancytracker.bot.command;

import com.github.kovalenkodmitriy.vacancytracker.bot.dto.IncomingMessage;
import com.github.kovalenkodmitriy.vacancytracker.bot.keyboard.KeyboardFactory;
import com.github.kovalenkodmitriy.vacancytracker.model.BotUser;
import com.github.kovalenkodmitriy.vacancytracker.model.FilterSettings;
import com.github.kovalenkodmitriy.vacancytracker.service.UserService;
import org.telegram.telegrambots.meta.api.methods.botapimethods.BotApiMethod;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class StartCommand implements BotCommand {
    private final UserService userService;

    public StartCommand(UserService userService) {
        this.userService = userService;
    }

    @Override
    public boolean supports(IncomingMessage message) {
        return "/start".equals(message.command());
    }

    @Override
    public BotApiMethod<? extends Serializable> execute(IncomingMessage message) {
        boolean existed = userService.exists(message.userId());
        BotUser user = userService.getOrCreate(message.userId(), message.chatId());

        String text;
        if (!existed) {
            text = "Вы успешно зарегистрированы в Vacancy Tracker Bot!\n" +
                    "Определён ваш часовой пояс: " + formatOffset(user.timezoneOffsetMinutes()) +
                    " (автоматически по системному времени).\n" +
                    "Для изменения используйте /timezone или введите пояс вручную, например UTC+3:30.\n" +
                    "Используйте команду /menu для получения списка команд.";
        } else {
            text = "Vacancy Tracker Bot приветствует вас!\n" +
                    "Вы ранее регистрировались в нашем боте, можете приступать к его использованию.\n" +
                    "Сейчас используется часовой пояс " + formatOffset(user.timezoneOffsetMinutes()) +
                    ", для изменения используйте /timezone или введите, например, UTC+3:30.\n\n" +
                    "Ранее заданные фильтры:\n" + formatFilters(user.filters()) + "\n\n" +
                    "Введите команду /menu для получения списка команд.";
        }

        return SendMessage.builder()
                .chatId(message.chatId())
                .text(text)
                .replyMarkup(KeyboardFactory.backToMenu())
                .build();
    }

    private String formatFilters(FilterSettings f) {
        if (f == null || (f.regionCode() == null && f.minExperience() == null
                && f.minSalary() == null && (f.keyword() == null || f.keyword().isBlank()))) {
            return "Фильтры не заданы";
        }
        List<String> parts = new ArrayList<>();
        if (f.regionCode() != null) {
            String regionLabel = f.regionName() != null ? f.regionName() : f.regionCode();
            parts.add("Регион [" + regionLabel + "]");
        }
        if (f.minExperience() != null) parts.add("Минимальный опыт [" + f.minExperience() + "]");
        if (f.minSalary() != null) parts.add("Минимальная зарплата [" + f.minSalary() + "]");
        if (f.keyword() != null && !f.keyword().isBlank()) parts.add("Слово для поиска [" + f.keyword() + "]");
        return String.join("\n", parts);
    }

    private String formatOffset(int minutes) {
        if (minutes == 0) return "UTC";
        String sign = minutes > 0 ? "+" : "-";
        int abs = Math.abs(minutes);
        int h = abs / 60;
        int m = abs % 60;
        return "UTC" + sign + String.format("%02d", h) + (m > 0 ? ":" + String.format("%02d", m) : ":00");
    }
}