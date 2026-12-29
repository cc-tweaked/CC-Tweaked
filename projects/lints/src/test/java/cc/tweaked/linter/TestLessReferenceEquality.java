// SPDX-FileCopyrightText: 2026 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package cc.tweaked.linter;

import com.google.common.base.Predicates;
import com.google.errorprone.CompilationTestHelper;
import org.junit.jupiter.api.Test;

public class TestLessReferenceEquality {
    private final CompilationTestHelper compilationHelper = CompilationTestHelper.newInstance(LessReferenceEquality.class, getClass());

    @Test
    public void testBasicClass() {
        compilationHelper
            .addSourceLines(
                "Example.java",
                """
                    class Example {
                      public static boolean f() {
                        return new Example() == new Example();
                      }
                    }
                    """
            )
            .expectNoDiagnostics()
            .doTest();
    }

    @Test
    public void testRecord() {
        compilationHelper
            .addSourceLines(
                "Example.java",
                """
                    record Example(int x) {
                      public static boolean f() {
                        // BUG: Diagnostic matches: X
                        return new Example(0) == new Example(0);
                      }
                    }
                    """
            )
            .expectErrorMessage("X", Predicates.containsPattern("Comparison using reference equality"))
            .doTest();
    }

    @Test
    public void testRecordOneNull() {
        compilationHelper
            .addSourceLines(
                "Example.java",
                """
                    record Example(int x) {
                      public static boolean f() {
                        return new Example(0) == null;
                      }
                    }
                    """
            )
            .expectNoDiagnostics()
            .doTest();
    }
}
