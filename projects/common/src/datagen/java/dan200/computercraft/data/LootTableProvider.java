// SPDX-FileCopyrightText: 2020 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package dan200.computercraft.data;

import dan200.computercraft.shared.CommonHooks;
import dan200.computercraft.shared.ModRegistry;
import dan200.computercraft.shared.data.BlockNamedEntityLootCondition;
import dan200.computercraft.shared.data.HasComputerIdLootCondition;
import dan200.computercraft.shared.data.PlayerCreativeLootCondition;
import dan200.computercraft.shared.peripheral.modem.wired.CableBlock;
import dan200.computercraft.shared.peripheral.modem.wired.CableModemVariant;
import net.minecraft.advancements.predicates.BlockPredicate;
import net.minecraft.advancements.predicates.StatePropertiesPredicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.loot.LootTableProvider.SubProviderEntry;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.AnyOfCondition;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchBlock;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;

import java.util.List;
import java.util.function.Supplier;

final class LootTableProvider {
    private LootTableProvider() {
    }

    public static List<SubProviderEntry> getTables() {
        return List.of(
            new SubProviderEntry(c -> () -> LootTableProvider.registerBlocks(c), LootContextParamSets.BLOCK),
            new SubProviderEntry(c -> () -> LootTableProvider.registerGeneric(c), LootContextParamSets.ALL_PARAMS)
        );
    }

    private static void registerBlocks(LootTableSubProvider.Context add) {
        namedBlockDrop(add, ModRegistry.Blocks.DISK_DRIVE);
        selfDrop(add, ModRegistry.Blocks.MONITOR_NORMAL);
        selfDrop(add, ModRegistry.Blocks.MONITOR_ADVANCED);
        namedBlockDrop(add, ModRegistry.Blocks.PRINTER);
        selfDrop(add, ModRegistry.Blocks.SPEAKER);
        selfDrop(add, ModRegistry.Blocks.WIRED_MODEM_FULL);
        selfDrop(add, ModRegistry.Blocks.WIRELESS_MODEM_NORMAL);
        selfDrop(add, ModRegistry.Blocks.WIRELESS_MODEM_ADVANCED);
        selfDrop(add, ModRegistry.Blocks.REDSTONE_RELAY);

        computerDrop(add, ModRegistry.Blocks.COMPUTER_NORMAL);
        computerDrop(add, ModRegistry.Blocks.COMPUTER_ADVANCED);
        computerDrop(add, ModRegistry.Blocks.COMPUTER_COMMAND);
        computerDrop(add, ModRegistry.Blocks.TURTLE_NORMAL);
        computerDrop(add, ModRegistry.Blocks.TURTLE_ADVANCED);

        blockDrop(add, ModRegistry.Blocks.LECTERN, LootItem.lootTableItem(Items.LECTERN), ExplosionCondition.survivesExplosion());

        add.accept(ModRegistry.Blocks.CABLE.get().getLootTable().orElseThrow(), LootTable
            .lootTable()
            .withPool(LootPool.lootPool()
                .setRolls(ContextIntProviders.exactly(1))
                .add(LootItem.lootTableItem(ModRegistry.Items.CABLE.get()))
                .when(ExplosionCondition.survivesExplosion())
                .when(MatchBlock.blockMatches(BlockPredicate.Builder.block().of(BuiltInRegistries.BLOCK, ModRegistry.Blocks.CABLE.get())
                    .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(CableBlock.CABLE, true))
                ))
            )
            .withPool(LootPool.lootPool()
                .setRolls(ContextIntProviders.exactly(1))
                .add(LootItem.lootTableItem(ModRegistry.Items.WIRED_MODEM.get()))
                .when(ExplosionCondition.survivesExplosion())
                .when(MatchBlock.blockMatches(BlockPredicate.Builder.block().of(BuiltInRegistries.BLOCK, ModRegistry.Blocks.CABLE.get())
                        .setProperties(StatePropertiesPredicate.Builder.properties().hasProperty(CableBlock.MODEM, CableModemVariant.None)))
                    .invert()
                )
            ));
    }

    private static void registerGeneric(LootTableSubProvider.Context add) {
        add.accept(CommonHooks.TREASURE_DISK_LOOT, LootTable.lootTable());
    }

    private static void selfDrop(LootTableSubProvider.Context add, Supplier<? extends Block> wrapper) {
        blockDrop(add, wrapper, LootItem.lootTableItem(wrapper.get()), ExplosionCondition.survivesExplosion());
    }

    private static void namedBlockDrop(LootTableSubProvider.Context add, Supplier<? extends Block> wrapper) {
        blockDrop(
            add, wrapper,
            LootItem.lootTableItem(wrapper.get()).apply(
                CopyComponentsFunction.copyComponentsFromBlockEntity(LootContextParams.BLOCK_ENTITY)
                    .include(DataComponents.CUSTOM_NAME)
            ),
            ExplosionCondition.survivesExplosion()
        );
    }

    private static void computerDrop(LootTableSubProvider.Context add, Supplier<? extends Block> block) {
        blockDrop(
            add, block,
            LootItem.lootTableItem(block.get()).apply(CopyComponentsFunction.copyComponentsFromBlockEntity(LootContextParams.BLOCK_ENTITY)),
            AnyOfCondition.anyOf(
                BlockNamedEntityLootCondition.BUILDER,
                HasComputerIdLootCondition.BUILDER,
                PlayerCreativeLootCondition.BUILDER.invert()
            )
        );
    }

    private static void blockDrop(
        LootTableSubProvider.Context add, Supplier<? extends Block> wrapper,
        LootPoolEntryContainer.Builder<?> drop,
        LootItemCondition.Builder condition
    ) {
        var block = wrapper.get();
        add.accept(block.getLootTable().orElseThrow(), LootTable
            .lootTable()
            .withPool(LootPool.lootPool()
                .setRolls(ContextIntProviders.exactly(1))
                .add(drop)
                .when(condition)
            )
        );
    }
}
