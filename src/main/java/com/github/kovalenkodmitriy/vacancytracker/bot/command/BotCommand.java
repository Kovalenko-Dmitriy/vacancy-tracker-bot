package com.github.kovalenkodmitriy.vacancytracker.bot.command;

import com.github.kovalenkodmitriy.vacancytracker.bot.dto.IncomingMessage;
import org.telegram.telegrambots.meta.api.methods.botapimethods.BotApiMethod;

import java.io.Serializable;

public interface BotCommand {
    boolean supports(IncomingMessage message);
    BotApiMethod<? extends Serializable> execute(IncomingMessage message);
}