package mi.tiktokmi;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * TikTok W: Kyrgyz, and the choice of the mod's language.
 *
 * The mod's words are written in Russian first (Text.pick, Local.of), so the
 * Kyrgyz is looked up by that Russian. A line nobody has translated yet stays
 * Russian, which a Kyrgyz reader understands, so nothing is ever blank.
 *
 * Text reads this in its static initialiser, very early, so this class leans
 * on nothing but the JDK: the setting is read by reflection (the same
 * ActivityThread.currentApplication route Margy uses) and any failure means
 * "auto", the phone's own language.
 */
final class KyText {

    private KyText() {}

    /** Preference key: "auto", "ru", "ky" or "en". */
    static final String KEY = "w_language";
    static final String AUTO = "auto", RU = "ru", KY = "ky", EN = "en";
    static final String[] CHOICES = {AUTO, RU, KY, EN};
    /** Margy.PREFS, written out so this class needs nothing of the mod's. */
    static final String PREFS = "tiktokmi";

    private static final Map<String, String> BOOK = new HashMap<String, String>();

    /** The language in force: the setting, else the phone's own. */
    static String chosen() {
        String set = stored();
        if (RU.equals(set) || KY.equals(set) || EN.equals(set)) return set;
        return fromLocale(phone());
    }

    /** auto: ky -> Kyrgyz, ru/be -> Russian, uk -> Ukrainian (kept), else English. */
    static String fromLocale(String language) {
        if ("ky".equals(language)) return KY;
        if ("ru".equals(language) || "be".equals(language)) return RU;
        if ("uk".equals(language)) return "uk";
        return EN;
    }

    static String stored() {
        try {
            Object prefs = prefs(application());
            if (prefs == null) return AUTO;
            Object value = prefs.getClass().getMethod("getString", String.class, String.class)
                    .invoke(prefs, KEY, AUTO);
            return value instanceof String ? (String) value : AUTO;
        } catch (Throwable ignored) {
            return AUTO;
        }
    }

    /** Saved now, used from the next start (the words are read once). */
    static void store(Object context, String value) {
        try {
            Object prefs = prefs(context != null ? context : application());
            if (prefs == null) return;
            Object editor = prefs.getClass().getMethod("edit").invoke(prefs);
            editor = editor.getClass().getMethod("putString", String.class, String.class).invoke(editor, KEY, value);
            editor.getClass().getMethod("apply").invoke(editor);
        } catch (Throwable ignored) { }
    }

