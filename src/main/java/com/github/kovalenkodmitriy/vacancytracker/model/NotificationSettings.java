package com.github.kovalenkodmitriy.vacancytracker.model;

public record NotificationSettings(int hour, int minute) {
    public NotificationSettings {
        if (hour < 0 || hour > 23) {
            throw new IllegalArgumentException("Час должен быть в диапазоне 0..23");
        }
        if (minute < 0 || minute > 59) {
            throw new IllegalArgumentException("Минута должна быть в диапазоне 0..59");
        }
    }
}