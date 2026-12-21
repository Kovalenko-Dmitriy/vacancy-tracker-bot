package com.github.kovalenkodmitriy.vacancytracker.config;

public record Config(String botToken, String botUsername) {
    public Config {
        if (botToken == null || botToken.isBlank()) {
            throw new IllegalStateException("Не задана переменная окружения VACANCY_BOT_TOKEN");
        }
        if (botUsername == null || botUsername.isBlank()) {
            throw new IllegalStateException("Не задана переменная окружения VACANCY_BOT_USERNAME");
        }
    }
}