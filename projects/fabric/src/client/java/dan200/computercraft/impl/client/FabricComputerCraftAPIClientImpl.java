// SPDX-FileCopyrightText: 2022 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package dan200.computercraft.impl.client;

import com.google.auto.service.AutoService;
import net.fabricmc.fabric.api.client.registry.v0.FabricClientRegistryBuilder;

@AutoService(ComputerCraftAPIClientService.class)
public final class FabricComputerCraftAPIClientImpl extends AbstractComputerCraftAPIClient {
    static {
        FabricClientRegistryBuilder.create(turtleModelRegistryId).buildAndRegister();
    }
}
