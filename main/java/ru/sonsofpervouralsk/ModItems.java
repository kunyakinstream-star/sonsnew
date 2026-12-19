package ru.sonsofpervouralsk;

import java.util.function.Function;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import ru.sonsofpervouralsk.item.ConsumableItem;
import ru.sonsofpervouralsk.item.GuitarItem;
import ru.sonsofpervouralsk.item.LeninBustItem;
import ru.sonsofpervouralsk.item.PoemBookItem;
import ru.sonsofpervouralsk.item.ShakerItem;

public final class ModItems {
    private ModItems() {}

    private static final FoodProperties NO_NUTRITION =
            new FoodProperties.Builder().nutrition(0).saturationModifier(0f).alwaysEdible().build();
    private static final FoodProperties CHIPS_FOOD =
            new FoodProperties.Builder().nutrition(2).saturationModifier(0.1f).alwaysEdible().build();

    public static final Item LENIN_BUST = register("lenin_bust", LeninBustItem::new,
            new Item.Properties().stacksTo(1));

    public static final Item BEREZKA = register("berezka",
            p -> new ConsumableItem(p, ConsumableItem.Kind.BEREZKA), drink());
    public static final Item MUSKAT = register("muskat",
            p -> new ConsumableItem(p, ConsumableItem.Kind.MUSKAT), drink());
    public static final Item NASHE_PIVO = register("nashe_pivo",
            p -> new ConsumableItem(p, ConsumableItem.Kind.PIVO), drink());
    public static final Item CRANCH_DRINK = register("cranch_drink",
            p -> new ConsumableItem(p, ConsumableItem.Kind.CRANCH), drink());

    public static final Item CIGARETTES = register("cigarettes",
            p -> new ConsumableItem(p, ConsumableItem.Kind.CIGARETTE),
            new Item.Properties().stacksTo(20).food(NO_NUTRITION)
                    .component(DataComponents.CONSUMABLE, ModConsumables.DRAG));
    /** Зопка: сигарета с зелёным кончиком (сигарета + ханч). */
    public static final Item ZOPKA = register("zopka",
            p -> new ConsumableItem(p, ConsumableItem.Kind.ZOPKA),
            new Item.Properties().stacksTo(20).food(NO_NUTRITION)
                    .component(DataComponents.CONSUMABLE, ModConsumables.DRAG));
    public static final Item HANCH = register("hanch", Item::new, new Item.Properties());
    public static final Item FIREWOOD = register("firewood", Item::new, new Item.Properties());
    public static final Item GUITAR = register("guitar", GuitarItem::new, new Item.Properties().stacksTo(1));

    public static final Item CHIPS = register("chips",
            p -> new ConsumableItem(p, ConsumableItem.Kind.CHIPS),
            new Item.Properties().stacksTo(16).food(CHIPS_FOOD));

    public static final Item EMBER = register("ember", Item::new, new Item.Properties());
    public static final Item SHAKER = register("shaker", ShakerItem::new, new Item.Properties().stacksTo(1));
    public static final Item POEM_BOOK = register("poem_book", PoemBookItem::new, new Item.Properties().stacksTo(1));

    private static Item.Properties drink() {
        return new Item.Properties().stacksTo(16)
                .food(NO_NUTRITION)
                .component(DataComponents.CONSUMABLE, ModConsumables.DRINK)
                .usingConvertsTo(Items.GLASS_BOTTLE);
    }

    private static <T extends Item> T register(String name, Function<Item.Properties, T> factory, Item.Properties props) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Net.id(name));
        T item = factory.apply(props.setId(key));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    /** Подходит ли предмет для шейкера Кранча: любая еда или напиток мода (кроме сигарет и зопки). */
    public static boolean isMixable(ItemStack stack) {
        return !stack.isEmpty() && stack.has(DataComponents.FOOD) && !stack.is(CIGARETTES) && !stack.is(ZOPKA);
    }

    public static void init() {
        // статическая инициализация класса регистрирует все предметы
    }
}
