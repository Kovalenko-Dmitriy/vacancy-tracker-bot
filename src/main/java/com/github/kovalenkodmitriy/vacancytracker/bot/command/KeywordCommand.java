package com.github.kovalenkodmitriy.vacancytracker.bot.command;

import com.github.kovalenkodmitriy.vacancytracker.bot.dto.IncomingMessage;
import com.github.kovalenkodmitriy.vacancytracker.bot.keyboard.KeyboardFactory;
import com.github.kovalenkodmitriy.vacancytracker.exception.VacancyApiException;
import com.github.kovalenkodmitriy.vacancytracker.model.BotUser;
import com.github.kovalenkodmitriy.vacancytracker.model.FilterSettings;
import com.github.kovalenkodmitriy.vacancytracker.model.Region;
import com.github.kovalenkodmitriy.vacancytracker.service.RegionService;
import com.github.kovalenkodmitriy.vacancytracker.service.UserService;
import org.telegram.telegrambots.meta.api.methods.botapimethods.BotApiMethod;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;

import java.io.Serializable;
import java.util.List;

public class KeywordCommand implements BotCommand {
    private final UserService userService;
    private final RegionService regionService;

    public KeywordCommand(UserService userService, RegionService regionService) {
        this.userService = userService;
        this.regionService = regionService;
    }

    @Override
    public boolean supports(IncomingMessage message) {
        String cmd = message.command();
        if (cmd != null) {
            return "/keyword".equals(cmd) || "/kw_set".equals(cmd);
        }
        String text = message.rawText().trim();
        if (text.isEmpty() || text.startsWith("/")) return false;
        if (text.matches("^\\d{1,2}\\s+\\d{1,2}$")) return false;
        if (text.matches("(?i)^UTC.*")) return false;
        return true;
    }

    @Override
    public BotApiMethod<? extends Serializable> execute(IncomingMessage message) {
        String cmd = message.command();

        if ("/keyword".equals(cmd) && message.args().length == 0) {
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text("Выберите IT-профессию из списка или отправьте свой текст, " +
                            "например: тестировщик, java-разработчик, сварщик")
                    .replyMarkup(KeyboardFactory.keywordMenu())
                    .build();
        }

        String keyword = (cmd == null) ? message.rawText().trim() : message.argsAsText();
        if (keyword.isBlank()) {
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text("Ключевое слово не задано.")
                    .build();
        }

        BotUser user = userService.getOrCreate(message.userId(), message.chatId());

        // 👇 Если введено «Россия» / «вся Россия» — сбрасываем регион, а не ставим keyword
        if (cmd == null && isAllRussia(keyword)) {
            FilterSettings old = user.filters();
            FilterSettings updated = new FilterSettings(
                    null, null,
                    old.minExperience(), old.minSalary(), old.keyword()
            );
            user = userService.updateFilters(message.userId(), updated);
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text("Регион сброшен: поиск по всей России.")
                    .replyMarkup(KeyboardFactory.mainMenu(user))
                    .build();
        }

        // Если введённый текст — название региона, устанавливаем регион
        if (cmd == null) {
            try {
                List<Region> matched = regionService.findByName(user.preferredProvider(), keyword);
                if (matched.size() == 1) {
                    FilterSettings old = user.filters();
                    FilterSettings updated = new FilterSettings(
                            matched.get(0).code(), matched.get(0).name(),
                            old.minExperience(), old.minSalary(), old.keyword()
                    );
                    user = userService.updateFilters(message.userId(), updated);
                    return SendMessage.builder()
                            .chatId(message.chatId())
                            .text("Регион установлен: " + matched.get(0).name() + ".\n" +
                                    "Задайте критерии поиска и время нотификации, затем /ready.")
                            .replyMarkup(KeyboardFactory.mainMenu(user))
                            .build();
                }
                if (matched.size() > 1) {
                    return SendMessage.builder()
                            .chatId(message.chatId())
                            .text("Найдено несколько регионов. Уточните выбор:")
                            .replyMarkup(KeyboardFactory.regionsPage(matched, 0))
                            .build();
                }
            } catch (VacancyApiException e) {
                // не смогли загрузить регионы — трактуем как ключевое слово
            }
        }

        FilterSettings old = user.filters();
        FilterSettings updated = new FilterSettings(
                old.regionCode(), old.regionName(),
                old.minExperience(), old.minSalary(), keyword
        );
        user = userService.updateFilters(message.userId(), updated);

        return SendMessage.builder()
                .chatId(message.chatId())
                .text("Задайте критерии поиска и время нотификации.\n" +
                        "Затем нажмите \"Готово\", либо введите команду /ready.")
                .replyMarkup(KeyboardFactory.mainMenu(user))
                .build();
    }

    private boolean isAllRussia(String query) {
        if (query == null) return false;
        String q = query.trim().toLowerCase();
        return q.equals("россия") || q.equals("вся россия") || q.equals("all");
    }
}