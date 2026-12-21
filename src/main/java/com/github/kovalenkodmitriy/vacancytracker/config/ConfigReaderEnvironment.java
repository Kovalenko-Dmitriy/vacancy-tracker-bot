package com.github.kovalenkodmitriy.vacancytracker.config;

public class ConfigReaderEnvironment implements ConfigReader {
    @Override
    public Config read() {
        String token = System.getenv("VACANCY_BOT_TOKEN");
        String username = System.getenv("VACANCY_BOT_USERNAME");
        return new Config(token, username);
    }
}