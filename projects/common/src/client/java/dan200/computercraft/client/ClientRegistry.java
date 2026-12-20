// Copyright Daniel Ratcliffe, 2011-2022. Do not distribute without permission.
//
// SPDX-License-Identifier: LicenseRef-CCPL

package dan200.computercraft.client;

import dan200.computercraft.api.client.StandaloneModel;
import dan200.computercraft.api.client.turtle.BasicUpgradeModel;
import dan200.computercraft.api.client.turtle.ItemUpgradeModel;
import dan200.computercraft.api.client.turtle.SelectUpgradeModel;
import dan200.computercraft.api.client.turtle.TurtleUpgradeModel;
import dan200.computercraft.client.gui.*;
import dan200.computercraft.client.item.colour.PocketComputerLight;
import dan200.computercraft.client.item.model.TurtleOverlayModel;
import dan200.computercraft.client.item.properties.PocketComputerStateProperty;
import dan200.computercraft.client.item.properties.TurtleShowElfOverlay;
import dan200.computercraft.client.model.LecternBookModel;
import dan200.computercraft.client.model.LecternPocketModel;
import dan200.computercraft.client.model.LecternPrintoutModel;
import dan200.computercraft.client.platform.ClientPlatformHelper;
import dan200.computercraft.client.platform.ModelKey;
import dan200.computercraft.client.render.CustomLecternRenderer;
import dan200.computercraft.client.render.TurtleBlockEntityRenderer;
import dan200.computercraft.client.render.monitor.MonitorBlockEntityRenderer;
import dan200.computercraft.client.turtle.TurtleOverlay;
import dan200.computercraft.client.turtle.TurtleOverlayManager;
import dan200.computercraft.client.turtle.TurtleShulkerModel;
import dan200.computercraft.client.turtle.TurtleUpgradeModelManager;
import dan200.computercraft.shared.ModRegistry;
import dan200.computercraft.shared.computer.inventory.ComputerMenuWithoutInventory;
import dan200.computercraft.shared.platform.RegistryEntry;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.FeatureRenderer;
import net.minecraft.client.renderer.feature.FeatureRendererType;
import net.minecraft.client.renderer.feature.submit.SubmitNode;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.cuboid.MissingCuboidModel;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Supplier;

/**
 * Registers client-side objects, such as {@link BlockEntityRendererProvider}s and
 * {@link MenuScreens.ScreenConstructor}.
 * <p>
 * The functions in this class should be called from a loader-specific class.
 *
 * @see ModRegistry The common registry for actual game objects.
 */
public final class ClientRegistry {
    private ClientRegistry() {
    }

    private static final Map<Identifier, ModelKey<StandaloneModel>> models = new ConcurrentHashMap<>();

    public static ModelKey<StandaloneModel> getModel(Identifier model) {
        return models.computeIfAbsent(model, m -> ClientPlatformHelper.get().createModelKey(m::toString));
    }

    public static StandaloneModel getModel(ModelManager manager, Identifier modelId) {
        var model = getModel(modelId).get(manager);
        if (model != null) return model;

        return Objects.requireNonNull(getModel(MissingCuboidModel.LOCATION).get(manager));
    }

    public interface RegistryWriter {
        <T> void register(ResourceKey<Registry<T>> registry, Identifier key, T factory);

        default <T extends BlockEntity, S extends BlockEntityRenderState> void register(
            RegistryEntry<BlockEntityType<T>> blockEntity, BlockEntityRendererProvider<T, S> factory
        ) {
            register(ClientRegistries.BLOCK_ENTITY_RENDERER, blockEntity.id(), factory);
        }

        default <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void register(
            RegistryEntry<MenuType<M>> blockEntity, MenuScreens.ScreenConstructor<M, U> factory
        ) {
            register(ClientRegistries.MENU_SCREEN, blockEntity.id(), factory);
        }
    }

    /**
     * Register any client-side objects which don't have to be done on the main thread.
     *
     * @param registries The registries to write to.
     */
    public static void register(RegistryWriter registries) {
        // Block Entity Renderers
        registries.register(ModRegistry.BlockEntities.MONITOR_NORMAL, MonitorBlockEntityRenderer::new);
        registries.register(ModRegistry.BlockEntities.MONITOR_ADVANCED, MonitorBlockEntityRenderer::new);
        registries.register(ModRegistry.BlockEntities.TURTLE_NORMAL, TurtleBlockEntityRenderer::new);
        registries.register(ModRegistry.BlockEntities.TURTLE_ADVANCED, TurtleBlockEntityRenderer::new);
        registries.register(ModRegistry.BlockEntities.LECTERN, CustomLecternRenderer::new);

        // Menu Screens
        registries.<ComputerMenuWithoutInventory, ComputerScreen<ComputerMenuWithoutInventory>>register(ModRegistry.Menus.COMPUTER, ComputerScreen::new);
        registries.<ComputerMenuWithoutInventory, NoTermComputerScreen<ComputerMenuWithoutInventory>>register(ModRegistry.Menus.POCKET_COMPUTER_NO_TERM, NoTermComputerScreen::new);
        registries.register(ModRegistry.Menus.POCKET_COMPUTER_LECTERN, PocketComputerLecternScreen::new);
        registries.register(ModRegistry.Menus.TURTLE, TurtleScreen::new);
        registries.register(ModRegistry.Menus.PRINTER, PrinterScreen::new);
        registries.register(ModRegistry.Menus.DISK_DRIVE, DiskDriveScreen::new);
        registries.register(ModRegistry.Menus.PRINTOUT, PrintoutScreen::new);

        // Debug Screen Entries
        registries.register(ClientRegistries.DEBUG_SCREEN_ENTRY, LookingAtBlockEntityDebugEntry.ID, LookingAtBlockEntityDebugEntry.create());

        // Item Models
        registries.register(ClientRegistries.ITEM_MODEL_TYPE, TurtleOverlayModel.ID, TurtleOverlayModel.CODEC);
        registries.register(ClientRegistries.ITEM_MODEL_TYPE, dan200.computercraft.client.item.model.TurtleUpgradeModel.ID, dan200.computercraft.client.item.model.TurtleUpgradeModel.CODEC);

        // Item model types
        registries.register(ClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE, PocketComputerStateProperty.ID, PocketComputerStateProperty.TYPE);

        // Item model conditions
        registries.register(ClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, TurtleShowElfOverlay.ID, TurtleShowElfOverlay.CODEC);

        // Item tints
        registries.register(ClientRegistries.ITEM_TINT_SOURCE_TYPE, PocketComputerLight.ID, PocketComputerLight.CODEC);

        // Turtle upgrade models.
        registries.register(TurtleUpgradeModel.typeRegistry(), BasicUpgradeModel.ID, BasicUpgradeModel.CODEC);
        registries.register(TurtleUpgradeModel.typeRegistry(), ItemUpgradeModel.ID, ItemUpgradeModel.CODEC);
        registries.register(TurtleUpgradeModel.typeRegistry(), SelectUpgradeModel.ID, SelectUpgradeModel.CODEC);
        registries.register(TurtleUpgradeModel.typeRegistry(), TurtleShulkerModel.ID, TurtleShulkerModel.CODEC);
    }

