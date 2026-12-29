// SPDX-FileCopyrightText: 2022 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package cc.tweaked.gradle.node;

import org.gradle.api.tasks.AbstractExecTask;

/// Exec a program with `npx`, ensuring Node dependencies have been installed first.
public abstract class NpxExec extends AbstractExecTask<NpxExec> {
    public NpxExec() {
        super(NpxExec.class);
        dependsOn(NpmInstall.TASK_NAME);
        setExecutable(ProcessHelpers.getExecutable("npx"));
    }
}
