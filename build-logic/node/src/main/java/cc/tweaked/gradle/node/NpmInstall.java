// SPDX-FileCopyrightText: 2022 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package cc.tweaked.gradle.node;

import org.gradle.api.DefaultTask;
import org.gradle.api.file.Directory;
import org.gradle.api.file.DirectoryProperty;
import org.gradle.api.file.RegularFile;
import org.gradle.api.provider.Provider;
import org.gradle.api.tasks.*;
import org.gradle.process.ExecOperations;

import javax.inject.Inject;

public abstract class NpmInstall extends DefaultTask {
    static final String TASK_NAME = "npmInstall";

    /// The directory containing `package-lock.json` and `node_modules/`.
    @Internal
    public abstract DirectoryProperty getProjectRoot();

    @InputFile
    @PathSensitive(PathSensitivity.NONE)
    public Provider<RegularFile> getPackageLock() {
        return getProjectRoot().file("package-lock.json");
    }

    @OutputDirectory
    public Provider<Directory> getNodeModules() {
        return getProjectRoot().dir("node_modules");
    }

    @Inject
    protected abstract ExecOperations getExecOperations();

    @TaskAction
    protected void install() {
        getExecOperations().exec(spec -> {
            spec.commandLine(ProcessHelpers.getExecutable("npm"), "ci");
            spec.setWorkingDir(getProjectRoot().get().getAsFile());
        });
    }
}
