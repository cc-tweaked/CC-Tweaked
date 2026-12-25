// SPDX-FileCopyrightText: 2020 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package dan200.computercraft.data;

import com.mojang.serialization.Codec;
import dan200.computercraft.core.util.Nullability;
import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.BlockItemTagAppender;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.references.BlockItemId;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ItemTagsProvider;
import net.neoforged.neoforge.common.data.JsonCodecProvider;
import net.neoforged.neoforge.data.event.DatapackRegistrySets;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

@EventBusSubscriber
public final class ForgeDataProviders {
    private ForgeDataProviders() {
    }
    @SubscribeEvent
    public static void gather(GatherDataEvent.Client event) {
        var generator = event.getGenerator();
        var pack = generator.getVanillaPack(true);
        var registries = getRegistries(event);
        DataProviders.add(new GeneratorSinkImpl(generator, pack, registries.worldAndDimension(), registries.reloadable()));
    }

    @SuppressWarnings("unchecked")
    private static DatapackRegistrySets<CompletableFuture<HolderLookup.Provider>> getRegistries(GatherDataEvent event) {
        // FIXME(26.4): Evil, but I don't want to commit to NF's new datagen implementation.
        //  See https://github.com/neoforged/NeoForge/issues/3862
        try {
            var field = GatherDataEvent.class.getDeclaredField("registries");
            field.setAccessible(true);
            return Nullability.assertNonNull((DatapackRegistrySets<CompletableFuture<HolderLookup.Provider>>) field.get(event));
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to read registries", e);
        }
    }

    private record GeneratorSinkImpl(
        DataGenerator generator,
        DataGenerator.PackGenerator pack,
        CompletableFuture<HolderLookup.Provider> worldRegistries,
        CompletableFuture<HolderLookup.Provider> reloadableRegistries
    ) implements DataProviders.GeneratorSink {
        @Override
        public <T extends DataProvider> T add(DataProvider.Factory<T> factory) {
            return pack.addProvider(p -> new PrettyDataProvider<>(factory.create(p))).provider();
        }

        @Override
        public <T> void addFromCodec(String name, PackOutput.Target target, String directory, Codec<T> codec, Consumer<BiConsumer<Identifier, T>> output) {
            add(out -> new JsonCodecProvider<T>(out, target, directory, codec, worldRegistries()) {
                @Override
                protected void gather() {
                    output.accept(this::unconditional);
                }
            });
        }

        @Override
        public TagsProvider<Block> blockTags(Consumer<TagProvider.TagConsumer<Block>> tags) {
            return add(out -> new BlockTagsProvider(out, worldRegistries()) {
                @Override
                protected void addTags(HolderLookup.Provider registries) {
                    tags.accept(tag -> new BlockItemTagAppender<>(tag(tag)) {
                        @Override
                        protected ResourceKey<Block> convertElement(BlockItemId blockItemId) {
                            return blockItemId.block();
                        }
                    });
                }
            });
        }

        @Override
        public TagsProvider<Item> itemTags(Consumer<TagProvider.TagConsumer<Item>> tags) {
            return add(out -> new ItemTagsProvider(out, worldRegistries()) {
                @Override
                protected void addTags(HolderLookup.Provider registries) {
                    tags.accept(tag -> new BlockItemTagAppender<>(tag(tag)) {
                        @Override
                        protected ResourceKey<Item> convertElement(BlockItemId blockItemId) {
                            return blockItemId.item();
                        }
                    });
                }
            });
        }

        @Override
        public void addModels(Consumer<BlockModelGenerators> blocks, Consumer<ItemModelGenerators> items) {
            add(out -> new ModelProvider(out) {
                @Override
                protected void registerModels(BlockModelGenerators blockModels, ItemModelGenerators itemModels) {
                    blocks.accept(blockModels);
                    items.accept(itemModels);
                }
            });
        }

        @Override
        public DataProviders.GeneratorSink nestedDatapack(String name) {
            return new GeneratorSinkImpl(
                generator(),
                generator.getBuiltinDatapack(true, "../../../resourcepacks/" + name),
                worldRegistries(),
                reloadableRegistries()
            );
        }
    }
}
