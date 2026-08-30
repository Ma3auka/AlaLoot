package com.ma3auka.alaloot.fabric.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.ma3auka.alaloot.loot.LootRules;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fabric's stand-in for NeoForge's {@code BlockDropsEvent}.
 *
 * <p>The six-argument {@code dropResources} is the overload the game calls when a player breaks a
 * block with a tool, and the one NeoForge fires its event from. The other overloads (explosions,
 * block updates, piston moves) are left alone on purpose: those are not a player breaking a block,
 * and Ala Loot only ever replaced player-caused drops.
 *
 * <p>Vanilla does two things here: drop the loot, then call {@code spawnAfterBreak}. The second is
 * what pays out ore experience and rings the sculk sensors, and NeoForge's event does not touch it
 * — so cancelling here has to call it as well, or mining diamond ore under Ala Loot on Fabric would
 * quietly stop giving experience while the same block on NeoForge still gives it.
 */
@Mixin(Block.class)
public abstract class BlockDropsMixin {

    @Inject(
            method = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;"
                    + "Lnet/minecraft/world/level/Level;"
                    + "Lnet/minecraft/core/BlockPos;"
                    + "Lnet/minecraft/world/level/block/entity/BlockEntity;"
                    + "Lnet/minecraft/world/entity/Entity;"
                    + "Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD"),
            cancellable = true)
    private static void alaloot$replaceBlockDrops(BlockState state, Level level, BlockPos pos,
                                                  BlockEntity blockEntity, Entity breaker,
                                                  ItemStack tool, CallbackInfo ci) {
        if (!(level instanceof ServerLevel serverLevel)) return;

        List<ItemStack> replacement = LootRules.blockBreakLoot(level, state, breaker);
        if (replacement == null) return;   // not our business — vanilla drops run untouched

        for (ItemStack stack : replacement) {
            serverLevel.addFreshEntity(LootRules.itemEntity(level,
                    pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack));
        }
        state.spawnAfterBreak(serverLevel, pos, tool, true);
        ci.cancel();
    }
}
