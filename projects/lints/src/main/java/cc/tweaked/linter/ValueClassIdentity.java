/*
 * Copyright 2026 The Error Prone Authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * SPDX-License-Identifier: Apache-2.0
 */

package cc.tweaked.linter;

import com.google.common.base.Enums;
import com.google.errorprone.VisitorState;
import com.google.errorprone.util.ASTHelpers;
import com.sun.tools.javac.code.Symbol;
import com.sun.tools.javac.code.Type;
import org.jspecify.annotations.Nullable;

import javax.lang.model.element.Modifier;
import java.util.Set;

/**
 * A vendored version of {@link com.google.errorprone.bugpatterns.ValueClassIdentity}.
 */
final class ValueClassIdentity {
    /**
     * Value-based classes defined in standard libraries that are migrating to value objects in Valhalla / JEP 401.
     */
    private static final Set<String> VALUE_CLASSES_BESIDES_PRIMITIVE_WRAPPERS = Set.of(
        // keep-sorted start
        "java.lang.ProcessHandle",
        "java.lang.Runtime.Version",
        "java.time.Duration",
        "java.time.Instant",
        "java.time.LocalDate",
        "java.time.LocalDateTime",
        "java.time.LocalTime",
        "java.time.MonthDay",
        "java.time.OffsetDateTime",
        "java.time.OffsetTime",
        "java.time.Period",
        "java.time.Year",
        "java.time.YearMonth",
        "java.time.ZoneId",
        "java.time.ZoneOffset",
        "java.time.ZonedDateTime",
        "java.time.chrono.HijrahDate",
        "java.time.chrono.JapaneseDate",
        "java.time.chrono.MinguoDate",
        "java.time.chrono.ThaiBuddhistDate",
        "java.util.Optional",
        "java.util.OptionalDouble",
        "java.util.OptionalInt",
        "java.util.OptionalLong"
        // keep-sorted end
    );

    private static final @Nullable Modifier VALUE_MODIFIER = Enums.getIfPresent(Modifier.class, "VALUE").orNull();

    private ValueClassIdentity() {
    }

    public static boolean isValueClass(Type type, VisitorState state) {
        if (type == null) {
            return false;
        }
        type = ASTHelpers.getUpperBound(type, state.getTypes());
        if (state.getTypes().unboxedType(type).isPrimitive()) {
            return true;
        }
        Symbol sym = type.tsym;
        if (sym == null) {
            return false;
        }
        return (VALUE_MODIFIER != null
            && sym.getModifiers().contains(VALUE_MODIFIER)
            && !sym.getModifiers().contains(Modifier.ABSTRACT))
            || ASTHelpers.hasAnnotation(sym, "jdk.internal.ValueBased", state)
            || VALUE_CLASSES_BESIDES_PRIMITIVE_WRAPPERS.contains(sym.getQualifiedName().toString());
    }
}
