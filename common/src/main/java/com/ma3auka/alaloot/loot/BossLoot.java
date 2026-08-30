package com.ma3auka.alaloot.loot;

import com.ma3auka.alaloot.core.BossPayout;
import com.ma3auka.alaloot.core.LootSettings;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Turns a boss kill into its fixed reward stack. The branching lives in {@link BossPayout}; what is
 * here is only the mapping between game classes and that decision.
 */
public final class BossLoot {

    private BossLoot() {}

    /**
     * The fixed payout for this kill, or {@code null} when the entity is not a paying boss — either
     * because it is an ordinary mob or because its payout is switched off, in which case the caller
     * treats it as an ordinary mob.
     */
    public static ItemStack payout(LivingEntity entity, LootSettings settings) {
        BossPayout.Kind kind = kindOf(entity);
        if (kind == null) return null;
        int size = BossPayout.stackSize(settings, kind);
        if (size <= 0) return null;
        return new ItemStack(rewardItem(kind), size);
    }

    private static BossPayout.Kind kindOf(LivingEntity entity) {
        if (entity instanceof EnderDragon) return BossPayout.Kind.ENDER_DRAGON;
        if (entity instanceof WitherBoss) return BossPayout.Kind.WITHER;
        if (entity instanceof Warden) return BossPayout.Kind.WARDEN;
        // Checked after Warden because ElderGuardian is a Guardian subclass, not a Warden one —
        // order matters only among classes that extend each other, and these four do not.
        if (entity instanceof ElderGuardian) return BossPayout.Kind.ELDER_GUARDIAN;
        return null;
    }

    private static Item rewardItem(BossPayout.Kind kind) {
        return switch (kind) {
            case ENDER_DRAGON -> Items.DRAGON_EGG;
            case WITHER -> Items.NETHER_STAR;
            case WARDEN -> Items.DIAMOND;
            case ELDER_GUARDIAN -> Items.SPONGE;
        };
    }
}
