package com.github.kovalenkodmitriy.vacancytracker.model;

import java.time.LocalDate;

public record Vacancy(
        String id,
        String name,
        String company,
        Integer salaryFrom,
        Integer salaryTo,
        Integer experience,
        String url,
        LocalDate publishedAt
) {
}