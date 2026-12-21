package com.github.kovalenkodmitriy.vacancytracker.service;

import com.github.kovalenkodmitriy.vacancytracker.model.BotUser;
import com.github.kovalenkodmitriy.vacancytracker.model.FilterSettings;
import com.github.kovalenkodmitriy.vacancytracker.model.NotificationSettings;

import java.util.List;

public interface UserService {
    boolean exists(long userId);
    BotUser getOrCreate(long userId, long chatId);
    BotUser updateTimezone(long userId, int offsetMinutes);
    BotUser updateFilters(long userId, FilterSettings filters);
    BotUser updateNotificationSettings(long userId, NotificationSettings ns);
    BotUser updatePreferredProvider(long userId, String provider);
    void deleteUser(long userId);
    List<BotUser> findAll();
}