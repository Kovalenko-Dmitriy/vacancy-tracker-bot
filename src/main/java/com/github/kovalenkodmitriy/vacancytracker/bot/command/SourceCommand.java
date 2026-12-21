package com.github.kovalenkodmitriy.vacancytracker.bot.command;

import com.github.kovalenkodmitriy.vacancytracker.bot.dto.IncomingMessage;
import com.github.kovalenkodmitriy.vacancytracker.bot.keyboard.KeyboardFactory;
import com.github.kovalenkodmitriy.vacancytracker.model.BotUser;
import com.github.kovalenkodmitriy.vacancytracker.model.FilterSettings;
import com.github.kovalenkodmitriy.vacancytracker.repository.VacancyHistoryRepository;
import com.github.kovalenkodmitriy.vacancytracker.service.UserService;
import com.github.kovalenkodmitriy.vacancytracker.service.VacancyProvider;
import org.telegram.telegrambots.meta.api.methods.botapimethods.BotApiMethod;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;

import java.io.Serializable;
import java.util.Map;

public class SourceCommand implements BotCommand {
    private final UserService userService;
    private final Map<String, VacancyProvider> providers;
    private final VacancyHistoryRepository historyRepository;

    public SourceCommand(UserService userService,
                         Map<String, VacancyProvider> providers,
                         VacancyHistoryRepository historyRepository) {
        this.userService = userService;
        this.providers = providers;
        this.historyRepository = historyRepository;
    }

    @Override
    public boolean supports(IncomingMessage message) {
        String c = message.command();
        return "/source".equals(c) || "/source_set".equals(c);
    }

    @Override
    public BotApiMethod<? extends Serializable> execute(IncomingMessage message) {
        String cmd = message.command();

        if ("/source".equals(cmd)) {
            BotUser user = userService.getOrCreate(message.userId(), message.chatId());
            String text = "Выберите источник вакансий. Текущий: " + user.preferredProvider();
            if (!providers.containsKey("superjob")) {
                text += "\nSuperJob недоступен: не задан SUPERJOB_API_KEY.";
            }
            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text(text)
                    .replyMarkup(KeyboardFactory.sourceMenu(providers.keySet(), user.preferredProvider()))
                    .build();
        }

        if ("/source_set".equals(cmd)) {
            if (message.args().length == 0) {
                return SendMessage.builder()
                        .chatId(message.chatId())
                        .text("Укажите источник: trudvsem или superjob.")
                        .build();
            }
            String providerName = message.args()[0].toLowerCase();
            if (!providers.containsKey(providerName)) {
                return SendMessage.builder()
                        .chatId(message.chatId())
                        .text("Источник \"" + providerName + "\" недоступен.")
                        .build();
            }

            BotUser user = userService.getOrCreate(message.userId(), message.chatId());
            FilterSettings old = user.filters();
            FilterSettings resetRegion = new FilterSettings(null, null,
                    old.minExperience(), old.minSalary(), old.keyword());
            userService.updateFilters(message.userId(), resetRegion);
            user = userService.updatePreferredProvider(message.userId(), providerName);
            historyRepository.delete(message.userId());

            return SendMessage.builder()
                    .chatId(message.chatId())
                    .text("Источник вакансий изменён на " + providerName +
                            ". Регион сброшен, история поиска очищена.")
                    .replyMarkup(KeyboardFactory.mainMenu(user))
                    .build();
        }
        return null;
    }
}