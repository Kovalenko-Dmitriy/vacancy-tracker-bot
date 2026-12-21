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

public class RegionCommand implements BotCommand {
    private final UserService userService;
    private final RegionService regionService;

    public RegionCommand(UserService userService, RegionService regionService) {
        this.userService = userService;
        this.regionService = regionService;
    }

    @Override
    public boolean supports(IncomingMessage message) {
        String c = message.command();
        return "/region".equals(c) || "/region_page".equals(c) || "/region_set".equals(c) || "/city".equals(c);
    }

    @Override
    public BotApiMethod<? extends Serializable> execute(IncomingMessage message) {
        String cmd = message.command();

        if ("/region".equals(cmd)) {
            if (message.args().length > 0) {
                return setRegion(message, message.argsAsText());
            }
            return showRegions(message, 0);
        }
        if ("/city".equals(cmd)) {
            if (message.args().length == 0) {
                return SendMessage.builder()
                        .chatId(message.chatId())
                        .text("Укажите название города, например: /city Краснодар")
                        .build();
            }
            return setRegion(message, message.argsAsText());
        }
        if ("/region_page".equals(cmd)) {
            int page = 0;
            if (message.args().length > 0) {
                try { page = Integer.parseInt(message.args()[0]); } catch (NumberFormatException ignored) {}
            }
            return showRegions(message, page);
        }
        if ("/region_set".equals(cmd)) {
            if (message.args().length > 0) {
                return setRegion(message, message.args()[0]);
            }
            return showRegions(message, 0);
        }
        return null;
    }

    private BotApiMethod<? extends Serializable> showRegions(IncomingMessage message, int page) {
        BotUser user = userService.getOrCreate(message.userId(), message.chatId());
        try {
            List<Region> regions = regionService.getRegions(user.preferredProvider());
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text("Выбирайте регион или введите название города/региона " +
                            "(например, /city Краснодар или просто «Москва»). " +
                            "Чтобы искать по всей стране, введите «Россия».")
                    .replyMarkup(KeyboardFactory.regionsPage(regions, page))
                    .build();
        } catch (VacancyApiException e) {
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text("Не удалось загрузить регионы: " + e.getMessage())
                    .build();
        }
    }

    private BotApiMethod<? extends Serializable> setRegion(IncomingMessage message, String query) {
        BotUser user = userService.getOrCreate(message.userId(), message.chatId());

        if (isAllRussia(query)) {
            return applyRegion(message, user, null, "Россия");
        }

        List<Region> regions;
        try {
            regions = regionService.getRegions(user.preferredProvider());
        } catch (VacancyApiException e) {
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text("Не удалось загрузить регионы: " + e.getMessage())
                    .build();
        }

        // сначала точное совпадение по коду
        Region selected = regions.stream()
                .filter(r -> r.code().equalsIgnoreCase(query.trim()))
                .findFirst()
                .orElse(null);

        // если не нашли по коду — ищем по названию
        if (selected == null) {
            String q = query.trim().toLowerCase();
            List<Region> matched = regions.stream()
                    .filter(r -> r.name() != null && r.name().toLowerCase().contains(q))
                    .toList();

            if (matched.isEmpty()) {
                return SendMessage.builder()
                        .chatId(message.chatId())
                        .text("Регион \"" + query + "\" не найден. Попробуйте /region и выберите из списка.")
                        .build();
            }
            if (matched.size() > 1) {
                return SendMessage.builder()
                        .chatId(message.chatId())
                        .text("Найдено несколько регионов. Уточните выбор:")
                        .replyMarkup(KeyboardFactory.regionsPage(matched, 0))
                        .build();
            }
            selected = matched.get(0);
        }

        return applyRegion(message, user, selected.code(), selected.name());
    }

    private BotApiMethod<? extends Serializable> applyRegion(IncomingMessage message,
                                                             BotUser user,
                                                             String code,
                                                             String name) {
        FilterSettings old = user.filters();
        FilterSettings updated = new FilterSettings(
                code, name,
                old.minExperience(), old.minSalary(), old.keyword()
        );
        user = userService.updateFilters(message.userId(), updated);

        return SendMessage.builder()
                .chatId(message.chatId())
                .text("Регион установлен: " + name + ".\n" +
                        "Задайте критерии поиска и время нотификации, затем /ready.")
                .replyMarkup(KeyboardFactory.mainMenu(user))
                .build();
    }

    private boolean isAllRussia(String query) {
        if (query == null) return false;
        String q = query.trim().toLowerCase();
        return q.equals("россия") || q.equals("вся россия") || q.equals("all");
    }
}