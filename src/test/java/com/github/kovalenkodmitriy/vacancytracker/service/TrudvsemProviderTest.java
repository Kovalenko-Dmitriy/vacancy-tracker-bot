package com.github.kovalenkodmitriy.vacancytracker.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.kovalenkodmitriy.vacancytracker.model.Vacancy;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class TrudvsemProviderTest {

    private final TrudvsemProvider provider = new TrudvsemProvider();
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void parsesVacancyFromJson() throws Exception {
        String json = """
                {
                  "vacancy": {
                    "id": "5a85bb08-f1df-11f0-ba7d-9959eb3311ba",
                    "job-name": "Java-разработчик",
                    "company": {"name": "ООО БИЗНЕС-ИННОВАЦИИ"},
                    "salary_min": 55000,
                    "salary_max": 110000,
                    "requirement": {"experience": 3},
                    "vac_url": "https://trudvsem.ru/vacancy/card/1137608000881/5a85bb08-f1df-11f0-ba7d-9959eb3311ba",
                    "creation-date": "2026-01-15"
                  }
                }
                """;
        JsonNode root = mapper.readTree(json);
        Vacancy v = provider.parseVacancy(root.path("vacancy"));

        assertThat(v.id()).isEqualTo("5a85bb08-f1df-11f0-ba7d-9959eb3311ba");
        assertThat(v.name()).isEqualTo("Java-разработчик");
        assertThat(v.company()).isEqualTo("ООО БИЗНЕС-ИННОВАЦИИ");
        assertThat(v.salaryFrom()).isEqualTo(55000);
        assertThat(v.salaryTo()).isEqualTo(110000);
        assertThat(v.experience()).isEqualTo(3);
        assertThat(v.url()).startsWith("https://trudvsem.ru/");
        assertThat(v.publishedAt()).isEqualTo(LocalDate.of(2026, 1, 15));
    }
}