// SPDX-FileCopyrightText: 2026 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package dan200.computercraft.impl.client;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.client.turtle.TurtleUpgradeModel;
import dan200.computercraft.shared.util.SafeDispatchCodec;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;

import java.util.function.Function;

public abstract class AbstractComputerCraftAPIClient implements ComputerCraftAPIClientService {
    protected static final ResourceKey<Registry<MapCodec<? extends TurtleUpgradeModel.Unbaked>>> turtleModelRegistryId = ResourceKey.createRegistryKey(
        ClientRegistries.ROOT_REGISTRY_NAME, Identifier.fromNamespaceAndPath(ComputerCraftAPI.MOD_ID, "turtle_model_type")
    );

    @Override
    public final ResourceKey<Registry<MapCodec<? extends TurtleUpgradeModel.Unbaked>>> getTurtleModelRegistry() {
        return turtleModelRegistryId;
    }

    @Override
    public Codec<TurtleUpgradeModel.Unbaked> getTurtleUpgradeModelCodec() {
        return SafeDispatchCodec.ofRegistry(BuiltInClientRegistries.REGISTRY, turtleModelRegistryId, TurtleUpgradeModel.Unbaked::type, Function.identity());
    }
}
