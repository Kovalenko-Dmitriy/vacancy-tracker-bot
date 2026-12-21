package com.github.kovalenkodmitriy.vacancytracker.repository;

import com.fasterxml.jackson.core.type.TypeReference;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class JsonVacancyHistoryRepository extends AbstractJsonRepository implements VacancyHistoryRepository {

    private final Path baseDir;

    public JsonVacancyHistoryRepository(Path baseDir) {
        this.baseDir = baseDir;
    }

    private Path fileFor(Long userId) {
        return baseDir.resolve("history_" + userId + ".json");
    }

    @Override
    public Set<String> findSeenIds(Long userId) {
        Path file = fileFor(userId);
        if (!Files.exists(file)) {
            return Set.of();
        }
        List<String> list = read(file, new TypeReference<List<String>>() {});
        return new HashSet<>(list);
    }

    @Override
    public void addSeenIds(Long userId, Collection<String> ids) {
        Set<String> seen = new HashSet<>(findSeenIds(userId));
        seen.addAll(ids);
        write(fileFor(userId), new ArrayList<>(seen));
    }

    @Override
    public void delete(Long userId) {
        deleteIfExists(fileFor(userId));
    }
}