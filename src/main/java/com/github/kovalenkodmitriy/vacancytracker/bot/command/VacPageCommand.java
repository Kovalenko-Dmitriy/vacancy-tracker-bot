package com.github.kovalenkodmitriy.vacancytracker.bot.command;

import com.github.kovalenkodmitriy.vacancytracker.bot.dto.IncomingMessage;
import com.github.kovalenkodmitriy.vacancytracker.service.NotificationService;
import org.telegram.telegrambots.meta.api.methods.botapimethods.BotApiMethod;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;

import java.io.Serializable;

public class VacPageCommand implements BotCommand {
    private final NotificationService notificationService;

    public VacPageCommand(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public boolean supports(IncomingMessage message) {
        return "/vac_page".equals(message.command());
    }

    @Override
    public BotApiMethod<? extends Serializable> execute(IncomingMessage message) {
        int page = 0;
        if (message.args().length > 0) {
            try { page = Integer.parseInt(message.args()[0]); } catch (NumberFormatException ignored) {}
        }
        SendMessage sm = notificationService.buildPageMessage(message.userId(), message.chatId(), page);
        if (sm == null) {
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text("Нет данных для отображения.")
                    .build();
        }
        return sm;
    }
}