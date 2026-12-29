// SPDX-FileCopyrightText: 2026 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package cc.tweaked.gradle.node;

import org.gradle.api.DefaultTask;
import org.gradle.api.file.ConfigurableFileCollection;
import org.gradle.api.file.FileTree;
import org.gradle.api.file.RegularFileProperty;
import org.gradle.api.provider.Property;
import org.gradle.api.tasks.*;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/// Build a JavaScript file containing an archive of all files in a folder.
public abstract class JsArchive extends DefaultTask {
    /// The version to include in this file.
    @Input
    public abstract Property<String> getVersion();

    /// The subdirectory within `input` to visit.
    ///
    /// Gradle doesn't have a good way to take the subdirectory of a [org.gradle.api.file.FileTree] or
    /// [ConfigurableFileCollection]. It's possible to do some crazy things with a
    /// [`CopySpec`](https://docs.gradle.org/current/userguide/working_with_files.html#sec:unpacking_archives_example), but
    /// unfortunately that's not accessible to us.
    @Input
    public abstract Property<String> getPrefix();

    @Internal
    public abstract ConfigurableFileCollection getInput();

    @InputFiles
    public FileTree getInputFiles() {
        return getInput().getAsFileTree().matching(spec -> spec.include(getPrefix().get()));
    }

    /// The output file to write to.
    @OutputFile
    public abstract RegularFileProperty getOutput();

    public JsArchive() {
        getVersion().convention(getProject().provider(() -> (String) getProject().getVersion()));
        getPrefix().convention("");
    }

    @TaskAction
    protected void run() throws IOException {
        var output = getOutput().get().getAsFile().toPath();
        Files.createDirectories(output.getParent());
        try (var out = Files.newBufferedWriter(output)) {
            out.write("export const version = ");
            writeJsonString(out, getVersion().get());
            out.write(";\n");

            out.write("export const resources = {\n");
            var prefix = this.getPrefix().get();
            getInputFiles().visit(file -> {
                try {
                    if (file.isDirectory()) return;

                    out.write("  ");
                    writeJsonString(out, removePrefix(file.getRelativePath().getPathString(), prefix));
                    out.write(": ");
                    try (var stream = file.open()) {
                        writeJsonString(out, new InputStreamReader(stream, StandardCharsets.UTF_8).readAllAsString());
                    }
                    out.write(",\n");
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            });
            out.write("};\n");
        }
    }

    private static String removePrefix(String name, String prefix) {
        return name.startsWith(prefix) ? name.substring(prefix.length()) : name;
    }

    private static void writeJsonString(Appendable out, String string) throws IOException {
        out.append('"');
        for (var i = 0; i < string.length(); i++) {
            var chr = string.charAt(i);
            switch (chr) {
                case '\n' -> out.append("\\n");
                case '\r' -> out.append("\\r");
                case '\t' -> out.append("\\t");
                case '\b' -> out.append("\\b");
                case '\\' -> out.append("\\\\");
                case '"' -> out.append("\\\"");
                default -> out.append(chr);
            }
        }
        out.append('"');
    }
}
