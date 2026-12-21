package com.github.kovalenkodmitriy.vacancytracker.bot.command;

import com.github.kovalenkodmitriy.vacancytracker.bot.dto.IncomingMessage;
import com.github.kovalenkodmitriy.vacancytracker.bot.keyboard.KeyboardFactory;
import com.github.kovalenkodmitriy.vacancytracker.model.BotUser;
import com.github.kovalenkodmitriy.vacancytracker.service.UserService;
import org.telegram.telegrambots.meta.api.methods.botapimethods.BotApiMethod;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;

import java.io.Serializable;

public class MenuCommand implements BotCommand {
    private final UserService userService;

    public MenuCommand(UserService userService) {
        this.userService = userService;
    }

    @Override
    public boolean supports(IncomingMessage message) {
        return "/menu".equals(message.command());
    }

    @Override
    public BotApiMethod<? extends Serializable> execute(IncomingMessage message) {
        BotUser user = userService.getOrCreate(message.userId(), message.chatId());
        return SendMessage.builder()
                .chatId(message.chatId())
                .text("Задайте критерии поиска и время нотификации.\n" +
                        "Затем нажмите \"Готово\", либо введите команду /ready.")
                .replyMarkup(KeyboardFactory.mainMenu(user))
                .build();
    }
}