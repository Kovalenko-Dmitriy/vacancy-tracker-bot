package com.github.kovalenkodmitriy.vacancytracker.model;

public record BotUser(
        long userId,
        long chatId,
        int timezoneOffsetMinutes,
        FilterSettings filters,
        NotificationSettings notificationSettings,
        String preferredProvider
) {
    public BotUser {
        if (preferredProvider == null || preferredProvider.isBlank()) {
            preferredProvider = "trudvsem";
        }
    }

    public BotUser withFilters(FilterSettings newFilters) {
        return new BotUser(userId, chatId, timezoneOffsetMinutes, newFilters, notificationSettings, preferredProvider);
    }

    public BotUser withNotificationSettings(NotificationSettings ns) {
        return new BotUser(userId, chatId, timezoneOffsetMinutes, filters, ns, preferredProvider);
    }

    public BotUser withTimezoneOffsetMinutes(int offset) {
        return new BotUser(userId, chatId, offset, filters, notificationSettings, preferredProvider);
    }

    public BotUser withPreferredProvider(String provider) {
        return new BotUser(userId, chatId, timezoneOffsetMinutes, filters, notificationSettings, provider);
    }
}