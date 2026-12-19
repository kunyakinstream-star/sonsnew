package ru.sonsofpervouralsk;

/** Все числа баланса в одном месте. Крутите на здоровье. */
public final class Balance {
    private Balance() {}

    // ---- Опьянение (шкала "Опьянение": 0..100) ----
    public static final float DRUNK_VODKA = 22f;      // Берёзка
    public static final float DRUNK_WINE = 15f;       // Мускат
    public static final float DRUNK_BEER = 8f;        // Наше Пиво
    public static final float DRUNK_CIGARETTE = 4f;
    public static final float DRUNK_DECAY_PER_SEC = 0.2f;
    public static final float DRUNK_WAKE = 35f;       // сколько остаётся после пробуждения

    public static final float STAGE_WOBBLE = 20f;     // начинает плыть экран
    public static final float STAGE_VOMIT = 60f;      // тошнит + белочка
    public static final float STAGE_SLEEPY = 80f;     // клонит в сон (экран темнеет)

    public static final int SLEEP_TICKS = 1800;       // 90 секунд
    public static final int SMOKE_TICKS = 1200;       // 60 секунд "дымного" усиления
    public static final float SMOKE_MULT = 1.35f;

    // ---- Зопка ----
    public static final int ZOPKA_TICKS = 500;        // ~25 секунд, эффект недолгий

    // ---- Жара (0..100) ----
    public static final double HEAT_RADIUS = 4.0;     // <= 4 блоков: растёт
    public static final double COOL_RADIUS = 5.0;     // >= 5 блоков: падает
    public static final float COOL_PER_SEC = 1.2f;
    /** Скорость роста жары (ед./сек) в точках 0/25/50/75/100. Полное заполнение ~ 6 минут. */
    private static final float[] HEAT_CURVE = {0.086f, 0.172f, 0.401f, 0.802f, 1.489f};

    /** Иван - самый устойчивый к жаре (-10%), Кранч - самый уязвимый (+10%). */
    public static final float IVAN_HEAT_MULT = 0.90f;
    public static final float KRANCH_HEAT_MULT = 1.10f;

    /** В воде жара падает быстро. */
    public static final float WATER_COOL_PER_SEC = 6.0f;

    /** Взрывная бутылочка воды на печку: жара растёт быстрее 20 секунд. */
    public static final int SPLASH_BOOST_TICKS = 400;
    public static final float SPLASH_BOOST_MULT = 3.0f;
    public static final double SPLASH_RADIUS = 3.0;

    public static float heatPerSecond(float heat) {
        float p = Math.max(0f, Math.min(100f, heat)) / 25f;
        int i = Math.min(3, (int) p);
        float t = p - i;
        return HEAT_CURVE[i] + (HEAT_CURVE[i + 1] - HEAT_CURVE[i]) * t;
    }

    // ---- Дрова ----
    public static final int FIREWOOD_BURN_TICKS = 1800;   // одно полено горит 90 секунд
    public static final int FIREWOOD_MAX_TICKS = 7200;    // больше 6 минут запаса в печь не набросать
    public static final int FIREWOOD_LOW_TICKS = 400;     // термометр мигает, когда дров меньше 20 с

    // ---- Термометр / температура печи ----
    public static final float STOVE_WARM_PER_TICK = 0.06f;   // ~ 80 с до полного нагрева
    public static final float STOVE_COOL_PER_TICK = 0.03f;   // ~ 160 с до полного остывания

    // ---- Угар (общая шкала, 0..100) ----
    public static final float UGAR_SWEET_LOW = 50f;       // игроки держат опьянение 50..80%
    public static final float UGAR_SWEET_HIGH = 80f;
    public static final float UGAR_HEAT_LIMIT = 80f;      // жара 80%+ тоже роняет угар
    public static final float UGAR_SWEET_PER_SEC = 0.045f; // очень медленно, за каждого игрока в "зоне"
    public static final float UGAR_DRAIN_PER_SEC = 0.40f;  // за каждого перебравшего / перегретого
    public static final float UGAR_DRAIN_MAX = 1.2f;
    public static final float UGAR_POEM = 12f;
    public static final float UGAR_GUITAR = 10f;
    public static final float UGAR_ZOPKA = 5f;
    public static final float UGAR_CRANCH = 6f;

    // ---- Способности ----
    public static final int POEM_COOLDOWN_TICKS = 6000;   // 5 минут
    public static final int GUITAR_COOLDOWN_TICKS = 6000; // 5 минут
    public static final int GOSHAN_PERIOD_TICKS = 2400;   // 2 минуты
    public static final int EMBER_PERIOD_SEC = 25;        // уголёк раз в N секунд с каждой горящей печи
    public static final int EMBERS_PER_PILE = 10;
    public static final int DOOM_TICKS = 60;              // 3 секунды на угольях

    public static final float CHIPS_PRESSURE = 15f;
    public static final float CHIPS_DRUNK = 10f;

    public static final int GAME_OVER_TICKS = 200;        // 10 секунд заморозки после погасшей печи
    public static final int FULL_PLAYERS_FOR_UNIQUE_ROLES = 4;
}
