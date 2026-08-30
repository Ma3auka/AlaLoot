package com.ma3auka.alaloot.loot;

import java.util.ArrayList;
import java.util.List;

import com.ma3auka.alaloot.core.BlockCategory;
import com.ma3auka.alaloot.core.LootConfig;
import com.ma3auka.alaloot.core.LootEligibility;
import com.ma3auka.alaloot.core.LootSettings;
import com.ma3auka.alaloot.util.BlockCategoryHelper;
import com.ma3auka.alaloot.util.DropChance;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What AlaLoot actually does when something dies or breaks — the whole behaviour of the mod, and
 * the only copy of it.
 *
 * <p>Both loaders call in here and get back the same answer: a list of stacks that replaces the
 * vanilla drops, or {@code null} meaning "not our business, let vanilla run". NeoForge reaches this
 * point through {@code LivingDropsEvent} / {@code BlockDropsEvent}; Fabric, which has no equivalent
 * events, reaches it through mixins on the very methods those events are fired from. The decision
 * is identical either way, which is the only reason the two jars can be called the same mod.
 *
 * <p>Note that an empty list is not the same as {@code null}: an empty list means AlaLoot took over
 * and the roll produced nothing, so the mob or block drops nothing at all. That is the intended
 * "loot roulette" feel — a losing roll costs you the vanilla drop.
 */
public final class LootRules {

    /** XP granted for a mob kill, win or lose, so levels keep climbing and so do the odds. */
    public static final int MOB_XP_REWARD = 30;
    /** XP granted for a block break, win or lose. */
    public static final int BLOCK_XP_REWARD = 1;
    /** Chance that a losing mob roll still hands over a nearly broken tool. */
    public static final double CURSE_CHANCE = 0.05;

    private static final Item[] CURSE_TOOLS = {
        Items.WOODEN_SWORD,   Items.WOODEN_PICKAXE,   Items.WOODEN_AXE,   Items.WOODEN_SHOVEL,   Items.WOODEN_HOE,
        Items.STONE_SWORD,    Items.STONE_PICKAXE,    Items.STONE_AXE,    Items.STONE_SHOVEL,    Items.STONE_HOE,
        Items.IRON_SWORD,     Items.IRON_PICKAXE,     Items.IRON_AXE,     Items.IRON_SHOVEL,     Items.IRON_HOE,
        Items.GOLDEN_SWORD,   Items.GOLDEN_PICKAXE,   Items.GOLDEN_AXE,   Items.GOLDEN_SHOVEL,   Items.GOLDEN_HOE,
        Items.DIAMOND_SWORD,  Items.DIAMOND_PICKAXE,  Items.DIAMOND_AXE,  Items.DIAMOND_SHOVEL,  Items.DIAMOND_HOE,
        Items.NETHERITE_SWORD, Items.NETHERITE_PICKAXE, Items.NETHERITE_AXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_HOE
    };

    private LootRules() {}

    /**
     * Replacement drops for a mob killed by a player, or {@code null} to leave vanilla loot alone.
     *
     * <p>Grants the kill XP as a side effect, because that happens on exactly the paths that return
     * a list and nowhere else.
     *
     * @param killer whatever dealt the killing blow; anything other than a player is ignored
     */
    public static List<ItemStack> mobDeathLoot(Level level, LivingEntity victim, Entity killer) {
        if (level.isClientSide()) return null;
        if (!(killer instanceof Player player)) return null;

        LootSettings settings = LootConfig.get();
        if (!settings.enabled()) return null;

        ItemStack bossReward = BossLoot.payout(victim, settings);
        if (bossReward != null) {
            grantXp(player, MOB_XP_REWARD);
            return List.of(bossReward);
        }

        Identifier mobId = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType());
        if (!LootEligibility.mobLootReplaced(settings, mobId == null ? null : mobId.toString())) return null;

        RandomSource random = level.getRandom();
        List<ItemStack> drops = new ArrayList<>(1);
        if (rollWins(random, player)) {
            ItemStack stack = ItemPool.randomStack(random);
            if (!stack.isEmpty()) drops.add(stack);
        } else if (random.nextDouble() < CURSE_CHANCE) {
            drops.add(cursedTool(random));
        }
        grantXp(player, MOB_XP_REWARD);
        return drops;
    }

    /**
     * Replacement drops for a block broken by a player, or {@code null} to leave vanilla drops
     * alone. Grants the break XP as a side effect.
     *
     * @param breaker whatever broke the block; anything other than a player is ignored
     */
    public static List<ItemStack> blockBreakLoot(Level level, BlockState state, Entity breaker) {
        if (level.isClientSide()) return null;
        if (!(breaker instanceof Player player)) return null;

        LootSettings settings = LootConfig.get();
        Identifier blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        BlockCategory category = BlockCategoryHelper.classify(state);
        if (!LootEligibility.blockLootReplaced(settings, blockId == null ? null : blockId.toString(), category)) {
            return null;
        }

        RandomSource random = level.getRandom();
        List<ItemStack> drops = new ArrayList<>(1);
        if (rollWins(random, player)) {
            ItemStack stack = ItemPool.randomStack(random);
            if (!stack.isEmpty()) drops.add(stack);
        }
        grantXp(player, BLOCK_XP_REWARD);
        return drops;
    }

    /** The chance this player currently rolls at, as a fraction — what {@code /alaloot stats} shows. */
    public static double currentChance(Player player) {
        return player == null ? 0.0 : DropChance.forLevel(player.experienceLevel);
    }

    /**
     * Wraps a stack in a ready-to-drop item entity.
     *
     * <p>Shared so both loaders spawn drops with the same pick-up delay: without it the item can be
     * collected on the same tick it appears, which on a block break means it flies straight back
     * into the inventory of a player who has not stopped mining yet.
     */
    public static ItemEntity itemEntity(Level level, double x, double y, double z, ItemStack stack) {
        ItemEntity entity = new ItemEntity(level, x, y, z, stack);
        entity.setDefaultPickUpDelay();
        return entity;
    }

    private static boolean rollWins(RandomSource random, Player player) {
        double chance = currentChance(player);
        return chance > 0.0 && random.nextDouble() < chance;
    }

    private static ItemStack cursedTool(RandomSource random) {
        ItemStack stack = new ItemStack(CURSE_TOOLS[random.nextInt(CURSE_TOOLS.length)]);
        stack.setDamageValue(stack.getMaxDamage() - 1);
        return stack;
    }

    private static void grantXp(Player player, int amount) {
        player.giveExperiencePoints(amount);
    }
}
