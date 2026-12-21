package com.github.kovalenkodmitriy.vacancytracker.repository;

import java.util.Collection;
import java.util.Set;

public interface VacancyHistoryRepository {
    Set<String> findSeenIds(Long userId);
    void addSeenIds(Long userId, Collection<String> ids);
    void delete(Long userId);
}