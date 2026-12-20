// SPDX-FileCopyrightText: 2017 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package dan200.computercraft.shared.command;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permission;
import net.minecraft.server.permissions.PermissionLevel;
import net.minecraft.server.permissions.PermissionSetSupplier;
import net.minecraft.server.permissions.Permissions;

/**
 * The level a user must be at in order to execute a command.
 */
public enum UserLevel {
    /**
     * Can only be used by ops.
     */
    OP,

    /**
     * Can be used by any op, or the player in SSP.
     */
    OWNER_OP,

    /**
     * Can be used by anyone.
     */
    ANYONE;

    private Permission toPermission() {
        return switch (this) {
            case OP, OWNER_OP -> Permissions.COMMANDS_GAMEMASTER;
            case ANYONE -> new Permission.HasCommandLevel(PermissionLevel.ALL);
        };
    }

    public boolean test(ServerPlayer source) {
        if (this == ANYONE) return true;
        if (this == OWNER_OP && isOwner(source)) return true;
        return source.permissions().hasPermission(toPermission());
    }

    public boolean test(PermissionSetSupplier permissions) {
        return permissions.permissions().hasPermission(toPermission());
    }

    public static boolean isOwner(CommandSourceStack source) {
        var player = source.getPlayer();
        return player != null && isOwner(player);
    }

    private static boolean isOwner(ServerPlayer player) {
        return player.level().getServer().isSingleplayerOwner(player.nameAndId());
    }
}
