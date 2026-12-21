package com.github.kovalenkodmitriy.vacancytracker.bot.command;

import com.github.kovalenkodmitriy.vacancytracker.bot.dto.IncomingMessage;
import com.github.kovalenkodmitriy.vacancytracker.bot.keyboard.KeyboardFactory;
import com.github.kovalenkodmitriy.vacancytracker.model.BotUser;
import com.github.kovalenkodmitriy.vacancytracker.model.FilterSettings;
import com.github.kovalenkodmitriy.vacancytracker.service.UserService;
import org.telegram.telegrambots.meta.api.methods.botapimethods.BotApiMethod;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;

import java.io.Serializable;

public class SalaryCommand implements BotCommand {
    private final UserService userService;

    public SalaryCommand(UserService userService) {
        this.userService = userService;
    }

    @Override
    public boolean supports(IncomingMessage message) {
        String c = message.command();
        return "/salary".equals(c) || "/sal_set".equals(c);
    }

    @Override
    public BotApiMethod<? extends Serializable> execute(IncomingMessage message) {
        if ("/salary".equals(message.command()) && message.args().length == 0) {
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text("Выбирайте желаемую минимальную зарплату из предложенных вариантов или введите команду, например /salary 10000")
                    .replyMarkup(KeyboardFactory.salaryMenu())
                    .build();
        }
        String arg = message.args().length > 0 ? message.args()[0] : null;
        if (arg == null) {
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text("Укажите сумму.")
                    .build();
        }
        Integer sal;
        if ("none".equalsIgnoreCase(arg)) {
            sal = null;
        } else {
            try { sal = Integer.parseInt(arg); } catch (NumberFormatException e) { sal = null; }
        }
        BotUser user = userService.getOrCreate(message.userId(), message.chatId());
        FilterSettings old = user.filters();
        FilterSettings updated = new FilterSettings(old.regionCode(), old.regionName(), old.minExperience(), sal, old.keyword()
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