package ru.sonsofpervouralsk.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import ru.sonsofpervouralsk.Balance;
import ru.sonsofpervouralsk.Net;

/** Всё, что клиент знает о своей игре. Обновляется пакетами с сервера. */
public final class ClientState {
    private ClientState() {}

    public static final Random RNG = new Random();

    public static int role = -1;
    public static boolean active;
    public static float drunk, pressure, ugar;
    public static float shownDrunk, shownPressure, shownUgar;
    public static int smoke, zopka, sleep, vomit, gameOver, abilityCd, guitar, ready, total;

    // сообщение на экране
    public static String msgText = "";
    public static int msgTicks, msgMax, msgStyle;

    // строка песни
    public static String lyricText = "";
    public static int lyricTicks, lyricMax;

    // белочка
    public static int squirrelTicks;
    public static int squirrelNext = 120;
    public static float squirrelY;
    public static boolean squirrelRight;

    /** Клубы дыма на экране: {x 0..1, y 0..1, размер, возраст, жизнь, dx, dy, прозрачность}. */
    public static final List<float[]> puffs = new ArrayList<>();

    // пьяные "случайности"
    private static int hiccupTimer = 260;
    private static int stumbleTimer = 420;
    private static float hiccupKick;

    public static void reset() {
        role = -1;
        active = false;
        drunk = pressure = ugar = shownDrunk = shownPressure = shownUgar = 0;
        smoke = zopka = sleep = vomit = gameOver = abilityCd = guitar = ready = total = 0;
        msgTicks = 0;
        lyricTicks = 0;
        squirrelTicks = 0;
        puffs.clear();
        Fps.restore(Minecraft.getInstance());
    }

    public static void apply(Net.StatePayload p) {
        // Зопку только что выкурили: большое облако дыма на весь экран.
        if (p.zopka() > zopka + 100) {
            spawnBigSmoke();
        }
        role = p.role();
        active = p.active();
        drunk = p.drunk();
        pressure = p.pressure();
        ugar = p.ugar();
        smoke = p.smoke();
        zopka = p.zopka();
        sleep = p.sleep();
        vomit = p.vomit();
        gameOver = p.gameOver();
        abilityCd = p.abilityCd();
        guitar = p.guitar();
        ready = p.ready();
        total = p.total();
    }

    public static void showMessage(Net.MessagePayload m) {
        msgText = m.text();
        msgTicks = m.ticks();
        msgMax = m.ticks();
        msgStyle = m.style();
    }

    public static void showLyric(Net.LyricPayload l) {
        lyricText = l.text();
        lyricTicks = l.ticks();
        lyricMax = l.ticks();
    }

    private static void spawnBigSmoke() {
        for (int i = 0; i < 26; i++) {
            puffs.add(new float[] {
                    RNG.nextFloat(), 0.3f + RNG.nextFloat() * 0.9f, 110f + RNG.nextFloat() * 130f, 0f,
                    110f + RNG.nextInt(90), (RNG.nextFloat() - 0.5f) * 0.0025f, -0.0012f - RNG.nextFloat() * 0.0015f, 2.6f});
        }
    }

    /** Опьянение 0..1 с учётом сигарет. */
    public static float drunkI() {
        return Mth.clamp(shownDrunk * (smoke > 0 ? Balance.SMOKE_MULT : 1f) / 100f, 0f, 1f);
    }

    public static float heatI() {
        return Mth.clamp(shownPressure / 100f, 0f, 1f);
    }

    /** Сила эффекта зопки 0..1: быстро нарастает, в конце плавно гаснет. */
    public static float zopkaI() {
        if (zopka <= 0) return 0f;
        float rise = Mth.clamp((Balance.ZOPKA_TICKS - zopka) / 40f, 0f, 1f);
        float fade = Mth.clamp(zopka / 100f, 0f, 1f);
        return Math.min(rise, fade);
    }

    /** Множитель чувствительности мыши: пьяная голова "тяжёлая". */
    public static float turnFactor() {
        if (!active || sleep > 0 || gameOver > 0) return 1f;
        return 1f - 0.5f * Mth.clamp(drunkI() * 1.2f, 0f, 1f);
    }

