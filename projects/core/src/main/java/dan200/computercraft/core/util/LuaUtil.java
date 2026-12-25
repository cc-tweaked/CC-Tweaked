// SPDX-FileCopyrightText: 2021 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package dan200.computercraft.core.util;

import dan200.computercraft.core.lua.ILuaMachine;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class LuaUtil {
    private static final List<?> EMPTY_LIST = List.of();
    private static final Set<?> EMPTY_SET = Set.of();
    private static final Map<?, ?> EMPTY_MAP = Map.of();

    private LuaUtil() {
    }

    public static Object[] consArray(Object value, Collection<? extends Object> rest) {
        if (rest.isEmpty()) return new Object[]{ value };

        // I'm not proud of this code.
        var out = new Object[rest.size() + 1];
        out[0] = value;
        var i = 1;
        for (var additionalType : rest) out[i++] = additionalType;
        return out;
    }

    /**
     * Determine whether a value is a singleton collection, such as one created with {@link List#of()}.
     * <p>
     * These collections are treated specially by {@link ILuaMachine} implementations: we skip sharing for them, and
     * create a new table each time.
     *
     * @param value The value to test.
     * @return Whether this is a singleton collection.
     */
    public static boolean isSingletonCollection(Collection<?> value) {
        return value == EMPTY_LIST || value == EMPTY_SET;
    }

    /**
     * Determine whether a value is a singleton map, such as one created with {@link Map#of()}.
     * <p>
     * These collections are treated specially by {@link ILuaMachine} implementations: we skip sharing for them, and
     * create a new table each time.
     *
     * @param value The value to test.
     * @return Whether this is a singleton map.
     */
    public static boolean isSingletonMap(Map<?, ?> value) {
        return value == EMPTY_MAP;
    }
}
