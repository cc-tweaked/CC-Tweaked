package com.example.examplemod;

import com.example.examplemod.data.TurtleUpgradeProvider;
import dan200.computercraft.api.client.turtle.TurtleUpgradeModel;
import dan200.computercraft.core.util.Nullability;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.PackOutput;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.JsonCodecProvider;
import net.neoforged.neoforge.data.event.DatapackRegistrySets;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.concurrent.CompletableFuture;

/**
 * Data generators for the Forge version of our example mod.
 */
@EventBusSubscriber
public final class ForgeExampleModDataGenerator {
    private ForgeExampleModDataGenerator() {
    }

    @SubscribeEvent
    public static void gather(GatherDataEvent.Client event) {
        var pack = event.getGenerator().getVanillaPack(true);
        addTurtleUpgrades(pack, getRegistries(event).worldAndDimension());
    }

    // @start region=turtle_upgrades
    private static void addTurtleUpgrades(DataGenerator.PackGenerator pack, CompletableFuture<HolderLookup.Provider> registries) {
        TurtleUpgradeProvider.addTurtleUpgrades(pack, registries);
        pack.addProvider(o -> new JsonCodecProvider<>(o, PackOutput.Target.RESOURCE_PACK, TurtleUpgradeModel.SOURCE, TurtleUpgradeModel.CODEC, registries) {
            @Override
            protected void gather() {
                TurtleUpgradeProvider.addUpgradeModels(this::unconditional);
            }
        });
    }
    // @end region=turtle_upgrades

    @SuppressWarnings("unchecked")
    private static DatapackRegistrySets<CompletableFuture<HolderLookup.Provider>> getRegistries(GatherDataEvent event) {
        // FIXME(26.4): Evil, but I don't want to commit to NF's new datagen implementation until we know it won't change.
        //  See https://github.com/neoforged/NeoForge/issues/3862
        try {
            var field = GatherDataEvent.class.getDeclaredField("registries");
            field.setAccessible(true);
            return Nullability.assertNonNull((DatapackRegistrySets<CompletableFuture<HolderLookup.Provider>>) field.get(event));
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to read registries", e);
        }
    }
}