    public static void tick(Minecraft mc) {
        shownDrunk += (drunk - shownDrunk) * 0.3f;
        shownPressure += (pressure - shownPressure) * 0.3f;
        shownUgar += (ugar - shownUgar) * 0.2f;
        if (msgTicks > 0) msgTicks--;
        if (lyricTicks > 0) lyricTicks--;

        // Зопка: частота кадров как у 30 fps, пока длится эффект.
        Fps.limit(mc, active && zopka > 0 && mc.player != null);

        if (!active || mc.player == null || mc.level == null) {
            puffs.clear();
            squirrelTicks = 0;
            return;
        }

        float di = drunkI();

        // белочка
        if (squirrelTicks > 0) {
            squirrelTicks--;
        } else if (di >= Balance.STAGE_VOMIT / 100f && sleep == 0) {
            if (--squirrelNext <= 0) {
                squirrelTicks = 90;
                squirrelRight = RNG.nextBoolean();
                squirrelY = 0.55f + RNG.nextFloat() * 0.3f;
                squirrelNext = 160 + RNG.nextInt(240);
            }
        }

        // дым на экране
        puffs.removeIf(pf -> {
            pf[3] += 1f;
            pf[0] += pf[5];
            pf[1] += pf[6];
            return pf[3] >= pf[4];
        });
        if (smoke > 0 && puffs.size() < 12 && RNG.nextFloat() < 0.18f) {
            puffs.add(new float[] {
                    0.15f + RNG.nextFloat() * 0.7f, 1.05f, 50f + RNG.nextFloat() * 70f, 0f,
                    80f + RNG.nextInt(60), (RNG.nextFloat() - 0.5f) * 0.002f, -0.003f - RNG.nextFloat() * 0.002f, 1f});
        }

        sway(mc, di);
    }

    /** Шатание: хоровод прицела, икота, спотыкания и шаги в стороны. */
    private static void sway(Minecraft mc, float di) {
        LocalPlayer p = mc.player;
        if (sleep > 0 || gameOver > 0 || mc.gui.screen() != null) return;
        float drunkSway = di < 0.15f ? 0f : di;
        float heatSway = Math.max(0f, (shownPressure - 50f) / 50f) * 0.7f;
        float k = Math.max(drunkSway, heatSway);
        if (k <= 0f) return;

        long t = mc.level.getGameTime();
        // медленный "хоровод" + хаотичные качания: экран плывёт и кружится
        float yaw = (float) (Math.sin(t * 0.11) * 0.9 + Math.sin(t * 0.043) * 1.6 + Math.cos(t * 0.021) * 1.2) * k * 0.45f;
        float pitch = (float) (Math.sin(t * 0.08) + 0.5 * Math.sin(t * 0.19) + 0.8 * Math.sin(t * 0.021)) * k * 0.28f;

        // икота: короткий рывок камеры вверх
        if (drunkSway > 0.45f) {
            if (--hiccupTimer <= 0) {
                hiccupKick = 4.5f;
                hiccupTimer = 200 + RNG.nextInt(260);
            }
        }
        if (hiccupKick > 0.05f) {
            pitch -= hiccupKick * 0.5f;
            hiccupKick *= 0.55f;
        }

        p.setYRot(p.getYRot() + yaw);
        p.setXRot(Mth.clamp(p.getXRot() + pitch, -90f, 90f));

        double side = (Math.sin(t * 0.1) + 0.6 * Math.sin(t * 0.27)) * 0.012 * k;
        double rad = Math.toRadians(p.getYRot());
        Vec3 push = new Vec3(-Math.cos(rad) * side, 0, -Math.sin(rad) * side);

        // спотыкание: резкий шаг в сторону и рывок головой
        if (drunkSway > 0.6f && p.onGround()) {
            if (--stumbleTimer <= 0) {
                double dir = RNG.nextBoolean() ? 1 : -1;
                push = push.add(-Math.cos(rad) * 0.22 * dir, 0, -Math.sin(rad) * 0.22 * dir);
                p.setYRot(p.getYRot() + (float) dir * 9f);
                stumbleTimer = 220 + RNG.nextInt(260);
            }
        }
        p.setDeltaMovement(p.getDeltaMovement().add(push));
    }
}
