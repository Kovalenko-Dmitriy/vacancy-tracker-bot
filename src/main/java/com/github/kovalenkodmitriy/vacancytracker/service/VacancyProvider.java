package com.github.kovalenkodmitriy.vacancytracker.service;

import com.github.kovalenkodmitriy.vacancytracker.model.FilterSettings;
import com.github.kovalenkodmitriy.vacancytracker.model.Region;
import com.github.kovalenkodmitriy.vacancytracker.model.Vacancy;

import java.util.List;

public interface VacancyProvider {
    List<Vacancy> searchVacancies(FilterSettings filter);
    List<Region> fetchRegions();
    String getProviderName();
}