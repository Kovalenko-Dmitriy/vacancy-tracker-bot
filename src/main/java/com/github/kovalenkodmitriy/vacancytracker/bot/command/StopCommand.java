package com.github.kovalenkodmitriy.vacancytracker.bot.command;

import com.github.kovalenkodmitriy.vacancytracker.bot.dto.IncomingMessage;
import com.github.kovalenkodmitriy.vacancytracker.bot.keyboard.KeyboardFactory;
import com.github.kovalenkodmitriy.vacancytracker.service.SchedulerService;
import com.github.kovalenkodmitriy.vacancytracker.service.UserService;
import org.telegram.telegrambots.meta.api.methods.botapimethods.BotApiMethod;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;

import java.io.Serializable;

public class StopCommand implements BotCommand {
    private final UserService userService;
    private final SchedulerService schedulerService;

    public StopCommand(UserService userService, SchedulerService schedulerService) {
        this.userService = userService;
        this.schedulerService = schedulerService;
    }

    @Override
    public boolean supports(IncomingMessage message) {
        String c = message.command();
        return "/stop".equals(c) || "/stop_yes".equals(c) || "/stop_no".equals(c);
    }

    @Override
    public BotApiMethod<? extends Serializable> execute(IncomingMessage message) {
        String cmd = message.command();
        if ("/stop".equals(cmd)) {
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text("Вся информация, связанная с вашими данными, будет удалена!\nВы уверены?")
                    .replyMarkup(KeyboardFactory.stopConfirm())
                    .build();
        } else if ("/stop_yes".equals(cmd)) {
            schedulerService.cancel(message.userId());
            userService.deleteUser(message.userId());
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text("Вся информация, связанная с вашими данными, удалена!\n" +
                            "Благодарим за использование Vacancy Tracker Bot!")
                    .build();
        } else if ("/stop_no".equals(cmd)) {
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text("Благодарим, что продолжаете пользоваться Vacancy Tracker Bot!")
                    .build();
        }
        return null;
    }
}