package com.github.kovalenkodmitriy.vacancytracker.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.kovalenkodmitriy.vacancytracker.exception.VacancyApiException;
import com.github.kovalenkodmitriy.vacancytracker.model.FilterSettings;
import com.github.kovalenkodmitriy.vacancytracker.model.Region;
import com.github.kovalenkodmitriy.vacancytracker.model.Vacancy;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

public class SuperJobProvider implements VacancyProvider {
    private static final String BASE_URL = "https://api.superjob.ru/2.0";
    private static final String USER_AGENT =
            "VacancyTrackerBot/1.0 (https://github.com/Kovalenko-Dmitriy; educational project)";
    private static final int MAX_ATTEMPTS = 3;

    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build();

    private final ObjectMapper mapper = new ObjectMapper();
    private final String apiKey;

    public SuperJobProvider() {
        this.apiKey = System.getenv("SUPERJOB_API_KEY");
        if (apiKey == null || apiKey.isBlank()) {
            throw new VacancyApiException("Не задана переменная окружения SUPERJOB_API_KEY");
        }
    }

    @Override
    public String getProviderName() {
        return "superjob";
    }

    @Override
    public List<Vacancy> searchVacancies(FilterSettings filter) {
        List<Vacancy> result = new ArrayList<>();
        int page = 0;
        final int count = 50;
        final int maxPages = 5;
        boolean more = true;

        while (page < maxPages && more) {
            HttpUrl.Builder urlBuilder = Objects.requireNonNull(
                    HttpUrl.parse(BASE_URL + "/vacancies/")
            ).newBuilder();

            urlBuilder.addQueryParameter("count", String.valueOf(count));
            urlBuilder.addQueryParameter("page", String.valueOf(page));

            if (filter.keyword() != null && !filter.keyword().isBlank()) {
                urlBuilder.addQueryParameter("keyword", filter.keyword().trim());
            }
            if (filter.regionCode() != null) {
                urlBuilder.addQueryParameter("town", filter.regionCode());
            }
            if (filter.minSalary() != null) {
                urlBuilder.addQueryParameter("payment_from", String.valueOf(filter.minSalary()));
            }

            Request request = new Request.Builder()
                    .url(urlBuilder.build())
                    .header("User-Agent", USER_AGENT)
                    .header("X-Api-App-Id", apiKey)
                    .build();

            String body = executeWithRetry(request, "Ошибка запроса вакансий SuperJob");
            JsonNode root = readJson(body);

            JsonNode objects = root.path("objects");
            if (!objects.isArray()) break;

            for (JsonNode item : objects) {
                Vacancy vacancy = parseVacancy(item);
                if (matchesLocalFilters(vacancy, filter)) {
                    result.add(vacancy);
                }
            }

            more = root.path("more").asBoolean(false);
            page++;
            if (objects.size() < count) break;
        }
        return result;
    }

    @Override
    public List<Region> fetchRegions() {
        HttpUrl.Builder urlBuilder = Objects.requireNonNull(
                HttpUrl.parse(BASE_URL + "/towns/")
        ).newBuilder();

        urlBuilder.addQueryParameter("id_country", "1");
        urlBuilder.addQueryParameter("count", "100");

        Request request = new Request.Builder()
                .url(urlBuilder.build())
                .header("User-Agent", USER_AGENT)
                .header("X-Api-App-Id", apiKey)
                .build();

        String body = executeWithRetry(request, "Ошибка получения регионов SuperJob");
        JsonNode root = readJson(body);
        JsonNode objects = root.path("objects");

        List<Region> regions = new ArrayList<>();
        if (objects.isArray()) {
            for (JsonNode r : objects) {
                String code = r.path("id").asText(null);
                String name = firstNonBlank(
                        r.path("title").asText(null),
                        r.path("title_eng").asText(null)
                );
                if (code != null && name != null) {
                    regions.add(new Region(code, name));
                }
            }
        }
        return regions;
    }

    private Vacancy parseVacancy(JsonNode v) {
        String id = v.path("id").asText();
        String name = firstNonBlank(
                v.path("profession").asText(null),
                v.path("title").asText(null)
        );
        String company = firstNonBlank(
                v.path("firm_name").asText(null),
                v.path("company").path("name").asText(null)
        );
        Integer salaryFrom = v.path("payment_from").isNumber() ? v.path("payment_from").asInt() : null;
        Integer salaryTo = v.path("payment_to").isNumber() ? v.path("payment_to").asInt() : null;
        Integer experience = mapExperience(v.path("experience"));
        String url = v.path("link").asText("");

        String dateStr = v.path("date_published").asText("");
        LocalDate publishedAt = null;
        if (dateStr != null && !dateStr.isBlank()) {
            try {
                long epochSeconds = Long.parseLong(dateStr);
                publishedAt = Instant.ofEpochSecond(epochSeconds)
                        .atZone(ZoneId.systemDefault())
                        .toLocalDate();
            } catch (NumberFormatException e) {
                if (dateStr.length() >= 10) {
                    publishedAt = LocalDate.parse(dateStr.substring(0, 10));
                }
            }
        }

        return new Vacancy(id, name, company, salaryFrom, salaryTo, experience, url, publishedAt);
    }

    private Integer mapExperience(JsonNode exp) {
        if (exp == null || exp.isMissingNode() || exp.isNull()) return null;
        int id = -1;
        if (exp.isObject()) {
            id = exp.path("id").asInt(-1);
        } else if (exp.isNumber()) {
            id = exp.asInt();
        }
        return switch (id) {
            case 1 -> 0;
            case 2 -> 1;
            case 3 -> 3;
            case 4 -> 5;
            default -> null;
        };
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

    private String executeWithRetry(Request request, String errorMessage) {
        IOException lastError = null;

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try (Response response = httpClient.newCall(request).execute()) {
                int code = response.code();
                String body = response.body() != null ? response.body().string() : "";

                if (response.isSuccessful()) {
                    return body;
                }

                System.err.println("superjob HTTP " + code + ", попытка " + attempt
                        + ", url=" + request.url());
                System.err.println("superjob body: " + body);

                if (code >= 500 && attempt < MAX_ATTEMPTS) {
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
                System.err.println("superjob IOException, попытка " + attempt
                        + ", url=" + request.url()
                        + ", error=" + e.getClass().getSimpleName() + ": " + e.getMessage());
                if (attempt < MAX_ATTEMPTS) {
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
            throw new VacancyApiException("Некорректный JSON от SuperJob", e);
        }
    }

    private String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v;
        }
        return null;
    }
}