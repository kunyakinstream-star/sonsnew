package ru.sonsofpervouralsk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import ru.sonsofpervouralsk.block.ThermometerBlock;
import ru.sonsofpervouralsk.item.ConsumableItem;

/**
 * Вся серверная логика игры: роли, шкалы, печка, дрова, термометр, угольки, гитара, Угар.
 * Состояние хранится в памяти (на время работы сервера).
 */
public final class GameManager {
    private static GameManager instance = new GameManager();

    public static GameManager get() {
        return instance;
    }

    public static void reset() {
        instance = new GameManager();
    }

    public static boolean isIvan(Player p) {
        PlayerState s = instance.states.get(p.getUUID());
        return s != null && s.role == Role.IVAN;
    }

    // ---------------------------------------------------------------- данные печей

    /** Всё, что мод знает о конкретной печке. */
    private static final class StoveInfo {
        /** Нагрев печки 0..100 (для термометра). */
        float temp;
        int last;
        /** Сколько тиков ещё горят закинутые дрова. */
        int forced;
        /** Сколько тиков ещё действует "поддали пару". */
        int boost;
    }

    private record Reading(boolean found, float temp, boolean lit, int forcedTicks, boolean alert) {}

    private record VBurn(boolean known, boolean lit, int progress) {}

    private record Fx(Holder<MobEffect> effect, String name, int seconds, int amp) {}

    private static final class Playback {
        final UUID player;
        int t;
        int idx;

        Playback(UUID player) {
            this.player = player;
        }
    }

    // ---------------------------------------------------------------- тексты и константы

    private static final String[] POEMS = {
            "Печка топится, не гаснет,\nНа душе тепло и ясно.\nПусть жара скорей отпустит -\nПусть в бане станет не так грустно!",
            "Мы сыны Первоуральска,\nНам и холод - не указка.\nВыпил, закусил, присел -\nИ жара вся улетела!",
            "Пар клубится, жар гуляет,\nЕгаш рифмы не стесняет.\nОстынь, друг, не кипятись -\nС нами в баньке веселись!"
    };
    private static final String[] BAN_FURNACE = {"Руки прочь!", "Не трогать печь Ивана!"};

    private static final SoundEvent GUITAR_SND = SoundEvent.createVariableRangeEvent(Net.mc("block.note_block.guitar"));
    private static final SoundEvent FIRECHARGE_SND = SoundEvent.createVariableRangeEvent(Net.mc("item.firecharge.use"));
    private static final SoundEvent EXTINGUISH_SND = SoundEvent.createVariableRangeEvent(Net.mc("block.fire.extinguish"));

    /** Блоки для "рвоты": зелёные, болотные и красные. */
    private static final BlockState[] VOMIT_BLOCKS = {
            Blocks.SLIME_BLOCK.defaultBlockState(),
            Blocks.MOSS_BLOCK.defaultBlockState(),
            Blocks.GREEN_TERRACOTTA.defaultBlockState(),
            Blocks.LIME_TERRACOTTA.defaultBlockState(),
            Blocks.MUD.defaultBlockState(),
            Blocks.NETHER_WART_BLOCK.defaultBlockState(),
            Blocks.RED_TERRACOTTA.defaultBlockState()
    };

    /** Случайные эффекты Кранского напитка. */
    private static final Fx[] CRANCH_FX = {
            new Fx(MobEffects.SPEED, "Скорость", 40, 1),
            new Fx(MobEffects.JUMP_BOOST, "Прыгучесть", 40, 2),
            new Fx(MobEffects.REGENERATION, "Регенерация", 12, 1),
            new Fx(MobEffects.NIGHT_VISION, "Ночное зрение", 60, 0),
            new Fx(MobEffects.GLOWING, "Свечение", 30, 0),
            new Fx(MobEffects.STRENGTH, "Сила", 40, 1),
            new Fx(MobEffects.SLOW_FALLING, "Лёгкость", 45, 0),
            new Fx(MobEffects.LEVITATION, "Левитация", 4, 0),
            new Fx(MobEffects.BLINDNESS, "Слепота", 6, 0),
            new Fx(MobEffects.HUNGER, "Голод", 20, 1),
            new Fx(MobEffects.WEAKNESS, "Слабость", 20, 0),
            new Fx(MobEffects.NAUSEA, "Тошнота", 10, 0),
            new Fx(MobEffects.FIRE_RESISTANCE, "Огнестойкость", 60, 0),
            new Fx(MobEffects.RESISTANCE, "Стойкость", 30, 0),
            new Fx(MobEffects.HASTE, "Спешка", 40, 1)
    };

    // ---------------------------------------------------------------- состояние

    private final Map<UUID, PlayerState> states = new HashMap<>();
    private final Set<StoveKey> litPrev = new HashSet<>();
    private final Map<StoveKey, Integer> emberTimers = new HashMap<>();
    private final Map<StoveKey, StoveInfo> stoves = new HashMap<>();
    private final Map<UUID, Integer> pendingWater = new HashMap<>();
    private final List<Playback> playbacks = new ArrayList<>();
    private final Random rng = new Random();

    private MinecraftServer server;
    private boolean active;
    private boolean roundStarted;
    private int gameOverTicks;
    private int tickCounter;

    /** Общая шкала Угар 0..100. */
    private float ugar;
    private boolean ugarFull;
    private UUID guitarHolder;
    private int guitarCd;

    public PlayerState state(Player p) {
        return states.computeIfAbsent(p.getUUID(), k -> new PlayerState());
    }

    // =====================================================================
    //  Игровой цикл
    // =====================================================================

    public void tick(MinecraftServer server) {
        this.server = server;
        tickCounter++;
        List<ServerPlayer> players = server.getPlayerList().getPlayers();

        for (ServerPlayer p : players) {
            tickCoal(p);
        }
        songTick();
        updateActive(players);

        if (tickCounter % 20 == 0 && !players.isEmpty()) {
            processStoves(players);
            scanStoves(players, active && gameOverTicks == 0);
            refreshThermometers(players);
        }
        if (tickCounter % 10 == 0) {
            stoveFx();
        }

        if (tickCounter % 5 == 0) {
            if (gameOverTicks > 0) {
                gameOverStep(players);
            } else if (active) {
                logic(players, 5);
            }
            sync(players);
        }
    }

