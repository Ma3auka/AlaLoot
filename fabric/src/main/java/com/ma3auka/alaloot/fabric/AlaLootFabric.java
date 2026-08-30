package com.ma3auka.alaloot.fabric;

import com.ma3auka.alaloot.AlaLoot;
import com.ma3auka.alaloot.command.AlaLootCommand;
import com.ma3auka.alaloot.core.LootConfig;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Fabric entry point — the mirror image of the NeoForge one.
 *
 * <p>It is shorter than its NeoForge twin because the two drop hooks are not events here: Fabric
 * has none for loot, so they live in {@code fabric/mixin} and call the same shared rules directly.
 * What is left for this class is the config backend, the command and the server lifecycle.
 */
public final class AlaLootFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        FabricLoader loader = FabricLoader.getInstance();
        AlaLoot.init(
                new FabricConfigBackend(loader.getConfigDir().resolve(AlaLoot.MODID + ".json")),
                readVersion(loader));

        ServerLifecycleEvents.SERVER_STARTING.register(server -> {
            LootConfig.reload();
            AlaLoot.onServerStarting();
        });

        // Datapack reload is Fabric's moment to re-read the config file, matching NeoForge's config
        // reload event, so editing the file and running /reload takes effect on both loaders.
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) ->
                LootConfig.reload());

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                AlaLootCommand.register(dispatcher));
    }

    private static String readVersion(FabricLoader loader) {
        return loader.getModContainer(AlaLoot.MODID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString())
                .orElse("?");
    }
}
