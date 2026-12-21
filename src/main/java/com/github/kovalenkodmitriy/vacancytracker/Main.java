package com.github.kovalenkodmitriy.vacancytracker;

import com.github.kovalenkodmitriy.vacancytracker.bot.CommandDispatcher;
import com.github.kovalenkodmitriy.vacancytracker.bot.VacancyTrackerBot;
import com.github.kovalenkodmitriy.vacancytracker.bot.command.*;
import com.github.kovalenkodmitriy.vacancytracker.config.Config;
import com.github.kovalenkodmitriy.vacancytracker.config.ConfigReaderEnvironment;
import com.github.kovalenkodmitriy.vacancytracker.model.BotUser;
import com.github.kovalenkodmitriy.vacancytracker.repository.JsonUserRepository;
import com.github.kovalenkodmitriy.vacancytracker.repository.JsonVacancyHistoryRepository;
import com.github.kovalenkodmitriy.vacancytracker.repository.UserRepository;
import com.github.kovalenkodmitriy.vacancytracker.repository.VacancyHistoryRepository;
import com.github.kovalenkodmitriy.vacancytracker.service.*;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Main {
    public static void main(String[] args) throws Exception {
        Config config = new ConfigReaderEnvironment().read();
        TelegramClient client = new OkHttpTelegramClient(config.botToken());

        Path userDir = Path.of("data/users");
        Path historyDir = Path.of("data/history");
        UserRepository userRepository = new JsonUserRepository(userDir);
        VacancyHistoryRepository historyRepository = new JsonVacancyHistoryRepository(historyDir);

        Map<String, VacancyProvider> providers = new HashMap<>();
        providers.put("trudvsem", new TrudvsemProvider());
        if (System.getenv("SUPERJOB_API_KEY") != null && !System.getenv("SUPERJOB_API_KEY").isBlank()) {
            providers.put("superjob", new SuperJobProvider());
        } else {
            System.out.println("SUPERJOB_API_KEY не задан — SuperJob недоступен");
        }

        VacancyService vacancyService = new VacancyService(providers, historyRepository);
        RegionService regionService = new RegionService(providers);
        UserService userService = new UserServiceImpl(userRepository, historyRepository);
        NotificationService notificationService = new NotificationService(client, vacancyService);
        SchedulerService schedulerService = new SchedulerService();

        List<BotCommand> commands = List.of(
                new StartCommand(userService),
                new MenuCommand(userService),
                new SourceCommand(userService, providers, historyRepository),
                new RegionCommand(userService, regionService),
                new ExperienceCommand(userService),
                new SalaryCommand(userService),
                new NotifyCommand(userService),
                new TimezoneCommand(userService),
                new KeywordCommand(userService, regionService),
                new ReadyCommand(userService, schedulerService, notificationService),
                new StopCommand(userService, schedulerService),
                new VacPageCommand(notificationService)
        );
        CommandDispatcher dispatcher = new CommandDispatcher(commands);
        VacancyTrackerBot bot = new VacancyTrackerBot(client, dispatcher);

        try (var app = new TelegramBotsLongPollingApplication()) {
            app.registerBot(config.botToken(), bot);
            System.out.println("VacancyTrackerBot is running!");

            for (BotUser user : userRepository.findAll()) {
                if (user.notificationSettings() != null) {
                    schedulerService.scheduleDaily(user, notificationService::sendNotifications);
                }
            }

            Thread.currentThread().join();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}