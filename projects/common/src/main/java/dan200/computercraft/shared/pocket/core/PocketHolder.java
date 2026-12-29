// SPDX-FileCopyrightText: 2024 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package dan200.computercraft.shared.pocket.core;

import dan200.computercraft.shared.computer.core.ServerComputer;
import dan200.computercraft.shared.lectern.CustomLecternBlockEntity;
import dan200.computercraft.shared.pocket.items.PocketComputerItem;
import dan200.computercraft.shared.util.BlockEntityHelpers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * An object that holds a pocket computer item.
 */
public sealed interface PocketHolder {
    /**
     * The level this holder is in.
     *
     * @return The holder's level.
     */
    ServerLevel level();

    /**
     * The position of this holder.
     *
     * @return The position of this holder.
     */
    Vec3 pos();

    /**
     * The block position of this holder.
     *
     * @return The position of this holder.
     */
    BlockPos blockPos();

    /**
     * Get the current pocket computer stack.
     *
     * @param computer The owning computer.
     * @return The found stack. This is empty if no valid stack is found.
     */
    ItemStack getStack(ServerComputer computer);

    /**
     * Determine if this holder is still valid for a particular computer.
     *
     * @param computer The current computer.
     * @return Whether this holder is valid.
     */
    default boolean isValid(ServerComputer computer) {
        return !getStack(computer).isEmpty();
    }

    /**
     * Mark the pocket computer item as having changed.
     */
    void setChanged();

    /**
     * Whether the terminal is visible to all players in range, and so should be broadcast to everyone.
     *
     * @return Whether to send the terminal.
     */
    default boolean isTerminalAlwaysVisible() {
        return false;
    }

    /**
     * Ensure this {@link ItemStack} holds a particular {@link ServerComputer}, returning the empty stack if not.
     *
     * @param computer The owning computer.
     * @param stack    The stack to check.
     * @return The stack, or {@link ItemStack#EMPTY} if it does not match.
     */
    static ItemStack ensureServerComputer(ServerComputer computer, ItemStack stack) {
        return PocketComputerItem.isServerComputer(computer, stack) ? stack : ItemStack.EMPTY;
    }

    /**
     * An {@link Entity} holding a pocket computer.
     */
    sealed interface EntityHolder extends PocketHolder permits PlayerHolder, LivingEntityHolder, ItemEntityHolder {
        /**
         * Get the entity holding this pocket computer.
         *
         * @return The holding entity.
         */
        Entity entity();

        @Override
        default ServerLevel level() {
            return (ServerLevel) entity().level();
        }

        @Override
        default Vec3 pos() {
            return entity().getEyePosition();
        }

        @Override
        default BlockPos blockPos() {
            return entity().blockPosition();
        }
    }

    /**
     * A {@link ServerPlayer} holding a pocket computer.
     * <p>
     * This is non-sealed to allow our Curios/Trinkets integration to implement it.
     */
    non-sealed interface PlayerHolder extends EntityHolder {
        @Override
        ServerPlayer entity();
    }

    /**
     * A pocket computer in a player's slot.
     *
     * @param entity The current player.
     * @param slot   The slot the pocket computer is in.
     */
    record PlayerSlotHolder(ServerPlayer entity, int slot) implements PlayerHolder {
        @Override
        public ItemStack getStack(ServerComputer computer) {
            return entity().isAlive() ? ensureServerComputer(computer, entity().getInventory().getItem(slot())) : ItemStack.EMPTY;
        }

        @Override
        public void setChanged() {
            entity.getInventory().setChanged();
        }
    }

    /**
     * A pocket computer in a {@link LivingEntity}'s slot.
     *
     * @param entity The current player.
     * @param slot   The slot the pocket computer is in.
     */
    record LivingEntityHolder(LivingEntity entity, EquipmentSlot slot) implements EntityHolder {
        @Override
        public ItemStack getStack(ServerComputer computer) {
            return entity().isAlive() ? ensureServerComputer(computer, this.entity().getItemBySlot(this.slot())) : ItemStack.EMPTY;
        }

        @Override
        public void setChanged() {
            // TODO: What can we do?
        }
    }

    /**
     * A pocket computer in an {@link ItemEntity}.
     *
     * @param entity The item entity.
     */
    record ItemEntityHolder(ItemEntity entity) implements EntityHolder {
        @Override
        public ItemStack getStack(ServerComputer computer) {
            return entity().isAlive() ? ensureServerComputer(computer, entity().getItem()) : ItemStack.EMPTY;
        }

        @Override
        public void setChanged() {
            entity.setItem(entity.getItem().copy());
        }
    }

    /**
     * A pocket computer in a {@link CustomLecternBlockEntity}.
     *
     * @param lectern The lectern holding this item.
     */
    record LecternHolder(CustomLecternBlockEntity lectern) implements PocketHolder {
        @Override
        public ServerLevel level() {
            return (ServerLevel) lectern.getLevel();
        }

        @Override
        public Vec3 pos() {
            return Vec3.atCenterOf(lectern.getBlockPos());
        }

        @Override
        public BlockPos blockPos() {
            return lectern.getBlockPos();
        }

        @Override
        public ItemStack getStack(ServerComputer computer) {
            return lectern.isRemoved() ? ItemStack.EMPTY : ensureServerComputer(computer, lectern.getItem());
        }

        @Override
        public void setChanged() {
            BlockEntityHelpers.updateBlock(lectern());
        }

        @Override
        public boolean isTerminalAlwaysVisible() {
            return true;
        }
    }

    /**
     * A temporary {@link PocketHolder} that is used when crafting an item. This should be
     * {@linkplain #invalidate() invalidated} after use, as the reference to the stack is no longer valid.
     */
    final class CraftingHolder implements PocketHolder {
        private final ServerLevel level;
        private final Vec3 pos;
        private final BlockPos blockPos;
        private ItemStack stack;

        private CraftingHolder(ServerLevel level, Vec3 pos, BlockPos blockPos, ItemStack stack) {
            this.level = level;
            this.pos = pos;
            this.blockPos = blockPos;
            this.stack = stack;
        }

        public static CraftingHolder atCurrentPosition(PocketBrain brain, ItemStack stack) {
            return new CraftingHolder(brain.getLevel(), brain.getPosition(), brain.computer().getPosition(), stack);
        }

        @Override
        public ServerLevel level() {
            return level;
        }

        @Override
        public Vec3 pos() {
            return pos;
        }

        @Override
        public BlockPos blockPos() {
            return blockPos;
        }

        @Override
        public ItemStack getStack(ServerComputer computer) {
            return ensureServerComputer(computer, stack);
        }

        public void invalidate() {
            stack = ItemStack.EMPTY;
        }

        @Override
        public void setChanged() {
        }
    }
}
