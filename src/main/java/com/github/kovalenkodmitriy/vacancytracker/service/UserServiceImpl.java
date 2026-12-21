package com.github.kovalenkodmitriy.vacancytracker.service;

import com.github.kovalenkodmitriy.vacancytracker.model.BotUser;
import com.github.kovalenkodmitriy.vacancytracker.model.FilterSettings;
import com.github.kovalenkodmitriy.vacancytracker.model.NotificationSettings;
import com.github.kovalenkodmitriy.vacancytracker.repository.UserRepository;
import com.github.kovalenkodmitriy.vacancytracker.repository.VacancyHistoryRepository;

import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final VacancyHistoryRepository historyRepository;

    public UserServiceImpl(UserRepository userRepository, VacancyHistoryRepository historyRepository) {
        this.userRepository = userRepository;
        this.historyRepository = historyRepository;
    }

    @Override
    public boolean exists(long userId) {
        return userRepository.exists(userId);
    }

    @Override
    public BotUser getOrCreate(long userId, long chatId) {
        return userRepository.findById(userId).orElseGet(() -> {
            int systemOffsetMinutes = ZoneId.systemDefault()
                    .getRules()
                    .getOffset(Instant.now())
                    .getTotalSeconds() / 60;
            BotUser user = new BotUser(userId, chatId, systemOffsetMinutes,
                    FilterSettings.empty(), null, "trudvsem");
            userRepository.save(user);
            return user;
        });
    }

    @Override
    public BotUser updateTimezone(long userId, int offsetMinutes) {
        BotUser user = userRepository.findById(userId).orElseThrow();
        BotUser updated = user.withTimezoneOffsetMinutes(offsetMinutes);
        userRepository.save(updated);
        return updated;
    }

    @Override
    public BotUser updateFilters(long userId, FilterSettings filters) {
        BotUser user = userRepository.findById(userId).orElseThrow();
        BotUser updated = user.withFilters(filters);
        userRepository.save(updated);
        return updated;
    }

    @Override
    public BotUser updateNotificationSettings(long userId, NotificationSettings ns) {
        BotUser user = userRepository.findById(userId).orElseThrow();
        BotUser updated = user.withNotificationSettings(ns);
        userRepository.save(updated);
        return updated;
    }

    @Override
    public BotUser updatePreferredProvider(long userId, String provider) {
        BotUser user = userRepository.findById(userId).orElseThrow();
        BotUser updated = user.withPreferredProvider(provider);
        userRepository.save(updated);
        return updated;
    }

    @Override
    public void deleteUser(long userId) {
        userRepository.delete(userId);
        historyRepository.delete(userId);
    }

    @Override
    public List<BotUser> findAll() {
        return userRepository.findAll();
    }
}