package com.github.kovalenkodmitriy.vacancytracker.bot.command;

import com.github.kovalenkodmitriy.vacancytracker.bot.dto.IncomingMessage;
import com.github.kovalenkodmitriy.vacancytracker.bot.keyboard.KeyboardFactory;
import com.github.kovalenkodmitriy.vacancytracker.service.UserService;
import org.telegram.telegrambots.meta.api.methods.botapimethods.BotApiMethod;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;

import java.io.Serializable;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TimezoneCommand implements BotCommand {
    private final UserService userService;
    private static final Pattern PATTERN = Pattern.compile("(?i)^UTC([+-])?(\\d{1,2})(?::(\\d{2}))?$");

    public TimezoneCommand(UserService userService) {
        this.userService = userService;
    }

    @Override
    public boolean supports(IncomingMessage message) {
        String c = message.command();
        if ("/timezone".equals(c) || "/tz_set".equals(c)) return true;
        if (c != null) return false;
        return PATTERN.matcher(message.rawText().trim()).matches();
    }

    @Override
    public BotApiMethod<? extends Serializable> execute(IncomingMessage message) {
        Matcher m = PATTERN.matcher(message.rawText().trim());
        if (!m.matches()) return null;
        String sign = m.group(1);
        int hours = Integer.parseInt(m.group(2));
        int minutes = m.group(3) != null ? Integer.parseInt(m.group(3)) : 0;
        int offset = hours * 60 + minutes;
        if ("-".equals(sign)) offset = -offset;

        userService.getOrCreate(message.userId(), message.chatId());
        userService.updateTimezone(message.userId(), offset);

        return SendMessage.builder()
                .chatId(message.chatId())
                .text("Для нотификации будет использован часовой пояс " + formatOffset(offset))
                .replyMarkup(KeyboardFactory.backToMenu())
                .build();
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