    private static final Identifier[] EXTRA_MODELS = {
        TurtleOverlay.ELF_MODEL,
        TurtleBlockEntityRenderer.NORMAL_TURTLE_MODEL,
        TurtleBlockEntityRenderer.ADVANCED_TURTLE_MODEL,
        TurtleBlockEntityRenderer.COLOUR_TURTLE_MODEL,
        MissingCuboidModel.LOCATION,
    };

    /**
     * Additional models to load.
     *
     * @param turtleOverlays The unbaked turtle models.
     * @param turtleUpgrades The unbaked turtle upgrades.
     * @see #gatherExtraModels(ResourceManager, Executor)
     * @see #registerExtraModels(RegisterExtraModels, ExtraModels)
     */
    public record ExtraModels(
        Map<Identifier, TurtleOverlay.Unbaked> turtleOverlays,
        Map<Identifier, TurtleUpgradeModel.Unbaked> turtleUpgrades
    ) {
    }

    /**
     * Gather the list of extra models to load.
     *
     * @param resources The current resource manager.
     * @param executor  The executor to schedule loading on.
     * @return A promise which contains our extra models.
     */
    public static CompletableFuture<ExtraModels> gatherExtraModels(ResourceManager resources, Executor executor) {
        var turtleOverlays = TurtleOverlayManager.loader().load(resources, executor);
        var turtleUpgrades = TurtleUpgradeModelManager.loader().load(resources, executor);
        return turtleOverlays.thenCombine(turtleUpgrades, ExtraModels::new);
    }

    /**
     * A callback used to register a model for a {@link ModelKey}.
     */
    public interface RegisterExtraModels {
        default <U extends ResolvableModel, T> void register(ModelKey<T> key, U unbaked, BiFunction<U, ModelBaker, T> bake) {
            register(key, unbaked, ResolvableModel::resolveDependencies, bake);
        }

        /**
         * Register an extra model.
         * <p>
         * This accepts functions to resolve dependencies and bake the model. While this would be conceptually nicer as
         * an interface, it would require multiple adaptors to convert between "upgrade model", "a"bstract model" and
         * "platform-specific model", so working with functions is cleaner.
         *
         * @param key     The model key for this model.
         * @param unbaked The unbaked model.
         * @param resolve The function to resolve dependencies for this model.
         * @param bake    The function to bake this model.
         * @param <U>     The type of unbaked model.
         * @param <T>     The type of baked model.
         */
        <U, T> void register(ModelKey<T> key, U unbaked, BiConsumer<U, ResolvableModel.Resolver> resolve, BiFunction<U, ModelBaker, T> bake);
    }

    public static void registerExtraModels(RegisterExtraModels register, ExtraModels models) {
        for (var model : EXTRA_MODELS) {
            register.register(getModel(model), model, (id, r) -> r.markDependency(id), StandaloneModel::of);
        }
        TurtleOverlayManager.loader().register(register, models.turtleOverlays());
        TurtleUpgradeModelManager.loader().register(register, models.turtleUpgrades());
    }

    public static void registerLayerDefinitions(BiConsumer<ModelLayerLocation, Supplier<LayerDefinition>> register) {
        register.accept(LecternBookModel.LAYER, LecternBookModel::createLayer);
        register.accept(LecternPrintoutModel.LAYER, LecternPrintoutModel::createLayer);
        register.accept(LecternPocketModel.LAYER, LecternPocketModel::createLayer);
    }

    public interface RegisterPictureInPictureRenderer {
        <T extends PictureInPictureRenderState> void register(Class<T> state, Supplier<PictureInPictureRenderer<T>> factory);
    }

    public static void registerPictureInPictureRenderers(RegisterPictureInPictureRenderer register) {
        register.register(PrintoutScreen.PrintoutRenderState.class, PrintoutScreen.PrintoutPictureRenderer::new);
    }

    public interface RegisterFeatureRenderer {
        <T extends SubmitNode> void register(FeatureRendererType<T> type, Supplier<FeatureRenderer<T>> renderer);
    }

    public static void registerFeatureRenderers(RegisterFeatureRenderer register) {
        register.register(MonitorBlockEntityRenderer.MonitorFeatureRenderer.TYPE, MonitorBlockEntityRenderer.MonitorFeatureRenderer::new);
    }
}
