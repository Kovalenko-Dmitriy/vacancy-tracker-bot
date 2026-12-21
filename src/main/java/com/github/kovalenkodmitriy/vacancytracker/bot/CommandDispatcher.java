package com.github.kovalenkodmitriy.vacancytracker.bot;

import com.github.kovalenkodmitriy.vacancytracker.bot.command.BotCommand;
import com.github.kovalenkodmitriy.vacancytracker.bot.dto.IncomingMessage;
import org.telegram.telegrambots.meta.api.methods.botapimethods.BotApiMethod;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;

import java.io.Serializable;
import java.util.List;

public class CommandDispatcher {
    private final List<BotCommand> commands;

    public CommandDispatcher(List<BotCommand> commands) {
        this.commands = commands;
    }

    public BotApiMethod<? extends Serializable> dispatch(IncomingMessage message) {
        for (BotCommand cmd : commands) {
            if (cmd.supports(message)) {
                return cmd.execute(message);
            }
        }
        if (message.command() != null) {
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text("Неизвестная команда. Используйте /menu.")
                    .build();
        }
        return SendMessage.builder()
                .chatId(message.chatId())
                .text("Используйте /menu для списка команд.")
                .build();
    }
}