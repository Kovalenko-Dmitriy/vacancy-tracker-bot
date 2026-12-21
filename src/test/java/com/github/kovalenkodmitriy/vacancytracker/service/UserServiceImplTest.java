package com.github.kovalenkodmitriy.vacancytracker.service;

import com.github.kovalenkodmitriy.vacancytracker.model.BotUser;
import com.github.kovalenkodmitriy.vacancytracker.model.FilterSettings;
import com.github.kovalenkodmitriy.vacancytracker.model.NotificationSettings;
import com.github.kovalenkodmitriy.vacancytracker.repository.UserRepository;
import com.github.kovalenkodmitriy.vacancytracker.repository.VacancyHistoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private VacancyHistoryRepository historyRepository;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    void existsDelegatesToRepository() {
        when(userRepository.exists(1L)).thenReturn(true);
        assertThat(userService.exists(1L)).isTrue();
    }

    @Test
    void getOrCreateCreatesNewUserWithDefaultProvider() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());
        BotUser user = userService.getOrCreate(1L, 2L);
        assertThat(user.userId()).isEqualTo(1L);
        assertThat(user.chatId()).isEqualTo(2L);
        assertThat(user.preferredProvider()).isEqualTo("trudvsem");
        verify(userRepository).save(any(BotUser.class));
    }

    @Test
    void updateFiltersSavesUpdatedUser() {
        BotUser existing = new BotUser(1L, 2L, 180, FilterSettings.empty(), null, "trudvsem");
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));

        FilterSettings newFilters = new FilterSettings("42", "Кемеровская область", 3, 80000, "Java");
        BotUser updated = userService.updateFilters(1L, newFilters);

        assertThat(updated.filters()).isEqualTo(newFilters);
        verify(userRepository).save(updated);
    }

    @Test
    void updateNotificationSettingsSavesUpdatedUser() {
        BotUser existing = new BotUser(1L, 2L, 180, FilterSettings.empty(), null, "trudvsem");
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));

        NotificationSettings ns = new NotificationSettings(9, 30);
        BotUser updated = userService.updateNotificationSettings(1L, ns);

        assertThat(updated.notificationSettings()).isEqualTo(ns);
        verify(userRepository).save(updated);
    }

    @Test
    void updatePreferredProviderSavesUpdatedUser() {
        BotUser existing = new BotUser(1L, 2L, 180, FilterSettings.empty(), null, "trudvsem");
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));

        BotUser updated = userService.updatePreferredProvider(1L, "superjob");

        assertThat(updated.preferredProvider()).isEqualTo("superjob");
        verify(userRepository).save(updated);
    }

    @Test
    void deleteUserDeletesFromBothRepositories() {
        userService.deleteUser(1L);
        verify(userRepository).delete(1L);
        verify(historyRepository).delete(1L);
    }
}