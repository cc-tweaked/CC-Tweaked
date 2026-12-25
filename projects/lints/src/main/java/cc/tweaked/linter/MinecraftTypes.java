// SPDX-FileCopyrightText: 2026 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package cc.tweaked.linter;

import com.google.errorprone.ClassName;

/**
 * Fully-qualified type names for Minecraft's types.
 */
final class MinecraftTypes {
    private MinecraftTypes() {
    }

    public static final ClassName ITEM = ClassName.of("net.minecraft.world.item.Item");
    public static final ClassName ITEM_STACK = ClassName.of("net.minecraft.world.item.ItemStack");

    public static final ClassName BLOCK = ClassName.of("net.minecraft.world.level.block.Block");
    public static final ClassName BLOCK_STATE = ClassName.of("net.minecraft.world.level.block.state.BlockState");
}
