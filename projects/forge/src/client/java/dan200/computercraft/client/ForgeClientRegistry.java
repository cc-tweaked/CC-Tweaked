// SPDX-FileCopyrightText: 2022 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package dan200.computercraft.client;

import com.google.common.reflect.TypeToken;
import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.client.turtle.TurtleUpgradeModel;
import dan200.computercraft.client.platform.ClientNetworkContextImpl;
import dan200.computercraft.client.platform.ForgeModelKey;
import dan200.computercraft.client.platform.ModelKey;
import dan200.computercraft.client.render.ExtendedItemFrameRenderState;
import dan200.computercraft.shared.network.NetworkMessages;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.feature.FeatureRenderer;
import net.minecraft.client.renderer.feature.FeatureRendererType;
import net.minecraft.client.renderer.feature.submit.SubmitNode;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.context.ContextKey;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterFeatureRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import net.neoforged.neoforge.client.model.standalone.UnbakedStandaloneModel;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.client.registries.NewClientRegistryEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Supplier;


/**
 * Registers textures and models for items.
 */
@EventBusSubscriber(modid = ComputerCraftAPI.MOD_ID, value = Dist.CLIENT)
public final class ForgeClientRegistry {
    static final ContextKey<ExtendedItemFrameRenderState> ITEM_FRAME_STATE = new ContextKey<>(Identifier.fromNamespaceAndPath(ComputerCraftAPI.MOD_ID, "item_frame"));

    private ForgeClientRegistry() {
    }

    @SubscribeEvent
    public static void registerRegistries(NewClientRegistryEvent event) {
        event.create(new RegistryBuilder<>(TurtleUpgradeModel.typeRegistry()));
    }

    @SubscribeEvent
    public static void registerNetwork(RegisterClientPayloadHandlersEvent event) {
        var context = new ClientNetworkContextImpl();
        for (var type : NetworkMessages.getClientbound()) {
            event.register(type.type(), (packet, ctx) -> ctx.enqueueWork(() -> packet.handle(context)));
        }
    }

    @SubscribeEvent
    public static void registerModels(ModelEvent.RegisterStandalone event) {
        // Load resources
        Queue<Runnable> tasks = new ArrayDeque<>();
        var state = ClientRegistry.gatherExtraModels(Minecraft.getInstance().getResourceManager(), tasks::add);
        Runnable task;
        while ((task = tasks.poll()) != null) task.run();

        ClientRegistry.registerExtraModels(new ClientRegistry.RegisterExtraModels() {
            @Override
            public <U, T> void register(ModelKey<T> key, U unbaked, BiConsumer<U, ResolvableModel.Resolver> resolve, BiFunction<U, ModelBaker, T> bake) {
                event.register(ForgeModelKey.key(key), new ModelWrapper<>(unbaked, resolve, bake));
            }
        }, state.resultNow());
    }

    @SubscribeEvent
    public static void registerRenderStateModifiers(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(new TypeToken<ItemFrameRenderer<?>>() {
        }, (e, s) -> {
            var data = s.getRenderData(ITEM_FRAME_STATE);
            if (data == null) s.setRenderData(ITEM_FRAME_STATE, data = new ExtendedItemFrameRenderState());
            data.setup(e.getItem());
        });
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        ClientRegistry.registerLayerDefinitions(event::registerLayerDefinition);
    }

    @SubscribeEvent
    public static void registerPictureInPictureRenderers(RegisterPictureInPictureRenderersEvent event) {
        ClientRegistry.registerPictureInPictureRenderers(event::register);
    }

    @SubscribeEvent
    public static void registerFeatureRenderers(RegisterFeatureRenderersEvent event) {
        ClientRegistry.registerFeatureRenderers(new ClientRegistry.RegisterFeatureRenderer() {
            @Override
            public <T extends SubmitNode> void register(FeatureRendererType<T> type, Supplier<FeatureRenderer<T>> renderer) {
                event.register(type, renderer.get());
            }
        });
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        ClientRegistry.register(new ClientRegistry.RegistryWriter() {
            @Override
            public <T> void register(ResourceKey<Registry<T>> registry, Identifier key, T factory) {
                event.register(registry, key, () -> factory);
            }
        });
    }

    private record ModelWrapper<U, T>(
        U model, BiConsumer<U, ResolvableModel.Resolver> resolve, BiFunction<U, ModelBaker, T> bake
    ) implements UnbakedStandaloneModel<T> {
        @Override
        public T bake(ModelBaker baker, ModelDebugName name) {
            return bake().apply(model(), baker);
        }

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
            resolve().accept(model(), resolver);
        }
    }
}
