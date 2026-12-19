package ru.sonsofpervouralsk;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

/** Отдельная вкладка мода в творческом инвентаре. */
public final class ModCreativeTab {
    private ModCreativeTab() {}

    public static final ResourceKey<CreativeModeTab> TAB_KEY = ResourceKey.create(
            BuiltInRegistries.CREATIVE_MODE_TAB.key(), Net.id("main"));

    public static final CreativeModeTab TAB = FabricCreativeModeTab.builder()
            .icon(() -> new ItemStack(ModItems.LENIN_BUST))
            .title(Component.translatable("creativeTab.sons_of_pervouralsk"))
            .displayItems((params, output) -> {
                output.accept(ModItems.LENIN_BUST);
                output.accept(ModItems.BEREZKA);
                output.accept(ModItems.MUSKAT);
                output.accept(ModItems.NASHE_PIVO);
                output.accept(ModItems.CIGARETTES);
                output.accept(ModItems.HANCH);
                output.accept(ModItems.ZOPKA);
                output.accept(ModItems.CHIPS);
                output.accept(ModItems.SHAKER);
                output.accept(ModItems.CRANCH_DRINK);
                output.accept(ModItems.POEM_BOOK);
                output.accept(ModItems.GUITAR);
                output.accept(ModItems.FIREWOOD);
                output.accept(ModBlocks.THERMOMETER_ITEM);
                output.accept(ModItems.EMBER);
                output.accept(ModBlocks.COAL_PILE_ITEM);
            })
            .build();

    public static void init() {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, TAB_KEY, TAB);
    }
}
