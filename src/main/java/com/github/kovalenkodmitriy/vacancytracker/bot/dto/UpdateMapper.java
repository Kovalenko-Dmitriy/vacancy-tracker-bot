package com.github.kovalenkodmitriy.vacancytracker.bot.dto;

import org.telegram.telegrambots.meta.api.objects.Update;

public final class UpdateMapper {
    private UpdateMapper() {}

    public static IncomingMessage map(Update update) {
        if (update.hasCallbackQuery()) {
            var cq = update.getCallbackQuery();
            long userId = cq.getFrom().getId();
            long chatId = cq.getMessage().getChatId();
            String data = cq.getData() == null ? "" : cq.getData();
            return IncomingMessage.of(userId, chatId, data, true);
        }
        var msg = update.getMessage();
        long userId = msg.getFrom().getId();
        long chatId = msg.getChatId();
        String text = msg.hasText() ? msg.getText() : "";
        return IncomingMessage.of(userId, chatId, text, false);
    }
}