    private void updateActive(List<ServerPlayer> players) {
        int participants = 0;
        int blockers = 0;
        for (ServerPlayer p : players) {
            PlayerState st = state(p);
            if (st.role != null) participants++;
            else if (!st.optedOut) blockers++;
        }
        // Игра идёт, когда все, кто не вышел из игры, выбрали роль.
        if (blockers == 0 && participants > 0) {
            if (!roundStarted) {
                roundStarted = true;
                onRoundStart(players);
            }
            active = true;
        } else {
            active = false;
            if (participants == 0) roundStarted = false;
        }
    }

    private void onRoundStart(List<ServerPlayer> players) {
        litPrev.clear();
        emberTimers.clear();
        playbacks.clear();
        gameOverTicks = 0;
        ugar = 0f;
        ugarFull = false;
        guitarCd = 0;
        for (ServerPlayer p : players) {
            PlayerState s = state(p);
            if (s.role == null) continue;
            s.resetBars();
            s.abilityCd = 0;
            giveRoleItems(p, s.role);
            message(p, "Все на местах! Держите баланс...", 100, 1);
        }
        rerollGuitar(players);
    }

    private void logic(List<ServerPlayer> players, int dt) {
        double sec = dt / 20.0;
        boolean every20 = tickCounter % 20 == 0;

        for (ServerPlayer p : players) {
            PlayerState s = state(p);
            if (s.role == null) continue;

            if (!p.isAlive()) {
                s.wasDead = true;
                continue;
            }
            if (s.wasDead) {
                s.wasDead = false;
                s.resetBars();
            }

            // ---- сон ----
            if (s.sleep > 0) {
                s.sleep -= dt;
                immobilize(p, 20);
                if (s.sleep <= 0) {
                    s.sleep = 0;
                    s.drunk = Balance.DRUNK_WAKE;
                    message(p, "Голова раскалывается...", 80, 0);
                }
            } else {
                s.drunk = Math.max(0f, s.drunk - (float) (Balance.DRUNK_DECAY_PER_SEC * sec));
            }
            if (s.smoke > 0) s.smoke -= dt;
            if (s.smokePuffs > 0) {
                s.smokePuffs--;
                puff(p);
            }
            if (s.zopka > 0) {
                s.zopka = Math.max(0, s.zopka - dt);
                if (s.zopka > Balance.ZOPKA_TICKS - 60) bigPuff(p);       // сначала - большое облако дыма
                else if (s.zopka % 20 < dt) puff(p);
            }
            if (s.vomit > 0) s.vomit -= dt;
            if (s.vomitStream > 0) {
                s.vomitStream--;
                vomitSpray(p);
            }

            float eff = s.effectiveDrunk();

            // ---- стадии опьянения ----
            if (s.sleep <= 0) {
                if (eff >= Balance.STAGE_VOMIT) {
                    s.vomitTimer -= dt;
                    if (s.vomitTimer <= 0) {
                        vomit(p, s);
                        s.vomitTimer = 120 + rng.nextInt(200);
                    }
                }
                if (s.drunk >= 100f) {
                    s.sleep = Balance.SLEEP_TICKS;
                    immobilize(p, 20);
                }
            }

            if (every20) {
                // экран плывёт и кружится
                if (eff >= Balance.STAGE_WOBBLE || s.pressure >= 50f) {
                    p.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 120, 0, true, false, false));
                }
                // пьяный игрок замедляется
                int slow = eff >= 85f ? 2 : eff >= 60f ? 1 : eff >= 25f ? 0 : -1;
                if (slow >= 0) {
                    p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, slow, true, false, false));
                }
            }

            // ---- жара ----
            if (p.isInWater()) {
                s.pressure -= (float) (Balance.WATER_COOL_PER_SEC * sec);
            } else if (s.stoveDist <= Balance.HEAT_RADIUS) {
                float mult = heatMult(s.role) * boostMult(s.stoveKey);
                s.pressure += (float) (Balance.heatPerSecond(s.pressure) * mult * sec);
            } else if (s.stoveDist >= Balance.COOL_RADIUS) {
                s.pressure -= (float) (Balance.COOL_PER_SEC * sec);
            }
            s.pressure = Math.max(0f, Math.min(100f, s.pressure));
            if (s.pressure >= 100f) {
                s.pressure = 100f;
                kill(p, " сварился в баньке");
                continue;
            }

            // ---- способности ролей ----
            roleTick(p, s, dt);
        }

        if (guitarCd > 0) guitarCd = Math.max(0, guitarCd - dt);
        if (tickCounter % 100 == 0) ensureGuitar(players);
        ugarStep(players, sec);
    }

    private static float heatMult(Role role) {
        if (role == Role.IVAN) return Balance.IVAN_HEAT_MULT;
        if (role == Role.KRANCH) return Balance.KRANCH_HEAT_MULT;
        return 1f;
    }

    private float boostMult(StoveKey key) {
        if (key == null) return 1f;
        StoveInfo i = stoves.get(key);
        return i != null && i.boost > 0 ? Balance.SPLASH_BOOST_MULT : 1f;
    }

    private void roleTick(ServerPlayer p, PlayerState s, int dt) {
        switch (s.role) {
            case IVAN -> {
                if (count(p, ModItems.EMBER) >= Balance.EMBERS_PER_PILE) {
                    remove(p, ModItems.EMBER, Balance.EMBERS_PER_PILE);
                    give(p, new ItemStack(ModBlocks.COAL_PILE_ITEM));
                    message(p, "Собрана куча угля! Поставь её где-нибудь...", 80, 0);
                }
            }
            case KRANCH -> {
                if (tickCounter % 100 == 0 && count(p, ModItems.SHAKER) == 0) {
                    give(p, new ItemStack(ModItems.SHAKER));
                }
            }
            case EGASH -> {
                if (s.abilityCd > 0) s.abilityCd = Math.max(0, s.abilityCd - dt);
                if (tickCounter % 100 == 0 && count(p, ModItems.POEM_BOOK) == 0) {
                    give(p, new ItemStack(ModItems.POEM_BOOK));
                }
            }
            case GOSHAN -> {
                s.abilityCd -= dt;
                if (s.abilityCd <= 0) {
                    s.abilityCd = Balance.GOSHAN_PERIOD_TICKS;
                    give(p, new ItemStack(ModItems.CIGARETTES, 2));
                    give(p, new ItemStack(ModItems.CHIPS, 2));
                    message(p, "Гошан достал 2 сигареты и 2 пачки чипсов", 80, 0);
                }
            }
        }
    }

    // =====================================================================
    //  Угар - общая шкала
    // =====================================================================

    private void ugarStep(List<ServerPlayer> players, double sec) {
        int sweet = 0;
        int bad = 0;
        for (ServerPlayer p : players) {
            PlayerState s = state(p);
            if (s.role == null || !p.isAlive()) continue;
            float eff = s.effectiveDrunk();
            if (eff > Balance.UGAR_SWEET_HIGH || s.pressure >= Balance.UGAR_HEAT_LIMIT) bad++;
            else if (eff >= Balance.UGAR_SWEET_LOW) sweet++;
        }
        // Копится очень медленно, пока игроки держат опьянение 50-80%.
        ugar += (float) (sweet * Balance.UGAR_SWEET_PER_SEC * sec);
        // Убывает, если кто-то перебрал (81-100%) или перегрелся (80%+).
        if (bad > 0) {
            float drain = Math.min(Balance.UGAR_DRAIN_MAX, bad * Balance.UGAR_DRAIN_PER_SEC);
            ugar -= (float) (drain * sec);
        }
        checkUgar();
    }

    private void addUgar(float amount) {
        ugar += amount;
        checkUgar();
    }

    private void checkUgar() {
        ugar = Math.max(0f, Math.min(100f, ugar));
        if (ugar >= 100f && !ugarFull) {
            ugarFull = true;
            if (server != null) {
                List<ServerPlayer> players = server.getPlayerList().getPlayers();
                broadcast(players, "ПОЛНЫЙ УГАР!", 120, 1);
                for (ServerPlayer p : players) {
                    if (state(p).role == null) continue;
                    ServerLevel lv = (ServerLevel) p.level();
                    lv.sendParticles(ParticleTypes.FIREWORK, p.getX(), p.getY() + 1.5, p.getZ(), 30, 0.6, 0.6, 0.6, 0.08);
                    lv.sendParticles(ParticleTypes.NOTE, p.getX(), p.getY() + 2.2, p.getZ(), 8, 0.5, 0.2, 0.5, 1.0);
                }
            }
        } else if (ugar < 95f) {
            ugarFull = false;
        }
    }

    // =====================================================================
    //  Печка: дрова, нагрев, поиск, прямой контакт
    // =====================================================================

    private StoveInfo stove(StoveKey k) {
        return stoves.computeIfAbsent(k, x -> {
            StoveInfo i = new StoveInfo();
            i.last = tickCounter;
            return i;
        });
    }

    /** Нагрев печки меняется лениво - по числу тиков с прошлого обращения. */
    private void warm(StoveInfo i, boolean lit) {
        int dt = tickCounter - i.last;
        i.last = tickCounter;
        if (dt <= 0) return;
        if (lit) i.temp = Math.min(100f, i.temp + dt * Balance.STOVE_WARM_PER_TICK);
        else i.temp = Math.max(0f, i.temp - dt * Balance.STOVE_COOL_PER_TICK);
    }

    /** Реально ли печка горит по версии игры (а не просто стоит LIT в блоке). */
    private VBurn vanillaBurn(ServerLevel lv, BlockPos pos, ServerPlayer probe) {
        if (probe == null) return new VBurn(false, true, 0);
        BlockEntity be = lv.getBlockEntity(pos);
        if (be instanceof MenuProvider mp) {
            AbstractContainerMenu menu = mp.createMenu(0, probe.getInventory(), probe);
            if (menu instanceof AbstractFurnaceMenu fm) {
                return new VBurn(true, fm.isLit(), fm.getLitProgress());
            }
        }
        return new VBurn(false, true, 0);
    }

    private boolean vanillaLit(ServerLevel lv, BlockPos pos, ServerPlayer probe) {
        return vanillaBurn(lv, pos, probe).lit();
    }

    /** Раз в секунду: догорают дрова, проходит "пар", остывают печи. */
    private void processStoves(List<ServerPlayer> players) {
        ServerPlayer probe = players.get(0);
        Iterator<Map.Entry<StoveKey, StoveInfo>> it = stoves.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<StoveKey, StoveInfo> e = it.next();
            StoveKey k = e.getKey();
            StoveInfo i = e.getValue();
            ServerLevel lv = server.getLevel(k.dim());
            if (lv == null || !lv.hasChunkAt(k.pos())) continue;
            BlockState bs = lv.getBlockState(k.pos());
            if (!bs.is(Blocks.FURNACE)) {
                it.remove();
                continue;
            }
            boolean lit = bs.getValue(BlockStateProperties.LIT);

            if (i.forced > 0) {
                i.forced -= 20;
                if (i.forced > 0) {
                    // Пока в печи дрова - она горит, даже без предмета для плавки.
                    if (!lit) {
                        lv.setBlock(k.pos(), bs.setValue(BlockStateProperties.LIT, true), 3);
                        lit = true;
                    }
                } else {
                    i.forced = 0;
                    // Дрова кончились. Гасим печь, только если её не держит обычное топливо.
                    if (lit && !vanillaLit(lv, k.pos(), probe)) {
                        lv.setBlock(k.pos(), bs.setValue(BlockStateProperties.LIT, false), 3);
                        lit = false;
                    }
                }
            }

            if (i.boost > 0) {
                i.boost = Math.max(0, i.boost - 20);
                Vec3 c = Vec3.atCenterOf(k.pos());
                lv.sendParticles(ParticleTypes.CLOUD, c.x, c.y + 0.9, c.z, 8, 0.35, 0.25, 0.35, 0.03);
            }

            warm(i, lit);
            if (i.forced == 0 && i.boost == 0 && i.temp <= 0f && !lit) it.remove();
        }
    }

    /** Лучи света и искры от горящих печей. */
    private void stoveFx() {
        if (server == null) return;
        for (StoveKey k : litPrev) {
            ServerLevel lv = server.getLevel(k.dim());
            if (lv == null || !lv.hasChunkAt(k.pos())) continue;
            Vec3 c = Vec3.atCenterOf(k.pos());
            for (int r = 0; r < 2; r++) {
                double ang = rng.nextDouble() * Math.PI * 2;
                double dy = (rng.nextDouble() - 0.35) * 0.6;
                Vec3 dir = new Vec3(Math.cos(ang), dy, Math.sin(ang)).normalize();
                for (int n = 0; n < 6; n++) {
                    double d = 0.75 + n * 0.28;
                    lv.sendParticles(ParticleTypes.END_ROD, c.x + dir.x * d, c.y + dir.y * d, c.z + dir.z * d,
                            1, 0.0, 0.0, 0.0, 0.0);
                }
            }
            if (rng.nextInt(3) == 0) {
                lv.sendParticles(ParticleTypes.FLAME, c.x, c.y + 0.7, c.z, 2, 0.25, 0.1, 0.25, 0.01);
            }
        }
    }

    private void scanStoves(List<ServerPlayer> players, boolean game) {
        ServerPlayer probe = players.get(0);
        Set<StoveKey> litNow = new HashSet<>();

        for (ServerPlayer p : players) {
            PlayerState s = state(p);
            boolean track = game && s.role != null && p.isAlive();

            ServerLevel level = (ServerLevel) p.level();
            BlockPos c = p.blockPosition();
            Vec3 body = p.getBoundingBox().getCenter();
            double best = Double.MAX_VALUE;
            StoveKey bestKey = null;

            for (BlockPos pos : BlockPos.betweenClosed(c.offset(-5, -5, -5), c.offset(5, 5, 5))) {
                BlockState bs = level.getBlockState(pos);
                if (!bs.is(Blocks.FURNACE) || !bs.getValue(BlockStateProperties.LIT)) continue;

                StoveKey key = new StoveKey(level.dimension(), pos.immutable());
                StoveInfo info = stove(key);
                // В блоке горит, а в игре печь не топится и наших дров нет - остаток от прошлого запуска.
                if (info.forced <= 0 && !vanillaLit(level, key.pos(), probe)) {
                    level.setBlock(key.pos(), bs.setValue(BlockStateProperties.LIT, false), 3);
                    continue;
                }
                litNow.add(key);
                if (!track) continue;

                // Жара растёт, только если печь "видит" игрока: хотя бы одна её сторона ничем не загорожена.
                double d = body.distanceTo(Vec3.atCenterOf(key.pos()));
                if (d <= Balance.COOL_RADIUS && d < best && exposed(level, key.pos(), p)) {
                    best = d;
                    bestKey = key;
                }
            }
            if (track) {
                s.stoveDist = best;
                s.stoveKey = bestKey;
            }
        }

        if (game) {
            // Печка, которая горела в прошлый раз, а теперь потухла рядом с игроками -> GAME OVER.
            for (StoveKey k : litPrev) {
                if (litNow.contains(k)) continue;
                ServerLevel lv = server.getLevel(k.dim());
                if (lv == null || !lv.hasChunkAt(k.pos())) continue;
                BlockState bs = lv.getBlockState(k.pos());
                boolean stillLit = bs.is(Blocks.FURNACE) && bs.getValue(BlockStateProperties.LIT);
                if (!stillLit && anyPlayerNear(players, k)) {
                    triggerGameOver(players);
                    break;
                }
            }
            emberTimers.keySet().retainAll(litNow);

            // Угольки из горящих печей.
            for (StoveKey k : litNow) {
                int t = emberTimers.merge(k, 1, Integer::sum);
                if (t >= Balance.EMBER_PERIOD_SEC) {
                    emberTimers.put(k, 0);
                    spawnEmber(k);
                }
            }
        } else {
            emberTimers.clear();
        }

        litPrev.clear();
        litPrev.addAll(litNow);
    }

    /** Есть ли у печки хотя бы одна открытая сторона, видимая игроку. */
    private boolean exposed(ServerLevel lv, BlockPos stove, ServerPlayer p) {
        Vec3 eye = p.getEyePosition();
        Vec3 body = p.getBoundingBox().getCenter();
        Vec3 c = Vec3.atCenterOf(stove);
        for (Direction d : Direction.values()) {
            BlockPos n = stove.relative(d);
            if (!lv.getBlockState(n).getCollisionShape(lv, n).isEmpty()) continue; // эта сторона закрыта блоком
            Vec3 face = c.add(d.getStepX() * 0.56, d.getStepY() * 0.56, d.getStepZ() * 0.56);
            if (clear(lv, eye, face, p) || clear(lv, body, face, p)) return true;
        }
        return false;
    }

    private static boolean clear(ServerLevel lv, Vec3 from, Vec3 to, Entity who) {
        BlockHitResult r = lv.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, who));
        return r.getType() == HitResult.Type.MISS;
    }

    private boolean anyPlayerNear(List<ServerPlayer> players, StoveKey k) {
        Vec3 center = Vec3.atCenterOf(k.pos());
        for (ServerPlayer p : players) {
            if (state(p).role == null || !p.isAlive()) continue;
            if (p.level().dimension().equals(k.dim()) && p.getBoundingBox().getCenter().distanceTo(center) <= Balance.COOL_RADIUS) {
                return true;
            }
        }
        return false;
    }

    private void spawnEmber(StoveKey k) {
        ServerLevel lv = server.getLevel(k.dim());
        if (lv == null) return;
        double x = k.pos().getX() + 0.5 + (rng.nextDouble() - 0.5) * 0.8;
        double y = k.pos().getY() + 1.1;
        double z = k.pos().getZ() + 0.5 + (rng.nextDouble() - 0.5) * 0.8;
        ItemEntity e = new ItemEntity(lv, x, y, z, new ItemStack(ModItems.EMBER));
        e.setDeltaMovement((rng.nextDouble() - 0.5) * 0.15, 0.2, (rng.nextDouble() - 0.5) * 0.15);
        lv.addFreshEntity(e);
        lv.sendParticles(ParticleTypes.LAVA, x, y, z, 5, 0.1, 0.1, 0.1, 0.02);
    }

    private void triggerGameOver(List<ServerPlayer> players) {
        if (gameOverTicks > 0) return;
        gameOverTicks = Balance.GAME_OVER_TICKS;
        for (ServerPlayer p : players) {
            if (state(p).role != null) immobilize(p, 40);
        }
    }

    private void gameOverStep(List<ServerPlayer> players) {
        gameOverTicks -= 5;
        for (ServerPlayer p : players) {
            if (state(p).role != null) immobilize(p, 20);
        }
        if (gameOverTicks <= 0) {
            gameOverTicks = 0;
            roundStarted = false; // следующий тик - новый раунд, роли сохраняются
            broadcast(players, "Новый раунд. Разжигай печь, Иван!", 100, 1);
        }
    }

    // =====================================================================
    //  Взаимодействие с блоками и предметами
    // =====================================================================

    public InteractionResult onUseBlock(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.PASS;
        BlockState bs = level.getBlockState(hit.getBlockPos());
        ItemStack held = player.getItemInHand(hand);

        // Термометр: пустой рукой - показать точные цифры.
        if (bs.is(ModBlocks.THERMOMETER)) {
            if (hand == InteractionHand.MAIN_HAND && held.isEmpty()
                    && player instanceof ServerPlayer sp && level instanceof ServerLevel lv) {
                showThermometer(sp, lv, hit.getBlockPos());
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }

        if (!bs.is(Blocks.FURNACE)) return InteractionResult.PASS;

        boolean firewood = held.is(ModItems.FIREWOOD);
        PlayerState ps = states.get(player.getUUID());
        boolean restricted = ps != null && ps.role != null && ps.role != Role.IVAN;
        if (restricted) {
            // Приседание с предметом в руке - это установка блока, а не открытие печки.
            if (player.isShiftKeyDown() && !firewood && (!player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty())) {
                return InteractionResult.PASS;
            }
            if (player instanceof ServerPlayer sp) {
                message(sp, BAN_FURNACE[rng.nextInt(BAN_FURNACE.length)], 50, 0);
            }
            return InteractionResult.FAIL;
        }

        // Дрова "закидываются" в печь правой кнопкой мыши.
        if (firewood && player instanceof ServerPlayer sp && level instanceof ServerLevel lv) {
            throwFirewood(sp, lv, hit.getBlockPos(), held);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    private void throwFirewood(ServerPlayer p, ServerLevel lv, BlockPos pos, ItemStack held) {
        StoveKey key = new StoveKey(lv.dimension(), pos.immutable());
        StoveInfo i = stove(key);
        i.forced = Math.min(Balance.FIREWOOD_MAX_TICKS, i.forced + Balance.FIREWOOD_BURN_TICKS);
        if (!p.isCreative()) held.shrink(1);

        BlockState bs = lv.getBlockState(pos);
        if (!bs.getValue(BlockStateProperties.LIT)) {
            lv.setBlock(pos, bs.setValue(BlockStateProperties.LIT, true), 3);
        }
        Vec3 c = Vec3.atCenterOf(pos);
        lv.playSound(null, pos, FIRECHARGE_SND, SoundSource.BLOCKS, 1.0f, 1.0f);
        lv.sendParticles(ParticleTypes.FLAME, c.x, c.y + 0.4, c.z, 10, 0.25, 0.2, 0.25, 0.03);
        lv.sendParticles(ParticleTypes.SMOKE, c.x, c.y + 0.8, c.z, 6, 0.2, 0.1, 0.2, 0.02);
        message(p, "Дрова в печи: ещё " + fmt(i.forced), 50, 0);
    }

    public InteractionResult onUseItem(Player player, Level level, InteractionHand hand) {
        if (level.isClientSide() || !(player instanceof ServerPlayer)) return InteractionResult.PASS;
        ItemStack st = player.getItemInHand(hand);
        if (st.is(Items.SPLASH_POTION)) {
            PotionContents pc = st.get(DataComponents.POTION_CONTENTS);
            if (pc != null && pc.potion().isPresent() && pc.potion().get().equals(Potions.WATER)) {
                pendingWater.put(player.getUUID(), tickCounter + 600);
            }
        }
        return InteractionResult.PASS;
    }

    /** Любая сущность исчезла из мира: если это бутылочка воды, брошенная игроком, и она упала на печку - поддаём пару. */
    public void onEntityGone(Entity e, ServerLevel world) {
        if (server == null || pendingWater.isEmpty()) return;
        if (!(e instanceof Projectile proj)) return;
        if (!(proj.getOwner() instanceof ServerPlayer owner)) return;
        Integer expire = pendingWater.get(owner.getUUID());
        if (expire == null) return;
        if (expire < tickCounter) {
            pendingWater.remove(owner.getUUID());
            return;
        }
        String path = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
        if (!path.contains("potion")) return;
        pendingWater.remove(owner.getUUID());

        BlockPos c = BlockPos.containing(e.position());
        BlockPos best = null;
        double bd = Balance.SPLASH_RADIUS * Balance.SPLASH_RADIUS;
        for (BlockPos pos : BlockPos.betweenClosed(c.offset(-3, -3, -3), c.offset(3, 3, 3))) {
            if (!world.getBlockState(pos).is(Blocks.FURNACE)) continue;
            double d = e.position().distanceToSqr(Vec3.atCenterOf(pos));
            if (d <= bd) {
                bd = d;
                best = pos.immutable();
            }
        }
        if (best == null) return;

        StoveInfo i = stove(new StoveKey(world.dimension(), best));
        i.boost = Balance.SPLASH_BOOST_TICKS;
        Vec3 sc = Vec3.atCenterOf(best);
        world.playSound(null, best, EXTINGUISH_SND, SoundSource.BLOCKS, 1.0f, 0.8f);
        world.sendParticles(ParticleTypes.CLOUD, sc.x, sc.y + 0.9, sc.z, 30, 0.4, 0.3, 0.4, 0.05);
        broadcast(server.getPlayerList().getPlayers(),
                owner.getName().getString() + " поддал пару! Жара растёт быстрее", 80, 0);
    }

    // =====================================================================
    //  Термометр
    // =====================================================================

    private Reading reading(ServerLevel lv, BlockPos tpos, ServerPlayer probe) {
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.betweenClosed(tpos.offset(-6, -4, -6), tpos.offset(6, 4, 6))) {
            if (!lv.getBlockState(pos).is(Blocks.FURNACE)) continue;
            double d = pos.distSqr(tpos);
            if (d < bd) {
                bd = d;
                best = pos.immutable();
            }
        }
        if (best == null) return new Reading(false, 0f, false, 0, false);

        boolean lit = lv.getBlockState(best).getValue(BlockStateProperties.LIT);
        StoveInfo i = stove(new StoveKey(lv.dimension(), best));
        warm(i, lit);

        boolean fuelSlot = false;
        if (lv.getBlockEntity(best) instanceof Container c) fuelSlot = !c.getItem(1).isEmpty();
        VBurn vb = vanillaBurn(lv, best, probe);
        boolean vanillaFuel = fuelSlot || (vb.known() && vb.lit() && vb.progress() > 2);
        boolean alert = lit && i.forced < Balance.FIREWOOD_LOW_TICKS && !vanillaFuel;
        return new Reading(true, i.temp, lit, i.forced, alert);
    }

    private static int heatLevel(float temp) {
        if (temp < 5f) return 0;
        if (temp < 30f) return 1;
        if (temp < 60f) return 2;
        if (temp < 88f) return 3;
        return 4;
    }

    /** Раз в секунду обновляем все термометры рядом с игроками. */
    private void refreshThermometers(List<ServerPlayer> players) {
        ServerPlayer probe = players.get(0);
        Set<StoveKey> seen = new HashSet<>();
        for (ServerPlayer p : players) {
            ServerLevel lv = (ServerLevel) p.level();
            BlockPos c = p.blockPosition();
            for (BlockPos pos : BlockPos.betweenClosed(c.offset(-9, -4, -9), c.offset(9, 4, 9))) {
                BlockState bs = lv.getBlockState(pos);
                if (!bs.is(ModBlocks.THERMOMETER)) continue;
                StoveKey key = new StoveKey(lv.dimension(), pos.immutable());
                if (!seen.add(key)) continue;
                updateThermometer(lv, key.pos(), bs, probe);
            }
        }
    }

    private void updateThermometer(ServerLevel lv, BlockPos pos, BlockState bs, ServerPlayer probe) {
        // Стену выломали - термометр падает.
        if (!ThermometerBlock.hasWall(lv, pos, bs)) {
            lv.destroyBlock(pos, true);
            return;
        }
        Reading r = reading(lv, pos, probe);
        int heat = r.found() ? heatLevel(r.temp()) : 0;
        boolean alert = r.found() && r.alert();
        if (bs.getValue(ThermometerBlock.HEAT) != heat || bs.getValue(ThermometerBlock.ALERT) != alert) {
            lv.setBlock(pos, bs.setValue(ThermometerBlock.HEAT, heat).setValue(ThermometerBlock.ALERT, alert), 3);
        }
    }

    private void showThermometer(ServerPlayer sp, ServerLevel lv, BlockPos pos) {
        Reading r = reading(lv, pos, sp);
        if (!r.found()) {
            message(sp, "Рядом нет печки: измерять нечего", 60, 0);
            return;
        }
        int deg = Math.round(20f + r.temp());
        String mood;
        if (!r.lit()) mood = r.temp() > 5f ? "печь остывает" : "печь холодная";
        else if (r.temp() < 30f) mood = "печь разгорается";
        else if (r.temp() < 60f) mood = "тепло";
        else if (r.temp() < 88f) mood = "жарко";
        else mood = "парилка!";
        String fuel;
        if (!r.lit()) fuel = "Закинь дров - и затопи печь";
        else if (r.alert()) fuel = "Пора подкинуть дров!";
        else if (r.forcedTicks() > 0) fuel = "Дров хватит ещё на " + fmt(r.forcedTicks());
        else fuel = "Топливо в печи есть";
        message(sp, "Термометр: " + deg + " °C - " + mood + "\n" + fuel, 100, 0);
    }

    // =====================================================================
    //  Угли
    // =====================================================================

    private void tickCoal(ServerPlayer p) {
        PlayerState s = state(p);
        if (!p.isAlive() || p.isSpectator() || p.isCreative()) {
            s.doom = -1;
            return;
        }
        if (s.doom >= 0) {
            s.doom--;
            if (s.doom <= 0) {
                s.doom = -1;
                kill(p, " сгорел на углях");
            }
            return;
        }
        BlockPos pos = p.blockPosition();
        if (p.level().getBlockState(pos).is(ModBlocks.COAL_PILE) && p.getY() < pos.getY() + 0.3) {
            s.doom = Balance.DOOM_TICKS;
            p.setRemainingFireTicks(Balance.DOOM_TICKS + 20);
            message(p, "Угли!.. Ты обречён", 60, 0);
        }
    }

    // =====================================================================
    //  Роли
    // =====================================================================

    public void openRoleScreen(ServerPlayer p) {
        if (server == null) return;
        PlayerState me = state(p);
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        int mask = 0;
        if (players.size() <= Balance.FULL_PLAYERS_FOR_UNIQUE_ROLES) {
            for (ServerPlayer o : players) {
                if (o == p) continue;
                Role r = state(o).role;
                if (r != null) mask |= 1 << r.id;
            }
        }
        int myRole = me.role == null ? -1 : me.role.id;
        ServerPlayNetworking.send(p, new Net.OpenRoleScreenPayload(mask, myRole, active && me.role != null));
    }

    public void selectRole(MinecraftServer server, ServerPlayer p, int roleId) {
        this.server = server;
        if (roleId == -1) {
            leaveGame(p);
            return;
        }
        Role r = Role.byId(roleId);
        if (r == null) return;
        PlayerState s = state(p);
        if (active && s.role != null) {
            message(p, "Роль уже выбрана. До конца раунда судьба решена.", 80, 0);
            return;
        }
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (players.size() <= Balance.FULL_PLAYERS_FOR_UNIQUE_ROLES) {
            for (ServerPlayer o : players) {
                if (o != p && state(o).role == r) {
                    message(p, "Эту долю уже занял " + o.getName().getString(), 70, 0);
                    return;
                }
            }
        }
        if (s.role != null && s.role != r) clearRoleItems(p, s.role);
        s.role = r;
        s.optedOut = false;
        s.resetBars();

        broadcast(players, p.getName().getString() + " теперь " + r.title, 80, 0);
    }

    private void leaveGame(ServerPlayer p) {
        PlayerState s = state(p);
        if (s.sleep > 0 || gameOverTicks > 0) {
            message(p, "Сейчас не до этого...", 60, 0);
            return;
        }
        if (s.role != null) {
            clearRoleItems(p, s.role);
            p.removeEffect(MobEffects.NAUSEA);
            p.removeEffect(MobEffects.SLOWNESS);
        }
        boolean wasPlaying = s.role != null;
        s.role = null;
        s.optedOut = true;
        s.abilityCd = 0;
        s.resetBars();
        if (server != null) {
            String text = wasPlaying ? p.getName().getString() + " вышел из игры" : "Ты вне игры";
            broadcast(server.getPlayerList().getPlayers(), text, 70, 0);
        }
    }

    private void giveRoleItems(ServerPlayer p, Role role) {
        if (role == Role.KRANCH && count(p, ModItems.SHAKER) == 0) give(p, new ItemStack(ModItems.SHAKER));
        if (role == Role.EGASH && count(p, ModItems.POEM_BOOK) == 0) give(p, new ItemStack(ModItems.POEM_BOOK));
    }

    private void clearRoleItems(ServerPlayer p, Role old) {
        if (old == Role.KRANCH) remove(p, ModItems.SHAKER, 64);
        if (old == Role.EGASH) remove(p, ModItems.POEM_BOOK, 64);
        if (p.getUUID().equals(guitarHolder)) {
            remove(p, ModItems.GUITAR, 64);
            guitarHolder = null;
        }
    }

    // =====================================================================
    //  Предметы: напитки, сигареты, зопка, чипсы
    // =====================================================================

    public void onConsume(ServerPlayer p, ConsumableItem.Kind kind) {
        PlayerState s = state(p);
        if (!active || s.role == null) {
            message(p, "Игра ещё не началась - шкалы не работают", 60, 0);
            return;
        }
        switch (kind) {
            case BEREZKA -> addDrunk(s, Balance.DRUNK_VODKA);
            case MUSKAT -> addDrunk(s, Balance.DRUNK_WINE);
            case PIVO -> addDrunk(s, Balance.DRUNK_BEER);
            case CIGARETTE -> {
                s.smoke = Balance.SMOKE_TICKS;
                s.smokePuffs = 4;
                addDrunk(s, Balance.DRUNK_CIGARETTE);
                puff(p);
            }
            case ZOPKA -> {
                s.zopka = Balance.ZOPKA_TICKS;
                addUgar(Balance.UGAR_ZOPKA);
                bigPuff(p);
                message(p, "Зопка... мир заиграл красками", 60, 0);
            }
            case CRANCH -> {
                s.drunk = 0;
                s.smoke = 0;
                s.vomit = 0;
                s.vomitStream = 0;
                addUgar(Balance.UGAR_CRANCH);
                Fx fx = CRANCH_FX[rng.nextInt(CRANCH_FX.length)];
                p.addEffect(new MobEffectInstance(fx.effect(), fx.seconds() * 20, fx.amp()));
                message(p, "Кранский напиток: " + fx.name() + "!", 80, 0);
            }
            case CHIPS -> {
                s.pressure = Math.max(0f, s.pressure - Balance.CHIPS_PRESSURE);
                s.drunk = Math.max(0f, s.drunk - Balance.CHIPS_DRUNK);
            }
        }
    }

    private void addDrunk(PlayerState s, float amount) {
        s.drunk = Math.min(100f, s.drunk + amount);
    }

    /** Небольшое облачко дыма у лица. */
    private void puff(ServerPlayer p) {
        ServerLevel lv = (ServerLevel) p.level();
        Vec3 mouth = p.getEyePosition().add(p.getLookAngle().scale(0.45)).add(0, -0.2, 0);
        lv.sendParticles(ParticleTypes.LARGE_SMOKE, mouth.x, mouth.y, mouth.z, 5, 0.1, 0.06, 0.1, 0.01);
        lv.sendParticles(ParticleTypes.CLOUD, mouth.x, mouth.y, mouth.z, 4, 0.12, 0.08, 0.12, 0.01);
    }

    /** Большое облако дыма (зопка). */
    private void bigPuff(ServerPlayer p) {
        ServerLevel lv = (ServerLevel) p.level();
        Vec3 mouth = p.getEyePosition().add(p.getLookAngle().scale(0.6)).add(0, -0.15, 0);
        lv.sendParticles(ParticleTypes.LARGE_SMOKE, mouth.x, mouth.y, mouth.z, 14, 0.45, 0.3, 0.45, 0.02);
        lv.sendParticles(ParticleTypes.CLOUD, mouth.x, mouth.y, mouth.z, 12, 0.5, 0.35, 0.5, 0.02);
    }

    private void vomit(ServerPlayer p, PlayerState s) {
        s.vomit = 25;
        s.vomitStream = 5;
        ServerLevel lv = (ServerLevel) p.level();
        lv.playSound(null, p.blockPosition(), SoundEvents.LLAMA_SPIT, SoundSource.PLAYERS, 1.0f, 0.6f);
        p.getFoodData().setFoodLevel(Math.max(0, p.getFoodData().getFoodLevel() - 2));
        message(p, "Бле-е-е...", 40, 0);
    }

    /**
     * Струя "рвоты": куча зелёных, болотных и красных блоков вылетает дугой изо рта и падает вниз.
     * Вызывается несколько раз подряд (по разу в 5 тиков), пока идёт vomitStream.
     */
    private void vomitSpray(ServerPlayer p) {
        ServerLevel lv = (ServerLevel) p.level();
        Vec3 look = p.getLookAngle();
        Vec3 mouth = p.getEyePosition().add(look.scale(0.35)).add(0, -0.28, 0);
        for (int n = 0; n < 9; n++) {
            double d = 0.2 + n * 0.17;
            double drop = 0.05 * n * n * 0.35;
            double x = mouth.x + look.x * d;
            double y = mouth.y + look.y * d - drop;
            double z = mouth.z + look.z * d;
            for (int k = 0; k < 3; k++) {
                BlockState st = VOMIT_BLOCKS[rng.nextInt(VOMIT_BLOCKS.length)];
                lv.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, st), x, y, z, 2, 0.08, 0.05, 0.08, 0.03);
            }
        }
    }

    // =====================================================================
    //  Способности Кранча, Егаша и гитара
    // =====================================================================

    public void openShaker(ServerPlayer p) {
        PlayerState s = state(p);
        if (s.role != Role.KRANCH) {
            message(p, "Шейкер слушается только Кранча", 60, 0);
            return;
        }
        if (!active) {
            message(p, "Рано. Сначала все выбирают роли", 60, 0);
            return;
        }
        ServerPlayNetworking.send(p, new Net.OpenShakerPayload());
    }

    public void shake(ServerPlayer p, int a, int b, int c) {
        PlayerState s = state(p);
        if (s.role != Role.KRANCH || !active) return;
        Map<Integer, Integer> need = new HashMap<>();
        for (int slot : new int[] {a, b, c}) {
            if (slot < 0 || slot >= 36) return;
            need.merge(slot, 1, Integer::sum);
        }
        Inventory inv = p.getInventory();
        for (Map.Entry<Integer, Integer> e : need.entrySet()) {
            ItemStack st = inv.getItem(e.getKey());
            if (!ModItems.isMixable(st) || st.getCount() < e.getValue()) {
                message(p, "Кто-то стащил ингредиенты...", 60, 0);
                return;
            }
        }
        for (Map.Entry<Integer, Integer> e : need.entrySet()) {
            inv.getItem(e.getKey()).shrink(e.getValue());
        }
        give(p, new ItemStack(ModItems.CRANCH_DRINK));
        p.level().playSound(null, p.blockPosition(), SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 1.0f, 1.0f);
        message(p, "Кранский напиток готов. Лучше не нюхать!", 80, 0);
    }

    public void readPoem(ServerPlayer p) {
        PlayerState s = state(p);
        if (s.role != Role.EGASH) {
            message(p, "Стихи читает только Егаш", 60, 0);
            return;
        }
        if (!active || gameOverTicks > 0) return;
        if (s.abilityCd > 0) {
            message(p, "Муза отдыхает ещё " + fmt(s.abilityCd), 60, 0);
            return;
        }
        s.abilityCd = Balance.POEM_COOLDOWN_TICKS;
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        for (ServerPlayer o : players) {
            PlayerState os = state(o);
            if (os.role != null) os.pressure = 0f;
        }
        addUgar(Balance.UGAR_POEM);
        broadcast(players, POEMS[rng.nextInt(POEMS.length)], 160, 1);
    }

    /** ПКМ с гитарой. Играть могут только Егаш и Гошан, кулдаун - 5 минут на гитару. */
    public void playGuitar(ServerPlayer p) {
        PlayerState s = state(p);
        if (s.role != Role.EGASH && s.role != Role.GOSHAN) {
            message(p, "Гитара слушается только Егаша и Гошана", 60, 0);
            return;
        }
        if (!active || gameOverTicks > 0) {
            message(p, "Сейчас не до песен", 50, 0);
            return;
        }
        for (Playback pb : playbacks) {
            if (pb.player.equals(p.getUUID())) return; // уже играет
        }
        if (guitarCd > 0) {
            message(p, "Струны ещё гудят. Гитара отдыхает " + fmt(guitarCd), 60, 0);
            return;
        }
        guitarCd = Balance.GUITAR_COOLDOWN_TICKS;
        playbacks.add(new Playback(p.getUUID()));
        addUgar(Balance.UGAR_GUITAR);
    }

    /** Каждый тик продвигает песни, которые сейчас играют. */
    private void songTick() {
        if (playbacks.isEmpty() || server == null) return;
        Iterator<Playback> it = playbacks.iterator();
        while (it.hasNext()) {
            Playback pb = it.next();
            ServerPlayer sp = server.getPlayerList().getPlayer(pb.player);
            if (sp == null || !sp.isAlive()) {
                it.remove();
                continue;
            }
            List<Songs.Step> steps = Songs.BANYA;
            while (pb.idx < steps.size() && steps.get(pb.idx).delay() <= pb.t) {
                Songs.Step st = steps.get(pb.idx++);
                ServerLevel lv = (ServerLevel) sp.level();
                lv.playSound(null, sp.blockPosition(), GUITAR_SND, SoundSource.PLAYERS, 2.0f, Songs.pitch(st.note()));
                if (st.lyric() != null) {
                    sendLyric(st.lyric(), 90);
                    lv.sendParticles(ParticleTypes.NOTE, sp.getX(), sp.getY() + 2.2, sp.getZ(), 3, 0.4, 0.2, 0.4, 1.0);
                }
            }
            pb.t++;
            if (pb.idx >= steps.size()) it.remove();
        }
    }

    private void sendLyric(String text, int ticks) {
        for (ServerPlayer o : server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(o, new Net.LyricPayload(text, ticks));
        }
    }

    /** Гитара достаётся случайному Егашу или Гошану. */
    private void rerollGuitar(List<ServerPlayer> players) {
        ServerPlayer old = findPlayer(players, guitarHolder);
        if (old != null) remove(old, ModItems.GUITAR, 64);
        guitarHolder = null;
        ensureGuitar(players);
    }

    private void ensureGuitar(List<ServerPlayer> players) {
        ServerPlayer cur = findPlayer(players, guitarHolder);
        if (cur != null) {
            Role r = state(cur).role;
            if (r == Role.EGASH || r == Role.GOSHAN) return; // всё в порядке
            remove(cur, ModItems.GUITAR, 64);
        }
        guitarHolder = null;
        List<ServerPlayer> candidates = new ArrayList<>();
        for (ServerPlayer p : players) {
            Role r = state(p).role;
            if (r == Role.EGASH || r == Role.GOSHAN) candidates.add(p);
        }
        if (candidates.isEmpty()) return;
        ServerPlayer pick = candidates.get(rng.nextInt(candidates.size()));
        guitarHolder = pick.getUUID();
        give(pick, new ItemStack(ModItems.GUITAR));
        message(pick, "Тебе досталась гитара! ПКМ - сыграть", 100, 0);
    }

    private static ServerPlayer findPlayer(List<ServerPlayer> players, UUID id) {
        if (id == null) return null;
        for (ServerPlayer p : players) {
            if (p.getUUID().equals(id)) return p;
        }
        return null;
    }

    // =====================================================================
    //  Синхронизация и сообщения
    // =====================================================================

    private void sync(List<ServerPlayer> players) {
        int ready = 0;
        int total = 0;
        for (ServerPlayer o : players) {
            PlayerState os = state(o);
            if (os.role != null) {
                ready++;
                total++;
            } else if (!os.optedOut) {
                total++;
            }
        }
        for (ServerPlayer p : players) {
            PlayerState s = state(p);
            int guitar = p.getUUID().equals(guitarHolder) ? guitarCd + 1 : 0;
            ServerPlayNetworking.send(p, new Net.StatePayload(
                    s.role == null ? -1 : s.role.id, active, s.drunk, s.pressure, ugar,
                    Math.max(0, s.smoke), Math.max(0, s.zopka), s.sleep, Math.max(0, s.vomit),
                    gameOverTicks, Math.max(0, s.abilityCd), guitar, ready, total));
        }
    }

    public void message(ServerPlayer p, String text, int ticks, int style) {
        ServerPlayNetworking.send(p, new Net.MessagePayload(text, ticks, style));
    }

    private void broadcast(List<ServerPlayer> players, String text, int ticks, int style) {
        for (ServerPlayer p : new ArrayList<>(players)) {
            message(p, text, ticks, style);
        }
    }

    // =====================================================================
    //  Утилиты
    // =====================================================================

    private void kill(ServerPlayer p, String suffix) {
        if (server != null) {
            server.getPlayerList().broadcastSystemMessage(Component.literal(p.getName().getString() + suffix), false);
        }
        p.kill((ServerLevel) p.level());
    }

    private static void immobilize(ServerPlayer p, int ticks) {
        p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks + 10, 6, true, false, false));
    }

    private static String fmt(int ticks) {
        int sec = ticks / 20;
        return (sec / 60) + ":" + String.format("%02d", sec % 60);
    }

    private static int count(Player p, Item item) {
        int n = 0;
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.is(item)) n += st.getCount();
        }
        return n;
    }

    private static void remove(Player p, Item item, int amount) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize() && amount > 0; i++) {
            ItemStack st = inv.getItem(i);
            if (st.is(item)) {
                int take = Math.min(amount, st.getCount());
                st.shrink(take);
                amount -= take;
            }
        }
    }

    private static void give(ServerPlayer p, ItemStack stack) {
        if (!p.getInventory().add(stack) && !stack.isEmpty()) {
            p.drop(stack, false);
        }
    }
}
