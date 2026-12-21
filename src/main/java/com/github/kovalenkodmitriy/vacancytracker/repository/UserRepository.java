package com.github.kovalenkodmitriy.vacancytracker.repository;

import com.github.kovalenkodmitriy.vacancytracker.model.BotUser;

import java.util.List;
import java.util.Optional;

public interface UserRepository {
    Optional<BotUser> findById(Long id);
    boolean exists(Long id);
    void save(BotUser user);
    void delete(Long id);
    List<BotUser> findAll();
}