package com.github.kovalenkodmitriy.vacancytracker.repository;

import com.github.kovalenkodmitriy.vacancytracker.model.BotUser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public class JsonUserRepository extends AbstractJsonRepository implements UserRepository {

    private final Path baseDir;

    public JsonUserRepository(Path baseDir) {
        this.baseDir = baseDir;
    }

    private Path fileFor(Long id) {
        return baseDir.resolve("user_" + id + ".json");
    }

    @Override
    public Optional<BotUser> findById(Long id) {
        Path file = fileFor(id);
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        return Optional.of(read(file, BotUser.class));
    }

    @Override
    public boolean exists(Long id) {
        return Files.exists(fileFor(id));
    }

    @Override
    public void save(BotUser user) {
        write(fileFor(user.userId()), user);
    }

    @Override
    public void delete(Long id) {
        deleteIfExists(fileFor(id));
    }

    @Override
    public List<BotUser> findAll() {
        if (!Files.exists(baseDir)) {
            return List.of();
        }
        List<BotUser> users = new ArrayList<>();
        try (Stream<Path> stream = Files.list(baseDir)) {
            stream.filter(p -> p.getFileName().toString().startsWith("user_")
                            && p.getFileName().toString().endsWith(".json"))
                    .forEach(p -> users.add(read(p, BotUser.class)));
        } catch (IOException e) {
            throw new RuntimeException("Ошибка чтения списка пользователей", e);
        }
        return users;
    }
}