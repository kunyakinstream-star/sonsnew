package ru.sonsofpervouralsk;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** Печка (или термометр) в конкретном измерении и месте. */
public record StoveKey(ResourceKey<Level> dim, BlockPos pos) {}
