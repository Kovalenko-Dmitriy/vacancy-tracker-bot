package com.github.kovalenkodmitriy.vacancytracker.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import com.github.kovalenkodmitriy.vacancytracker.exception.VacancyApiException;
import com.github.kovalenkodmitriy.vacancytracker.model.FilterSettings;
import com.github.kovalenkodmitriy.vacancytracker.model.Region;
import com.github.kovalenkodmitriy.vacancytracker.model.Vacancy;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

public class TrudvsemProvider implements VacancyProvider {
    private static final String BASE_URL = "https://opendata.trudvsem.ru/api/v1";
    private static final String REGIONS_URL = "https://opendata.trudvsem.ru/json/regions.json";
    private static final String USER_AGENT = "VacancyTrackerBot/1.0 (https://github.com/Kovalenko-Dmitriy; educational project)";
    private static final int MAX_ATTEMPTS = 3;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build();

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public String getProviderName() {
        return "trudvsem";
    }

    @Override
    public List<Vacancy> searchVacancies(FilterSettings filter) {
        List<Vacancy> result = new ArrayList<>();
        int offset = 0;
        final int limit = 50;
        final int maxPages = 5;
        int page = 0;
        int total = Integer.MAX_VALUE;

        while (page < maxPages && offset < total) {
            String path = "/vacancies";
            if (filter.regionCode() != null) {
                path += "/region/" + filter.regionCode();
            }
            HttpUrl.Builder urlBuilder = Objects.requireNonNull(
                    HttpUrl.parse(BASE_URL + path)
            ).newBuilder();

            urlBuilder.addQueryParameter("limit", String.valueOf(limit));
            urlBuilder.addQueryParameter("offset", String.valueOf(offset));
            if (filter.keyword() != null && !filter.keyword().isBlank()) {
                urlBuilder.addQueryParameter("text", filter.keyword().trim());
            }

            Request request = new Request.Builder()
                    .url(urlBuilder.build())
                    .header("User-Agent", USER_AGENT)
                    .build();

            String body;
            try {
                body = executeWithRetry(request, "Ошибка запроса вакансий trudvsem");
            } catch (VacancyApiException e) {
                if (offset == 0) {
                    // Первая страница не загрузилась — это реальная ошибка, пробрасываем
                    throw e;
                }
                System.err.println("Не удалось загрузить страницу offset=" + offset
                        + ": " + e.getMessage());
                break;
            }

            JsonNode root = readJson(body);
            total = root.path("meta").path("total").asInt(Integer.MAX_VALUE);
            JsonNode vacancies = root.path("results").path("vacancies");
            if (!vacancies.isArray()) break;

            for (JsonNode item : vacancies) {
                JsonNode v = item.path("vacancy");
                Vacancy vacancy = parseVacancy(v);
                if (matchesLocalFilters(vacancy, filter)) {
                    result.add(vacancy);
                }
            }

            offset += limit;
            page++;
            if (vacancies.size() < limit) break;
        }
        return result;
    }

    @Override
    public List<Region> fetchRegions() {
        Request request = new Request.Builder()
                .url(REGIONS_URL)
                .header("User-Agent", USER_AGENT)
                .build();

        // 👇 Тот же вспомогательный метод с ретраями
        String body = executeWithRetry(request, "Ошибка получения регионов trudvsem");
        JsonNode root = readJson(body);

        List<Region> regions = new ArrayList<>();
        JsonNode arrayNode = root.isArray() ? root : root.path("regions");
        if (arrayNode.isArray()) {
            for (JsonNode r : arrayNode) {
                String code = firstNonBlank(
                        r.path("region_code").asText(null),
                        r.path("code").asText(null),
                        r.path("id").asText(null)
                );
                String name = firstNonBlank(
                        r.path("name").asText(null),
                        r.path("region_name").asText(null),
                        r.path("title").asText(null)
                );
                if (code != null && name != null) {
                    regions.add(new Region(code, name));
                }
            }
        }
        return regions;
    }

    /**
     * Выполняет HTTP-запрос с ретраями (до 3 попыток).
     * Возвращает тело ответа как строку.
     */
    private String executeWithRetry(Request request, String errorMessage) {
        final int maxAttempts = 3;
        IOException lastError = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try (Response response = httpClient.newCall(request).execute()) {
                int code = response.code();
                String body = response.body() != null ? response.body().string() : "";

                if (response.isSuccessful()) {
                    return body;
                }

                System.err.println("trudvsem HTTP " + code + ", попытка " + attempt
                        + ", url=" + request.url());
                System.err.println("trudvsem body: " + body);

                // 500, 502, 503, 504 — считаем временной ошибкой сервера
                if (code >= 500 && attempt < maxAttempts) {
                    try {
                        Thread.sleep(1000L * attempt);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new VacancyApiException(errorMessage, ie);
                    }
                    continue;
                }

                throw new VacancyApiException(errorMessage + ": HTTP " + code + ", body=" + body);
            } catch (IOException e) {
                lastError = e;
                if (attempt < maxAttempts) {
                    try {
                        Thread.sleep(1000L * attempt);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new VacancyApiException(errorMessage, ie);
                    }
                }
            }
        }

        throw new VacancyApiException(errorMessage, lastError);
    }

    private JsonNode readJson(String body) {
        try {
            return mapper.readTree(body);
        } catch (IOException e) {
            throw new VacancyApiException("Некорректный JSON от trudvsem", e);
        }
    }

     Vacancy parseVacancy(JsonNode v) {
        String id = v.path("id").asText();
        String name = v.path("job-name").asText("");
        String company = v.path("company").path("name").asText("");
        Integer salaryFrom = v.path("salary_min").isNumber() ? v.path("salary_min").asInt() : null;
        Integer salaryTo = v.path("salary_max").isNumber() ? v.path("salary_max").asInt() : null;
        Integer experience = v.path("requirement").path("experience").isNumber()
                ? v.path("requirement").path("experience").asInt() : null;
        String url = v.path("vac_url").asText("");
        String dateStr = v.path("creation-date").asText("");
        LocalDate publishedAt = dateStr.length() >= 10 ? LocalDate.parse(dateStr.substring(0, 10)) : null;

        return new Vacancy(id, name, company, salaryFrom, salaryTo, experience, url, publishedAt);
    }

    private boolean matchesLocalFilters(Vacancy v, FilterSettings filter) {
        if (filter.minExperience() != null && v.experience() != null
                && v.experience() < filter.minExperience()) {
            return false;
        }
        if (filter.minSalary() != null) {
            Integer maxSalary = v.salaryTo() != null ? v.salaryTo() : v.salaryFrom();
            if (maxSalary == null || maxSalary < filter.minSalary()) {
                return false;
            }
        }
        return true;
    }

    private String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v;
        }
        return null;
    }
}