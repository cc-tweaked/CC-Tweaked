// SPDX-FileCopyrightText: 2019 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package dan200.computercraft.shared.data;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.Nameable;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.Set;

/**
 * A loot condition which checks if the block entity has a name.
 */
public final class BlockNamedEntityLootCondition implements LootItemCondition.ContextUser {
    public static final BlockNamedEntityLootCondition INSTANCE = new BlockNamedEntityLootCondition();
    public static final MapCodec<BlockNamedEntityLootCondition> CODEC = MapCodec.unit(BlockNamedEntityLootCondition.INSTANCE);
    public static final Builder BUILDER = () -> INSTANCE;

    private BlockNamedEntityLootCondition() {
    }

    @Override
    public boolean test(LootContext lootContext) {
        var tile = lootContext.getOptional(LootContextParams.BLOCK_ENTITY);
        return tile instanceof Nameable nameable && nameable.hasCustomName();
    }

    @Override
    public Set<ContextKey<?>> requiredContextParams() {
        return Set.of(LootContextParams.BLOCK_ENTITY);
    }

    @Override
    public void validate(ValidationContext context) {
    }

    @Override
    public MapCodec<BlockNamedEntityLootCondition> codec() {
        return CODEC;
    }
}
