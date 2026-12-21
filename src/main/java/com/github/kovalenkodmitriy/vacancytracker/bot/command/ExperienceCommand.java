package com.github.kovalenkodmitriy.vacancytracker.bot.command;

import com.github.kovalenkodmitriy.vacancytracker.bot.dto.IncomingMessage;
import com.github.kovalenkodmitriy.vacancytracker.bot.keyboard.KeyboardFactory;
import com.github.kovalenkodmitriy.vacancytracker.model.BotUser;
import com.github.kovalenkodmitriy.vacancytracker.model.FilterSettings;
import com.github.kovalenkodmitriy.vacancytracker.service.UserService;
import org.telegram.telegrambots.meta.api.methods.botapimethods.BotApiMethod;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;

import java.io.Serializable;

public class ExperienceCommand implements BotCommand {
    private final UserService userService;

    public ExperienceCommand(UserService userService) {
        this.userService = userService;
    }

    @Override
    public boolean supports(IncomingMessage message) {
        String c = message.command();
        return "/experience".equals(c) || "/exp_set".equals(c);
    }

    @Override
    public BotApiMethod<? extends Serializable> execute(IncomingMessage message) {
        if ("/experience".equals(message.command()) && message.args().length == 0) {
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text("Выбирайте минимальный опыт:")
                    .replyMarkup(KeyboardFactory.experienceMenu())
                    .build();
        }
        String arg = message.args().length > 0 ? message.args()[0] : null;
        if (arg == null) {
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text("Укажите количество лет опыта.")
                    .build();
        }
        Integer exp;
        if ("none".equalsIgnoreCase(arg)) {
            exp = null;
        } else {
            try { exp = Integer.parseInt(arg); } catch (NumberFormatException e) { exp = null; }
        }
        BotUser user = userService.getOrCreate(message.userId(), message.chatId());
        FilterSettings old = user.filters();
        FilterSettings updated = new FilterSettings(
                old.regionCode(), old.regionName(), exp, old.minSalary(), old.keyword()
        );
        user = userService.updateFilters(message.userId(), updated);
        return SendMessage.builder()
                .chatId(message.chatId())
                .text("Задайте критерии поиска и время нотификации.\n" +
                        "Затем нажмите \"Готово\", либо введите команду /ready.")
                .replyMarkup(KeyboardFactory.mainMenu(user))
                .build();
    }
}