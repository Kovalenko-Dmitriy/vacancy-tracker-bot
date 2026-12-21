package com.github.kovalenkodmitriy.vacancytracker.bot.keyboard;

import com.github.kovalenkodmitriy.vacancytracker.model.BotUser;
import com.github.kovalenkodmitriy.vacancytracker.model.Region;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardRow;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class KeyboardFactory {
    private KeyboardFactory() {}

    private static InlineKeyboardButton btn(String text, String data) {
        return InlineKeyboardButton.builder().text(text).callbackData(data).build();
    }

    private static InlineKeyboardMarkup markup(List<InlineKeyboardRow> rows) {
        return InlineKeyboardMarkup.builder().keyboard(rows).build();
    }

    private static String providerLabel(String provider) {
        return switch (provider == null ? "" : provider) {
            case "trudvsem" -> "Работа России";
            case "superjob" -> "SuperJob";
            default -> provider;
        };
    }

    public static InlineKeyboardMarkup mainMenu(BotUser user) {
        var f = user.filters();
        var n = user.notificationSettings();

        String region = f.regionCode() != null
                ? "Регион [" + (f.regionName() != null ? f.regionName() : f.regionCode()) + "]"
                : "Регион";
        String exp = f.minExperience() != null ? "Минимальный опыт [" + f.minExperience() + "]" : "Минимальный опыт";
        String sal = f.minSalary() != null ? "Минимальная зарплата [" + f.minSalary() + "]" : "Минимальная зарплата";
        String kw = (f.keyword() != null && !f.keyword().isBlank())
                ? "Слово для поиска [" + f.keyword() + "]" : "Слово для поиска";
        String notif = n != null
                ? String.format("Настроить уведомления [%02d:%02d]", n.hour(), n.minute())
                : "Настроить уведомления";
        String source = "Источник вакансий [" + providerLabel(user.preferredProvider()) + "]";

        List<InlineKeyboardRow> rows = List.of(
                new InlineKeyboardRow(List.of(btn(region, "/region"))),
                new InlineKeyboardRow(List.of(btn(exp, "/experience"))),
                new InlineKeyboardRow(List.of(btn(sal, "/salary"))),
                new InlineKeyboardRow(List.of(btn(kw, "/keyword"))),
                new InlineKeyboardRow(List.of(btn(notif, "/notify"))),
                new InlineKeyboardRow(List.of(btn(source, "/source"))),
                new InlineKeyboardRow(List.of(btn("Готово", "/ready")))
        );
        return markup(rows);
    }

    public static InlineKeyboardMarkup backToMenu() {
        return markup(List.of(new InlineKeyboardRow(List.of(btn("🏠 В меню", "/menu")))));
    }

    public static InlineKeyboardMarkup sourceMenu(Set<String> available, String current) {
        List<InlineKeyboardRow> rows = new ArrayList<>();
        for (String p : List.of("trudvsem", "superjob")) {
            if (available.contains(p)) {
                String label = providerLabel(p) + (p.equals(current) ? " ✅" : "");
                rows.add(new InlineKeyboardRow(List.of(btn(label, "/source_set " + p))));
            }
        }
        rows.add(new InlineKeyboardRow(List.of(btn("🏠 В меню", "/menu"))));
        return markup(rows);
    }

    public static InlineKeyboardMarkup regionsPage(List<Region> all, int page) {
        final int pageSize = 10;
        int from = page * pageSize;
        int to = Math.min(from + pageSize, all.size());
        List<InlineKeyboardRow> rows = new ArrayList<>();
        for (int i = from; i < to; i++) {
            Region r = all.get(i);
            rows.add(new InlineKeyboardRow(List.of(
                    btn(r.name(), "/region_set " + r.code())
            )));
        }
        List<InlineKeyboardButton> nav = new ArrayList<>();
        if (page > 0) nav.add(btn("Предыдущие 10", "/region_page " + (page - 1)));
        if (to < all.size()) nav.add(btn("Следующие 10", "/region_page " + (page + 1)));
        if (!nav.isEmpty()) rows.add(new InlineKeyboardRow(nav));
        rows.add(new InlineKeyboardRow(List.of(btn("🏠 В меню", "/menu"))));
        return markup(rows);
    }

    public static InlineKeyboardMarkup experienceMenu() {
        List<InlineKeyboardRow> rows = List.of(
                new InlineKeyboardRow(List.of(btn("Не учитывать", "/exp_set none"))),
                new InlineKeyboardRow(List.of(btn("0 Без опыта", "/exp_set 0"))),
                new InlineKeyboardRow(List.of(btn("1 От года", "/exp_set 1"))),
                new InlineKeyboardRow(List.of(btn("3 От трех лет", "/exp_set 3"))),
                new InlineKeyboardRow(List.of(btn("5 От пяти лет", "/exp_set 5"))),
                new InlineKeyboardRow(List.of(btn("🏠 В меню", "/menu")))
        );
        return markup(rows);
    }

    public static InlineKeyboardMarkup salaryMenu() {
        List<InlineKeyboardRow> rows = List.of(
                new InlineKeyboardRow(List.of(btn("Не учитывать", "/sal_set none"))),
                new InlineKeyboardRow(List.of(btn("25000 От 25 тыс. руб", "/sal_set 25000"))),
                new InlineKeyboardRow(List.of(btn("50000 От 50 тыс. руб", "/sal_set 50000"))),
                new InlineKeyboardRow(List.of(btn("100000 От 100 тыс. руб", "/sal_set 100000"))),
                new InlineKeyboardRow(List.of(btn("200000 От 200 тыс. руб", "/sal_set 200000"))),
                new InlineKeyboardRow(List.of(btn("🏠 В меню", "/menu")))
        );
        return markup(rows);
    }

    public static InlineKeyboardMarkup keywordMenu() {
        List<InlineKeyboardRow> rows = List.of(
                new InlineKeyboardRow(List.of(
                        btn("Java", "/kw_set Java"),
                        btn("Java-разработчик", "/kw_set Java-разработчик")
                )),
                new InlineKeyboardRow(List.of(
                        btn("Разработчик", "/kw_set Разработчик"),
                        btn("Программист", "/kw_set Программист")
                )),
                new InlineKeyboardRow(List.of(
                        btn("Инженер-программист", "/kw_set Инженер-программист"),
                        btn("Тестировщик", "/kw_set Тестировщик")
                )),
                new InlineKeyboardRow(List.of(
                        btn("Аналитик", "/kw_set Аналитик"),
                        btn("DevOps", "/kw_set DevOps")
                )),
                new InlineKeyboardRow(List.of(
                        btn("Техподдержка", "/kw_set Техподдержка"),
                        btn("Стажер", "/kw_set Стажер")
                )),
                new InlineKeyboardRow(List.of(
                        btn("Продавец-кассир", "/kw_set Продавец-кассир"),
                        btn("Водитель", "/kw_set Водитель")
                )),
                new InlineKeyboardRow(List.of(
                        btn("Медработник", "/kw_set Медработник"),
                        btn("Учитель", "/kw_set Учитель")
                )),
                new InlineKeyboardRow(List.of(
                        btn("Бухгалтер", "/kw_set Бухгалтер"),
                        btn("Рабочий", "/kw_set Рабочий")
                )),
                new InlineKeyboardRow(List.of(
                        btn("Повар", "/kw_set Повар"),
                        btn("Кладовщик", "/kw_set Кладовщик")
                )),
                new InlineKeyboardRow(List.of(
                        btn("Оператор call-центра", "/kw_set Оператор call-центра"),
                        btn("Инженер", "/kw_set Инженер")
                )),
                new InlineKeyboardRow(List.of(btn("🏠 В меню", "/menu")))
        );
        return markup(rows);
    }

    public static InlineKeyboardMarkup notifyMenu() {
        List<InlineKeyboardRow> rows = List.of(
                new InlineKeyboardRow(List.of(btn("12:00", "/notify_set 12 0"))),
                new InlineKeyboardRow(List.of(btn("15:00", "/notify_set 15 0"))),
                new InlineKeyboardRow(List.of(btn("17:00", "/notify_set 17 0"))),
                new InlineKeyboardRow(List.of(btn("19:00", "/notify_set 19 0"))),
                new InlineKeyboardRow(List.of(btn("21:00", "/notify_set 21 0"))),
                new InlineKeyboardRow(List.of(btn("🏠 В меню", "/menu")))
        );
        return markup(rows);
    }

    public static InlineKeyboardMarkup stopConfirm() {
        return markup(List.of(
                new InlineKeyboardRow(List.of(
                        btn("Да", "/stop_yes"),
                        btn("Нет", "/stop_no")
                ))
        ));
    }

    public static InlineKeyboardMarkup vacancyPagination(int page, int totalPages) {
        List<InlineKeyboardButton> nav = new ArrayList<>();
        if (page > 0) nav.add(btn("Предыдущие 10", "/vac_page " + (page - 1)));
        if (page + 1 < totalPages) nav.add(btn("Следующие 10", "/vac_page " + (page + 1)));
        List<InlineKeyboardRow> rows = new ArrayList<>();
        if (!nav.isEmpty()) rows.add(new InlineKeyboardRow(nav));
        return markup(rows);
    }

    public static InlineKeyboardMarkup timezoneMenu() {
        List<InlineKeyboardRow> rows = List.of(
                new InlineKeyboardRow(List.of(
                        btn("Калининград (UTC+2)", "/tz_set 120"),
                        btn("Москва (UTC+3)", "/tz_set 180")
                )),
                new InlineKeyboardRow(List.of(
                        btn("Екатеринбург (UTC+5)", "/tz_set 300"),
                        btn("Новосибирск (UTC+7)", "/tz_set 420")
                )),
                new InlineKeyboardRow(List.of(
                        btn("Владивосток (UTC+10)", "/tz_set 600"),
                        btn("UTC (0)", "/tz_set 0")
                )),
                new InlineKeyboardRow(List.of(btn("🏠 В меню", "/menu")))
        );
        return markup(rows);
    }
}