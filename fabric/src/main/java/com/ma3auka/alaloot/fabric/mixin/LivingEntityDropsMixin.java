package com.ma3auka.alaloot.fabric.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.ma3auka.alaloot.loot.LootRules;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Fabric's stand-in for NeoForge's {@code LivingDropsEvent}.
 *
 * <p>Why this exists: the Fabric API has no event for mob loot at all — {@code LootTableEvents}
 * edits tables before they roll, which cannot express "replace whatever this mob would have dropped
 * with one random item from the whole registry". So the mod injects into the very method NeoForge
 * fires its event from, which is what makes the two loaders agree.
 *
 * <p>Vanilla {@code dropAllDeathLoot} does four things in a row: loot table, custom death loot,
 * equipment, experience. NeoForge's event covers the first three as one collection — the mod clears
 * it — and leaves experience alone. Cancelling here therefore has to hand the experience back by
 * hand, or every mob killed under Ala Loot on Fabric would give none, while the same kill on
 * NeoForge gives the usual amount.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityDropsMixin {

    @Shadow
    protected abstract void dropExperience(ServerLevel level, Entity killer);

    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
    private void alaloot$replaceDeathLoot(ServerLevel level, DamageSource source, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        List<ItemStack> replacement = LootRules.mobDeathLoot(level, self, source.getEntity());
        if (replacement == null) return;   // not our business — vanilla loot runs untouched

        for (ItemStack stack : replacement) {
            level.addFreshEntity(LootRules.itemEntity(
                    level, self.getX(), self.getY() + 0.25, self.getZ(), stack));
        }
        this.dropExperience(level, source.getEntity());
        ci.cancel();
    }
}
