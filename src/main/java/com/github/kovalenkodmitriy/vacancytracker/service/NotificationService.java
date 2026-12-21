package com.github.kovalenkodmitriy.vacancytracker.service;

import com.github.kovalenkodmitriy.vacancytracker.bot.keyboard.KeyboardFactory;
import com.github.kovalenkodmitriy.vacancytracker.model.BotUser;
import com.github.kovalenkodmitriy.vacancytracker.model.Vacancy;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;
import com.github.kovalenkodmitriy.vacancytracker.exception.VacancyApiException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class NotificationService {
    private final TelegramClient telegramClient;
    private final VacancyService vacancyService;
    private final Map<Long, List<Vacancy>> cache = new ConcurrentHashMap<>();

    public NotificationService(TelegramClient telegramClient, VacancyService vacancyService) {
        this.telegramClient = telegramClient;
        this.vacancyService = vacancyService;
    }

    public void sendNotifications(BotUser user) {
        sendText(user.chatId(), "🔍 Проверяю новые вакансии…");

        List<Vacancy> newVacancies;
        try {
            newVacancies = vacancyService.findNewVacancies(user);
        } catch (VacancyApiException e) {
            sendText(user.chatId(),
                    "⚠️ Не удалось получить вакансии: сервис временно недоступен. Попробуем позже.");
            return;
        }

        if (newVacancies.isEmpty()) {
            sendText(user.chatId(), "Новых вакансий не найдено.");
            return;
        }

        cache.put(user.userId(), newVacancies);
        vacancyService.markAsSeen(user.userId(), newVacancies);
        SendMessage sm = buildPageMessage(user.userId(), user.chatId(), 0);
        if (sm != null) {
            try {
                telegramClient.execute(sm);
            } catch (TelegramApiException e) {
                e.printStackTrace();
            }
        }
    }

    private void sendText(long chatId, String text) {
        SendMessage msg = SendMessage.builder()
                .chatId(chatId)
                .text(text)
                .build();
        try {
            telegramClient.execute(msg);
        } catch (TelegramApiException e) {
            e.printStackTrace();
        }
    }

    public SendMessage buildPageMessage(long userId, long chatId, int page) {
        List<Vacancy> list = cache.get(userId);
        if (list == null || list.isEmpty()) return null;

        final int pageSize = 10;
        int totalPages = (int) Math.ceil((double) list.size() / pageSize);
        if (page < 0 || page >= totalPages) return null;

        int from = page * pageSize;
        int to = Math.min(from + pageSize, list.size());
        List<Vacancy> pageList = list.subList(from, to);

        StringBuilder sb = new StringBuilder();
        for (Vacancy v : pageList) {
            sb.append("Вакансия: \"").append(escapeHtml(v.name())).append("\"\n");
            sb.append("Компания: \"").append(escapeHtml(v.company())).append("\"\n");
            sb.append("Зарплата: ").append(formatSalary(v)).append("\n");
            sb.append("Опыт: ").append(v.experience() != null ? v.experience() : "не указан").append(".\n");
            sb.append("Подробное описание вакансии <a href=\"").append(v.url()).append("\">здесь</a>\n\n");
        }

        SendMessage.SendMessageBuilder builder = SendMessage.builder()
                .chatId(chatId)
                .text(sb.toString())
                .parseMode("HTML");

        if (totalPages > 1) {
            builder.replyMarkup(KeyboardFactory.vacancyPagination(page, totalPages));
        }
        return builder.build();
    }

    private String formatSalary(Vacancy v) {
        Integer from = v.salaryFrom();
        Integer to = v.salaryTo();
        if (from == null && to == null) return "не указана";
        if (from != null && to != null) return from + "-" + to + " руб.";
        if (from != null) return "от " + from + " руб.";
        return "до " + to + " руб.";
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}