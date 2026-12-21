package com.github.kovalenkodmitriy.vacancytracker.repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public abstract class AbstractJsonRepository {

    protected final ObjectMapper mapper;

    protected AbstractJsonRepository() {
        this.mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    protected void ensureDirectory(Path dir) {
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            throw new RuntimeException("Не удалось создать директорию: " + dir, e);
        }
    }

    protected <T> T read(Path path, Class<T> clazz) {
        try {
            return mapper.readValue(path.toFile(), clazz);
        } catch (IOException e) {
            throw new RuntimeException("Ошибка чтения JSON: " + path, e);
        }
    }

    protected <T> T read(Path path, TypeReference<T> typeRef) {
        try {
            return mapper.readValue(path.toFile(), typeRef);
        } catch (IOException e) {
            throw new RuntimeException("Ошибка чтения JSON: " + path, e);
        }
    }

    protected void write(Path path, Object value) {
        try {
            if (path.getParent() != null) {
                ensureDirectory(path.getParent());
            }
            mapper.writerWithDefaultPrettyPrinter().writeValue(path.toFile(), value);
        } catch (IOException e) {
            throw new RuntimeException("Ошибка записи JSON: " + path, e);
        }
    }

    protected void deleteIfExists(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException e) {
            throw new RuntimeException("Ошибка удаления файла: " + path, e);
        }
    }
}