// SPDX-FileCopyrightText: 2022 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package cc.tweaked.gradle.node;

import org.gradle.api.file.DirectoryProperty;

/// The `node` extension, used for setting up NodeJS projects.
public abstract class NodeExtension {
    /// The directory containing `package-lock.json` and `node_modules/`.
    public abstract DirectoryProperty getProjectRoot();
}
