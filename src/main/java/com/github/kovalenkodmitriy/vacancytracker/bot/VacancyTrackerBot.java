package com.github.kovalenkodmitriy.vacancytracker.bot;

import com.github.kovalenkodmitriy.vacancytracker.bot.dto.IncomingMessage;
import com.github.kovalenkodmitriy.vacancytracker.bot.dto.UpdateMapper;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.botapimethods.BotApiMethod;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;
import org.telegram.telegrambots.meta.api.methods.AnswerCallbackQuery;
import java.io.Serializable;

public class VacancyTrackerBot implements LongPollingSingleThreadUpdateConsumer {
    private final TelegramClient telegramClient;
    private final CommandDispatcher dispatcher;

    public VacancyTrackerBot(TelegramClient telegramClient, CommandDispatcher dispatcher) {
        this.telegramClient = telegramClient;
        this.dispatcher = dispatcher;
    }

    @Override
    public void consume(Update update) {
        if (update.hasCallbackQuery()) {
            try {
                telegramClient.execute(AnswerCallbackQuery.builder()
                        .callbackQueryId(update.getCallbackQuery().getId())
                        .build());
            } catch (TelegramApiException e) {
                // не критично: просто не сможем убрать «часики» с кнопки
            }
        }

        IncomingMessage message = UpdateMapper.map(update);
        BotApiMethod<? extends Serializable> response = dispatcher.dispatch(message);
        if (response != null) {
            try {
                telegramClient.execute(response);
            } catch (TelegramApiException e) {
                e.printStackTrace();
            }
        }
    }
}