// SPDX-FileCopyrightText: 2025 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package dan200.computercraft.client.gui;

import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.turtle.TurtleSide;
import dan200.computercraft.shared.ModRegistry;
import dan200.computercraft.shared.peripheral.monitor.MonitorBlockEntity;
import dan200.computercraft.shared.platform.RegistryEntry;
import dan200.computercraft.shared.turtle.blocks.TurtleBlockEntity;
import net.minecraft.client.gui.components.debug.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.HitResult;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * A {@link DebugScreenEntry} that provides information about the currently looked at block entity.
 */
public final class LookingAtBlockEntityDebugEntry extends DebugEntryLookingAt {
    public static final Identifier ID = Identifier.fromNamespaceAndPath(ComputerCraftAPI.MOD_ID, "looking_at_block_entity");
    private static final DebugGroup GROUP = DebugGroups.LOOKING_AT_BLOCK;

    private final Map<ResourceKey<BlockEntityType<?>>, BiConsumer<DebugScreenDisplayer, BlockEntity>> blockEntityEmitters = new HashMap<>();

    private LookingAtBlockEntityDebugEntry() {
    }

    @Override
    public HitResult getHitResult(Entity camera) {
        return camera.pick(20.0, 0.0F, false);
    }

    @Override
    public void extractInfo(DebugScreenDisplayer displayer, List<String> result, Level level, BlockPos pos) {
        var blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) return;

        var emitter = blockEntityEmitters.get(blockEntity.getType().builtInRegistryHolder().key());
        if (emitter == null) return;

        emitter.accept(displayer, blockEntity);
    }

    @Override
    public DebugGroup group() {
        return GROUP;
    }

    @SuppressWarnings("unchecked")
    private <T extends BlockEntity> LookingAtBlockEntityDebugEntry register(RegistryEntry<BlockEntityType<T>> type, BiConsumer<DebugScreenDisplayer, T> emit) {
        blockEntityEmitters.put(ResourceKey.create(Registries.BLOCK_ENTITY_TYPE, type.id()), (BiConsumer<DebugScreenDisplayer, BlockEntity>) emit);
        return this;
    }

    public static DebugScreenEntry create() {
        return new LookingAtBlockEntityDebugEntry()
            .register(ModRegistry.BlockEntities.MONITOR_NORMAL, LookingAtBlockEntityDebugEntry::debugMonitor)
            .register(ModRegistry.BlockEntities.MONITOR_ADVANCED, LookingAtBlockEntityDebugEntry::debugMonitor)
            .register(ModRegistry.BlockEntities.TURTLE_NORMAL, LookingAtBlockEntityDebugEntry::debugTurtle)
            .register(ModRegistry.BlockEntities.TURTLE_ADVANCED, LookingAtBlockEntityDebugEntry::debugTurtle);
    }

    private static void debugMonitor(DebugScreenDisplayer displayer, MonitorBlockEntity monitor) {
        displayer.addFactToGroup(GROUP, "Monitor", fact -> fact.formattedValue(
            "(%d, %d), %d x %d", monitor.getXIndex(), monitor.getYIndex(), monitor.getWidth(), monitor.getHeight()
        ));
    }

    private static void debugTurtle(DebugScreenDisplayer displayer, TurtleBlockEntity turtle) {
        addTurtleUpgrade(displayer, turtle, TurtleSide.LEFT);
        addTurtleUpgrade(displayer, turtle, TurtleSide.RIGHT);
    }

    private static void addTurtleUpgrade(DebugScreenDisplayer displayer, TurtleBlockEntity turtle, TurtleSide side) {
        var upgrade = turtle.getAccess().getUpgrade(side);
        if (upgrade != null) {
            displayer.addFactToGroup(GROUP, "Upgrade[" + side + "]", fact -> fact.text(upgrade.getUpgradeHolder().key().identifier().toString()));
        }
    }
}
