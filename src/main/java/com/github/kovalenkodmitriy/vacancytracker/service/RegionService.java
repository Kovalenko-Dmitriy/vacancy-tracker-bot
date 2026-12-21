package com.github.kovalenkodmitriy.vacancytracker.service;

import com.github.kovalenkodmitriy.vacancytracker.exception.VacancyApiException;
import com.github.kovalenkodmitriy.vacancytracker.model.Region;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class RegionService {
    private final Map<String, VacancyProvider> providers;
    private final Map<String, List<Region>> cache = new ConcurrentHashMap<>();

    public RegionService(Map<String, VacancyProvider> providers) {
        this.providers = providers;
    }

    public List<Region> getRegions(String providerName) {
        VacancyProvider provider = providers.get(providerName);
        if (provider == null) {
            throw new VacancyApiException("Источник вакансий недоступен: " + providerName);
        }
        return cache.computeIfAbsent(providerName, k -> provider.fetchRegions());
    }

    public List<Region> findByName(String providerName, String query) {
        if (query == null || query.isBlank()) {
            return List.of();
        }
        String q = query.trim().toLowerCase();
        return getRegions(providerName).stream()
                .filter(r -> r.name() != null && r.name().toLowerCase().contains(q))
                .toList();
    }
}