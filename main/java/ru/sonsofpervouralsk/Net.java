package ru.sonsofpervouralsk;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Все сетевые пакеты мода. */
public final class Net {
    private Net() {}

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(SonsOfPervouralsk.MOD_ID, path);
    }

    public static Identifier mc(String path) {
        return Identifier.fromNamespaceAndPath("minecraft", path);
    }

    // ---------------- Сервер -> клиент ----------------

    /**
     * Полное состояние игрока для HUD и эффектов. Шлётся 4 раза в секунду.
     * ugar - общая шкала на всех; zopka - сколько тиков ещё действует зопка;
     * guitar - 0: гитары у игрока нет, иначе (кулдаун в тиках + 1).
     */
    public record StatePayload(int role, boolean active, float drunk, float pressure, float ugar, int smoke,
                               int zopka, int sleep, int vomit, int gameOver, int abilityCd, int guitar,
                               int ready, int total)
            implements CustomPacketPayload {
        public static final Type<StatePayload> TYPE = new Type<>(id("state"));
        public static final StreamCodec<RegistryFriendlyByteBuf, StatePayload> CODEC = new StreamCodec<>() {
            @Override
            public StatePayload decode(RegistryFriendlyByteBuf b) {
                return new StatePayload(b.readVarInt() - 1, b.readBoolean(), b.readFloat(), b.readFloat(),
                        b.readFloat(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(),
                        b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt());
            }

            @Override
            public void encode(RegistryFriendlyByteBuf b, StatePayload p) {
                b.writeVarInt(p.role + 1);
                b.writeBoolean(p.active);
                b.writeFloat(p.drunk);
                b.writeFloat(p.pressure);
                b.writeFloat(p.ugar);
                b.writeVarInt(p.smoke);
                b.writeVarInt(p.zopka);
                b.writeVarInt(p.sleep);
                b.writeVarInt(p.vomit);
                b.writeVarInt(p.gameOver);
                b.writeVarInt(p.abilityCd);
                b.writeVarInt(p.guitar);
                b.writeVarInt(p.ready);
                b.writeVarInt(p.total);
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Строка песни, которую нужно показать внизу экрана. */
    public record LyricPayload(String text, int ticks) implements CustomPacketPayload {
        public static final Type<LyricPayload> TYPE = new Type<>(id("lyric"));
        public static final StreamCodec<RegistryFriendlyByteBuf, LyricPayload> CODEC = new StreamCodec<>() {
            @Override
            public LyricPayload decode(RegistryFriendlyByteBuf b) {
                return new LyricPayload(b.readUtf(), b.readVarInt());
            }

            @Override
            public void encode(RegistryFriendlyByteBuf b, LyricPayload p) {
                b.writeUtf(p.text);
                b.writeVarInt(p.ticks);
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Открыть окно выбора роли. takenMask - роли, занятые другими игроками. */
    public record OpenRoleScreenPayload(int takenMask, int myRole, boolean locked) implements CustomPacketPayload {
        public static final Type<OpenRoleScreenPayload> TYPE = new Type<>(id("open_role_screen"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenRoleScreenPayload> CODEC = new StreamCodec<>() {
            @Override
            public OpenRoleScreenPayload decode(RegistryFriendlyByteBuf b) {
                return new OpenRoleScreenPayload(b.readVarInt(), b.readVarInt() - 1, b.readBoolean());
            }

            @Override
            public void encode(RegistryFriendlyByteBuf b, OpenRoleScreenPayload p) {
                b.writeVarInt(p.takenMask);
                b.writeVarInt(p.myRole + 1);
                b.writeBoolean(p.locked);
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Открыть окно шейкера. */
    public record OpenShakerPayload() implements CustomPacketPayload {
        public static final Type<OpenShakerPayload> TYPE = new Type<>(id("open_shaker"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenShakerPayload> CODEC = new StreamCodec<>() {
            @Override
            public OpenShakerPayload decode(RegistryFriendlyByteBuf b) {
                return new OpenShakerPayload();
            }

            @Override
            public void encode(RegistryFriendlyByteBuf b, OpenShakerPayload p) {
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Сообщение на экране. style: 0 - свиток сверху, 1 - крупная надпись по центру. */
    public record MessagePayload(String text, int ticks, int style) implements CustomPacketPayload {
        public static final Type<MessagePayload> TYPE = new Type<>(id("message"));
        public static final StreamCodec<RegistryFriendlyByteBuf, MessagePayload> CODEC = new StreamCodec<>() {
            @Override
            public MessagePayload decode(RegistryFriendlyByteBuf b) {
                return new MessagePayload(b.readUtf(), b.readVarInt(), b.readVarInt());
            }

            @Override
            public void encode(RegistryFriendlyByteBuf b, MessagePayload p) {
                b.writeUtf(p.text);
                b.writeVarInt(p.ticks);
                b.writeVarInt(p.style);
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // ---------------- Клиент -> сервер ----------------

    public record SelectRolePayload(int role) implements CustomPacketPayload {
        public static final Type<SelectRolePayload> TYPE = new Type<>(id("select_role"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SelectRolePayload> CODEC = new StreamCodec<>() {
            @Override
            public SelectRolePayload decode(RegistryFriendlyByteBuf b) {
                return new SelectRolePayload(b.readVarInt());
            }

            @Override
            public void encode(RegistryFriendlyByteBuf b, SelectRolePayload p) {
                b.writeVarInt(p.role);
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Три слота инвентаря, выбранные для шейкера (можно повторять слот, если в стопке хватает предметов). */
    public record ShakePayload(int slotA, int slotB, int slotC) implements CustomPacketPayload {
        public static final Type<ShakePayload> TYPE = new Type<>(id("shake"));
        public static final StreamCodec<RegistryFriendlyByteBuf, ShakePayload> CODEC = new StreamCodec<>() {
            @Override
            public ShakePayload decode(RegistryFriendlyByteBuf b) {
                return new ShakePayload(b.readVarInt(), b.readVarInt(), b.readVarInt());
            }

            @Override
            public void encode(RegistryFriendlyByteBuf b, ShakePayload p) {
                b.writeVarInt(p.slotA);
                b.writeVarInt(p.slotB);
                b.writeVarInt(p.slotC);
            }
        };

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Регистрация типов пакетов (нужна и на клиенте, и на сервере). */
    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(StatePayload.TYPE, StatePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(OpenRoleScreenPayload.TYPE, OpenRoleScreenPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(OpenShakerPayload.TYPE, OpenShakerPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(MessagePayload.TYPE, MessagePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(LyricPayload.TYPE, LyricPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SelectRolePayload.TYPE, SelectRolePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ShakePayload.TYPE, ShakePayload.CODEC);
    }
}
