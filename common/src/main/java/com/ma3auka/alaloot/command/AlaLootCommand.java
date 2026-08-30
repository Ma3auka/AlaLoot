package com.ma3auka.alaloot.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.ma3auka.alaloot.core.BlockCategory;
import com.ma3auka.alaloot.core.ConfigOption;
import com.ma3auka.alaloot.core.LootConfig;
import com.ma3auka.alaloot.core.LootSettings;
import com.ma3auka.alaloot.loot.ItemPool;
import com.ma3auka.alaloot.loot.LootRules;
import com.ma3auka.alaloot.util.BlockCategoryHelper;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * The {@code /alaloot} command tree.
 *
 * <p>Built entirely on vanilla Brigadier and the vanilla permission set, so one registration works
 * on both loaders — each entry point only has to hand it a dispatcher.
 */
public final class AlaLootCommand {

    private static final SuggestionProvider<CommandSourceStack> BLACKLIST_TYPES = (ctx, b) -> {
        for (String s : new String[]{"mob", "block", "item", "mod"}) b.suggest(s);
        return b.buildFuture();
    };
    private static final SuggestionProvider<CommandSourceStack> TOGGLE_TARGETS = (ctx, b) -> {
        for (String s : new String[]{"mob", "block", "boss"}) b.suggest(s);
        return b.buildFuture();
    };

    private AlaLootCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("alaloot")
            .then(Commands.literal("reload")
                .requires(s -> s.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .executes(AlaLootCommand::cmdReload))
            .then(Commands.literal("stats").executes(AlaLootCommand::cmdStats))
            .then(Commands.literal("info").executes(AlaLootCommand::cmdInfo))
            .then(Commands.literal("toggle")
                .requires(s -> s.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .then(Commands.argument("target", StringArgumentType.word())
                    .suggests(TOGGLE_TARGETS)
                    .executes(AlaLootCommand::cmdToggle)))
            .then(Commands.literal("blacklist")
                .requires(s -> s.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
                .then(Commands.literal("add")
                    .then(Commands.argument("type", StringArgumentType.word())
                        .suggests(BLACKLIST_TYPES)
                        .then(Commands.argument("id", StringArgumentType.greedyString())
                            .executes(ctx -> cmdBlacklist(ctx, true)))))
                .then(Commands.literal("remove")
                    .then(Commands.argument("type", StringArgumentType.word())
                        .suggests(BLACKLIST_TYPES)
                        .then(Commands.argument("id", StringArgumentType.greedyString())
                            .executes(ctx -> cmdBlacklist(ctx, false))))));
        dispatcher.register(root);
    }

    private static int cmdReload(CommandContext<CommandSourceStack> ctx) {
        LootConfig.reload();
        ItemPool.invalidate();
        ctx.getSource().sendSuccess(() -> tr("commands.alaloot.reload.success"), true);
        return 1;
    }

    private static int cmdStats(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendFailure(tr("commands.alaloot.error.player_only"));
            return 0;
        }
        int level = player.experienceLevel;
        double chance = LootRules.currentChance(player) * 100;
        int poolSize = ItemPool.size();

        ctx.getSource().sendSuccess(() -> tr("commands.alaloot.stats.header").withStyle(ChatFormatting.GOLD), false);
        ctx.getSource().sendSuccess(() -> tr("commands.alaloot.stats.level", level), false);
        ctx.getSource().sendSuccess(() -> tr("commands.alaloot.stats.chance",
                String.format("%.0f", chance)), false);
        ctx.getSource().sendSuccess(() -> tr("commands.alaloot.stats.pool", poolSize), false);
        ctx.getSource().sendSuccess(() -> tr("commands.alaloot.stats.curse",
                String.format("%.0f", LootRules.CURSE_CHANCE * 100)), false);
        return 1;
    }

    private static int cmdInfo(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) {
            ctx.getSource().sendFailure(tr("commands.alaloot.error.player_only"));
            return 0;
        }
        ItemStack held = player.getMainHandItem();
        if (!held.isEmpty()) {
            Component itemName = held.getHoverName();
            ctx.getSource().sendSuccess(() -> tr("commands.alaloot.info.held", itemName), false);
        } else {
            ctx.getSource().sendSuccess(() -> tr("commands.alaloot.info.held_empty"), false);
        }

        HitResult hr = player.pick(8.0, 1.0f, false);
        if (hr instanceof BlockHitResult bhr && hr.getType() == HitResult.Type.BLOCK) {
            BlockPos pos = bhr.getBlockPos();
            BlockState state = player.level().getBlockState(pos);
            BlockCategory cat = BlockCategoryHelper.classify(state);
            Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            ctx.getSource().sendSuccess(() ->
                    tr("commands.alaloot.info.block",
                            Component.literal(String.valueOf(id)),
                            categoryComponent(cat)), false);
        } else {
            ctx.getSource().sendSuccess(() -> tr("commands.alaloot.info.no_block"), false);
        }
        return 1;
    }

