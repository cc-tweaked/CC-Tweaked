// SPDX-FileCopyrightText: 2022 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package cc.tweaked.gradle.node;

import java.io.File;
import java.util.Locale;

final class ProcessHelpers {
    private ProcessHelpers() {
    }

    /// Search for an executable on the `PATH` if required.
    ///
    /// [Process]/[ProcessBuilder] does not handle all executable file extensions on Windows (such as `.com`). When on
    /// Windows, this function searches `PATH` and `PATHEXT` for an executable matching `name`.
    static String getExecutable(String name) {
        if (!System.getProperty("os.name").toLowerCase(Locale.ROOT).contains("windows")) return name;

        var pathStr = System.getenv("PATH");
        var pathExtStr = System.getenv("PATHEXT");
        if (pathStr == null || pathExtStr == null) return name;

        var path = pathStr.split(File.pathSeparator);
        var pathExt = pathExtStr.split(File.pathSeparator);

        for (var pathEntry : path) {
            for (var ext : pathExt) {
                var resolved = new File(pathEntry, name + ext);
                if (resolved.exists()) return resolved.getAbsolutePath();
            }
        }

        return name;
    }
}