    private static Object application() {
        try {
            return Class.forName("android.app.ActivityThread").getMethod("currentApplication").invoke(null);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Object prefs(Object context) {
        if (context == null) return null;
        try {
            return context.getClass().getMethod("getSharedPreferences", String.class, int.class)
                    .invoke(context, PREFS, 0);   // Context.MODE_PRIVATE
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String phone() {
        try { return Locale.getDefault().getLanguage(); } catch (Throwable ignored) { return "en"; }
    }

    /** Kyrgyz for this Russian line, or the Russian itself (fallback). */
    static String of(String russian) {
        if (russian == null) return null;
        String said = BOOK.get(russian);
        return said == null ? russian : said;
    }

    static boolean has(String russian) {
        return BOOK.containsKey(russian);
    }

    private static void add(String russian, String kyrgyz) {
        BOOK.put(russian, kyrgyz);
    }

    static {
        // the mod itself
        add("Содержит код TikTok Mi (dkramochka) и MargyT (narezany), GPL-3.0 с доп. условиями · изменено, не их авторами",
                "TikTok Mi (dkramochka) жана MargyT (narezany) кодун камтыйт, GPL-3.0 кошумча шарттар менен · өзгөртүлгөн, алардын авторлору эмес");
        add("Настройки TikTok W", "TikTok W жөндөөлөрү");
        add("Язык мода", "Моддун тили");
        add("Авто", "Авто");
        add("Как в телефоне", "Телефондогудай");
        add("Нужен перезапуск TikTok", "TikTok'ту кайра иштетүү керек");
        add("Исходники TikTok W", "TikTok W булак коду");
        add("Удерживайте «Отправить» на видео, чтобы открыть действия TikTok W.",
                "TikTok W аракеттерин ачуу үчүн видеодогу «Жөнөтүү» баскычын басып туруңуз.");
        add("Обновление TikTok W", "TikTok W жаңыртуусу");

        // TikTok W features
        add("Функции TikTok W", "TikTok W функциялары");
        add("История просмотров", "Көрүү тарыхы");
        add("Не записывать историю", "Тарыхты жазбоо");
        add("Открыть историю", "Тарыхты ачуу");
        add("Поиск по истории", "Тарыхтан издөө");
        add("История пуста", "Тарых бош");
        add("Очистить историю", "Тарыхты тазалоо");
        add("Сегодня", "Бүгүн");
        add("За 7 дней", "Акыркы 7 күн");
        add("Всё время", "Бардык убакыт");
        add("Статистика просмотра", "Көрүү статистикасы");
        add("Сегодня: %d видео, %d мин", "Бүгүн: %d видео, %d мүн");
        add("Фильтр ленты по словам", "Түрмөктү сөздөр боюнча чыпкалоо");
        add("Скрывать комментарии со словами", "Сөздөрү бар комментарийлерди жашыруу");
        add("Слова (через запятую или с новой строки)", "Сөздөр (үтүр же жаңы сап менен)");
        add("Изменить слова", "Сөздөрдү өзгөртүү");
        add("Перевод", "Котормо");
        add("Автоперевод", "Автокотормо");
        add("Переводить на", "Которуу тили");
        add("Очистить кэш переводов", "Котормо кэшин тазалоо");
        add("Блокировка PIN-кодом", "PIN-код менен кулпулоо");
        add("PIN (от 4 цифр)", "PIN (4 сандан кем эмес)");
        add("Неверный PIN", "PIN туура эмес");
        add("Открыть профиль по ID", "Профилди ID боюнча ачуу");
        add("Недавние профили", "Акыркы профилдер");
        add("Центр резервных копий", "Камдык көчүрмө борбору");
        add("Экспорт в буфер обмена", "Алмашуу буферине экспорттоо");
        add("Импорт из буфера обмена", "Алмашуу буферинен импорттоо");
        add("Сбросить настройки TikTok W", "TikTok W жөндөөлөрүн баштапкы абалга келтирүү");
        add("Готово", "Даяр");

        // section headings
        add("Скачивание", "Жүктөп алуу");
        add("Просмотр", "Көрүү");
        add("История и статистика", "Тарых жана статистика");
        add("Комментарии и перевод", "Комментарийлер жана котормо");
        add("Приватность", "Купуялык");
        add("Интерфейс", "Интерфейс");
        add("Данные", "Маалыматтар");
        add("О моде", "Мод жөнүндө");
        add("Ссылки", "Шилтемелер");
        add("Обновления", "Жаңыртуулар");
        add("Диагностика", "Диагностика");
        add("Уведомления", "Билдирмелер");
        add("Оформление", "Көрүнүш");

        // common words
        add("Назад", "Артка");
        add("Сохранить", "Сактоо");
        add("Отмена", "Жокко чыгаруу");
        add("Удалить", "Өчүрүү");
        add("Готово", "Даяр");
        add("Поиск", "Издөө");
        add("Ничего не найдено", "Эч нерсе табылган жок");
        add("Пока пусто", "Азырынча бош");
        add("Включено", "Күйгүзүлгөн");
        add("Выключено", "Өчүрүлгөн");
        add("Скачать видео", "Видеону жүктөп алуу");
        add("Скачать аудио", "Аудиону жүктөп алуу");
        add("Скачать фото", "Сүрөттү жүктөп алуу");
        add("Сохранить кадр", "Кадрды сактоо");
        add("Загрузка", "Жүктөлүүдө");
        add("Действия видео", "Видео аракеттери");
        add("Откройте видео в ленте", "Түрмөктөгү видеону ачыңыз");
        add("Автор ограничил скачивание", "Автор жүктөп алууну чектеген");
        add("Не удалось сохранить файл. Подробности в диагностике", "Файлды сактоо мүмкүн болгон жок. Чоо-жайы диагностикада");
        add("Фильтр хештегов", "Хештег чыпкасы");
        add("Добавить хештег", "Хештег кошуу");
        add("Частота кадров", "Кадр жыштыгы");
        add("Друзья", "Достор");
        add("Вид профиля", "Профилдин көрүнүшү");
        add("Обычный", "Кадимки");
        add("Компактный", "Компакттуу");
        add("Расширенный", "Кеңейтилген");
        add("Ссылки без слежки", "Көзөмөлсүз шилтемелер");
        add("Отчёты о сбоях", "Бузулуу отчёттору");
        add("Фильтр ленты по словам", "Түрмөктү сөздөр боюнча чыпкалоо");
        add("Слова, которые нужно скрыть", "Жашыруу керек болгон сөздөр");
    }
}
