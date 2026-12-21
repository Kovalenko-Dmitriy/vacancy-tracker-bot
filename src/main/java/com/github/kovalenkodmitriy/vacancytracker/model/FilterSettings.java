package com.github.kovalenkodmitriy.vacancytracker.model;

public record FilterSettings(
        String regionCode,
        String regionName,
        Integer minExperience,
        Integer minSalary,
        String keyword
) {
    public static FilterSettings empty() {
        return new FilterSettings(null, null, null, null, null);
    }
}