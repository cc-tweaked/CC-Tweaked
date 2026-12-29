// SPDX-FileCopyrightText: 2022 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package cc.tweaked.gradle.node;

import org.gradle.api.Plugin;
import org.gradle.api.Project;

public class NodePlugin implements Plugin<Project> {
    @Override
    public void apply(Project project) {
        var extension = project.getExtensions().create("node", NodeExtension.class);
        extension.getProjectRoot().convention(project.getLayout().getProjectDirectory());

        project.getTasks().register(NpmInstall.TASK_NAME, NpmInstall.class, task -> {
            task.getProjectRoot().convention(extension.getProjectRoot());
        });
    }
}
