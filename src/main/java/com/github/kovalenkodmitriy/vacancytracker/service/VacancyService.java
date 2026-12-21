package com.github.kovalenkodmitriy.vacancytracker.service;

import com.github.kovalenkodmitriy.vacancytracker.exception.VacancyApiException;
import com.github.kovalenkodmitriy.vacancytracker.model.BotUser;
import com.github.kovalenkodmitriy.vacancytracker.model.Vacancy;
import com.github.kovalenkodmitriy.vacancytracker.repository.VacancyHistoryRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class VacancyService {
    private final Map<String, VacancyProvider> providers;
    private final VacancyHistoryRepository historyRepository;

    public VacancyService(Map<String, VacancyProvider> providers,
                          VacancyHistoryRepository historyRepository) {
        this.providers = providers;
        this.historyRepository = historyRepository;
    }

    public List<Vacancy> findNewVacancies(BotUser user) {
        VacancyProvider provider = providers.get(user.preferredProvider());
        if (provider == null) {
            throw new VacancyApiException("Источник вакансий недоступен: " + user.preferredProvider());
        }
        List<Vacancy> all = provider.searchVacancies(user.filters());
        Set<String> seen = historyRepository.findSeenIds(user.userId());

        List<Vacancy> fresh = new ArrayList<>();
        for (Vacancy v : all) {
            if (!seen.contains(v.id())) {
                fresh.add(v);
            }
        }
        return fresh;
    }

    public void markAsSeen(long userId, List<Vacancy> vacancies) {
        List<String> ids = vacancies.stream().map(Vacancy::id).toList();
        if (!ids.isEmpty()) {
            historyRepository.addSeenIds(userId, ids);
        }
    }
}