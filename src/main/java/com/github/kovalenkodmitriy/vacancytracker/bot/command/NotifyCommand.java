package com.github.kovalenkodmitriy.vacancytracker.bot.command;

import com.github.kovalenkodmitriy.vacancytracker.bot.dto.IncomingMessage;
import com.github.kovalenkodmitriy.vacancytracker.bot.keyboard.KeyboardFactory;
import com.github.kovalenkodmitriy.vacancytracker.model.BotUser;
import com.github.kovalenkodmitriy.vacancytracker.model.NotificationSettings;
import com.github.kovalenkodmitriy.vacancytracker.service.UserService;
import org.telegram.telegrambots.meta.api.methods.botapimethods.BotApiMethod;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;

import java.io.Serializable;
import java.util.regex.Pattern;

public class NotifyCommand implements BotCommand {
    private static final Pattern TIME_PATTERN = Pattern.compile("^\\d{1,2}\\s+\\d{1,2}$");

    private final UserService userService;

    public NotifyCommand(UserService userService) {
        this.userService = userService;
    }

    @Override
    public boolean supports(IncomingMessage message) {
        String c = message.command();
        if (c != null) {
            return "/notify".equals(c) || "/notify_set".equals(c);
        }
        // Ручной ввод времени: "15 40", "9 5" и т.п.
        return TIME_PATTERN.matcher(message.rawText().trim()).matches();
    }

    @Override
    public BotApiMethod<? extends Serializable> execute(IncomingMessage message) {
        String cmd = message.command();

        // Показ меню по команде /notify без аргументов
        if ("/notify".equals(cmd) && message.args().length == 0) {
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text("Выбирайте время уведомления, либо введите время, например 15 30 " +
                            "(разделитель часов и минут — пробел)")
                    .replyMarkup(KeyboardFactory.notifyMenu())
                    .build();
        }

        int h;
        int m;
        try {
            if (cmd == null) {
                // Ручной ввод "15 40"
                String[] parts = message.rawText().trim().split("\\s+");
                h = Integer.parseInt(parts[0]);
                m = Integer.parseInt(parts[1]);
            } else {
                // /notify 15 40 или /notify_set 15 40
                if (message.args().length < 2) {
                    return SendMessage.builder()
                            .chatId(message.chatId())
                            .text("Укажите часы и минуты через пробел.")
                            .build();
                }
                h = Integer.parseInt(message.args()[0]);
                m = Integer.parseInt(message.args()[1]);
            }
        } catch (NumberFormatException e) {
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text("Некорректное время.")
                    .build();
        }

        NotificationSettings ns;
        try {
            ns = new NotificationSettings(h, m);
        } catch (IllegalArgumentException e) {
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text(e.getMessage())
                    .build();
        }

        userService.getOrCreate(message.userId(), message.chatId());
        BotUser user = userService.updateNotificationSettings(message.userId(), ns);

        return SendMessage.builder()
                .chatId(message.chatId())
                .text(String.format("Время уведомления установлено на %02d:%02d.%n" +
                        "Задайте критерии поиска и время нотификации.%n" +
                        "Затем нажмите \"Готово\", либо введите команду /ready.", h, m))
                .replyMarkup(KeyboardFactory.mainMenu(user))
                .build();
    }
}