package com.ma3auka.alaloot.neoforge;

import java.util.List;

import com.ma3auka.alaloot.AlaLoot;
import com.ma3auka.alaloot.command.AlaLootCommand;
import com.ma3auka.alaloot.core.LootConfig;
import com.ma3auka.alaloot.loot.LootRules;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;

/**
 * NeoForge entry point. Its whole job is to give the shared code a config backend and to translate
 * NeoForge's drop events into calls on {@link LootRules} — the behaviour itself lives in common/.
 *
 * <p>NeoForge is the loader with first-class events for this, so no mixin is needed here. Fabric
 * has no equivalent and reaches the same {@link LootRules} methods through mixins on the very
 * vanilla methods these events are fired from, which is what keeps the two jars behaving alike.
 */
@Mod(AlaLoot.MODID)
public final class AlaLootNeoForge {

    public AlaLootNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.SERVER, NeoForgeConfigBackend.SPEC);
        AlaLoot.init(new NeoForgeConfigBackend(), readVersion());

        // Config file read or edited: rebuild the shared snapshot.
        modEventBus.addListener((ModConfigEvent.Loading event) -> LootConfig.reload());
        modEventBus.addListener((ModConfigEvent.Reloading event) -> LootConfig.reload());

        IEventBus gameBus = NeoForge.EVENT_BUS;
        gameBus.addListener(AlaLootNeoForge::onLivingDrops);
        gameBus.addListener(AlaLootNeoForge::onBlockDrops);
        gameBus.addListener((ServerStartingEvent event) -> AlaLoot.onServerStarting());
        gameBus.addListener((RegisterCommandsEvent event) ->
                AlaLootCommand.register(event.getDispatcher()));
    }

    private static void onLivingDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        Level level = victim.level();
        List<ItemStack> replacement =
                LootRules.mobDeathLoot(level, victim, event.getSource().getEntity());
        if (replacement == null) return;

        event.getDrops().clear();
        for (ItemStack stack : replacement) {
            event.getDrops().add(LootRules.itemEntity(
                    level, victim.getX(), victim.getY() + 0.25, victim.getZ(), stack));
        }
    }

    private static void onBlockDrops(BlockDropsEvent event) {
        Level level = event.getLevel();
        List<ItemStack> replacement =
                LootRules.blockBreakLoot(level, event.getState(), event.getBreaker());
        if (replacement == null) return;

        List<ItemEntity> drops = event.getDrops();
        drops.clear();
        for (ItemStack stack : replacement) {
            drops.add(LootRules.itemEntity(level,
                    event.getPos().getX() + 0.5,
                    event.getPos().getY() + 0.5,
                    event.getPos().getZ() + 0.5,
                    stack));
        }
    }

    private static String readVersion() {
        return ModList.get().getModContainerById(AlaLoot.MODID)
                .map(container -> container.getModInfo().getVersion().toString())
                .orElse("?");
    }
}
