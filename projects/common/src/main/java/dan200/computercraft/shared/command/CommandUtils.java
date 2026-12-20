// SPDX-FileCopyrightText: 2018 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package dan200.computercraft.shared.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import dan200.computercraft.shared.platform.PlatformHelper;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.server.MinecraftServer;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

public final class CommandUtils {
    private CommandUtils() {
    }

    public static boolean isPlayer(CommandSourceStack output) {
        var player = output.getPlayer();
        return player != null && !PlatformHelper.get().isFakePlayer(player);
    }

    @SuppressWarnings("unchecked")
    public static CompletableFuture<Suggestions> suggestOnServer(CommandContext<? extends SuggestionContext> context, Function<MinecraftServer, CompletableFuture<Suggestions>> supplier) {
        var source = context.getSource();
        var server = source.server();
        if (server != null) {
            return supplier.apply(server);
        } else {
            return source.customSuggestion(context);
        }
    }
}