    private static int cmdToggle(CommandContext<CommandSourceStack> ctx) {
        String target = StringArgumentType.getString(ctx, "target");
        LootSettings settings = LootConfig.get();
        ConfigOption option = switch (target) {
            case "mob" -> ConfigOption.ENABLE_MOB_DROP;
            case "block" -> ConfigOption.ENABLE_BLOCK_DROP;
            case "boss" -> ConfigOption.ENABLE_BOSS_DROPS;
            default -> null;
        };
        if (option == null) {
            ctx.getSource().sendFailure(tr("commands.alaloot.toggle.unknown", target));
            return 0;
        }
        boolean newValue = !switch (target) {
            case "mob" -> settings.mobDrops();
            case "block" -> settings.blockDrops();
            default -> settings.bossDrops();
        };
        LootConfig.set(option, newValue);
        ctx.getSource().sendSuccess(() -> tr("commands.alaloot.toggle.set", target,
                Component.literal(String.valueOf(newValue))
                        .withStyle(newValue ? ChatFormatting.GREEN : ChatFormatting.RED)), true);
        return 1;
    }

    private static int cmdBlacklist(CommandContext<CommandSourceStack> ctx, boolean add) {
        String type = StringArgumentType.getString(ctx, "type");
        String id = StringArgumentType.getString(ctx, "id").trim();

        ConfigOption option = switch (type) {
            case "mob" -> ConfigOption.MOB_BLACKLIST;
            case "block" -> ConfigOption.BLOCK_BLACKLIST;
            case "item" -> ConfigOption.ITEM_DROP_BLACKLIST;
            case "mod" -> ConfigOption.MOD_BLACKLIST;
            default -> null;
        };
        if (option == null) {
            ctx.getSource().sendFailure(tr("commands.alaloot.blacklist.unknown_type", type));
            return 0;
        }

        List<String> entries = new ArrayList<>(currentList(LootConfig.get(), option));
        if (add) {
            if (entries.contains(id)) {
                ctx.getSource().sendFailure(tr("commands.alaloot.blacklist.already", id));
                return 0;
            }
            entries.add(id);
        } else if (!entries.remove(id)) {
            ctx.getSource().sendFailure(tr("commands.alaloot.blacklist.not_found", id));
            return 0;
        }

        // Writes the file and bumps the config generation, which is what makes the item pool
        // rebuild itself — an item banned here stops dropping without a reload.
        LootConfig.set(option, entries);
        ctx.getSource().sendSuccess(() -> tr(add
                ? "commands.alaloot.blacklist.added"
                : "commands.alaloot.blacklist.removed", type, id), true);
        return 1;
    }

    private static Set<String> currentList(LootSettings settings, ConfigOption option) {
        if (option == ConfigOption.MOB_BLACKLIST) return settings.mobBlacklist();
        if (option == ConfigOption.BLOCK_BLACKLIST) return settings.blockBlacklist();
        if (option == ConfigOption.ITEM_DROP_BLACKLIST) return settings.itemDropBlacklist();
        return settings.modBlacklist();
    }

    private static MutableComponent tr(String key, Object... args) {
        return Component.translatable(key, args);
    }

    private static Component categoryComponent(BlockCategory c) {
        return tr("alaloot.category." + c.name().toLowerCase());
    }
}
