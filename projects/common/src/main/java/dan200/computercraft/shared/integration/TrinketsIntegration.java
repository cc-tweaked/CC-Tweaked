// SPDX-FileCopyrightText: 2026 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package dan200.computercraft.shared.integration;

import dan200.computercraft.shared.ModRegistry;
import dan200.computercraft.shared.computer.core.ServerComputer;
import dan200.computercraft.shared.pocket.core.PocketHolder;
import dan200.computercraft.shared.pocket.items.PocketComputerItem;
import eu.pb4.trinkets.api.TrinketSlotAccess;
import eu.pb4.trinkets.api.callback.TrinketCallback;
import eu.pb4.trinkets.impl.TrinketsMain;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/// Integration with [Trinkets](https://github.com/emilyploszaj/trinkets/).
public final class TrinketsIntegration {
    public static final String ID = TrinketsMain.UNIVERSAL_MOD_ID;

    private TrinketsIntegration() {
    }

    public static void setup() {
        TrinketCallback.setCallback(ModRegistry.Items.POCKET_COMPUTER_NORMAL.get(), PocketComputerTrinket.INSTANCE);
        TrinketCallback.setCallback(ModRegistry.Items.POCKET_COMPUTER_ADVANCED.get(), PocketComputerTrinket.INSTANCE);
    }

    private static final class PocketComputerTrinket implements TrinketCallback {
        private static final PocketComputerTrinket INSTANCE = new PocketComputerTrinket();

        @Override
        public void tick(ItemStack stack, TrinketSlotAccess slot, LivingEntity entity) {
            if (!(stack.getItem() instanceof PocketComputerItem pocket)) return;
            if (!(entity instanceof ServerPlayer player)) return;

            pocket.tickAndKeepAlive(stack, new PlayerPocketHolder(player, slot));
        }
    }

    private record PlayerPocketHolder(ServerPlayer entity,
                                      TrinketSlotAccess slot) implements PocketHolder.PlayerHolder {
        @Override
        public ItemStack getStack(ServerComputer computer) {
            return PocketHolder.ensureServerComputer(computer, slot().inventory().getItem(slot().index()));
        }

        @Override
        public void setChanged() {
            slot().inventory().setChanged();
        }
    }
}
