// SPDX-FileCopyrightText: 2026 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package cc.tweaked.linter;

import com.google.errorprone.BugPattern;
import com.google.errorprone.VisitorState;
import com.google.errorprone.bugpatterns.BugChecker;
import com.google.errorprone.matchers.Description;
import com.google.errorprone.matchers.Matcher;
import com.google.errorprone.matchers.Matchers;
import com.google.errorprone.predicates.TypePredicates;
import com.sun.source.tree.InstanceOfTree;
import com.sun.source.tree.Tree;

/// Looks for patterns like `x instanceof FooItem`, and recommends using tags instead.
@BugPattern(
    summary = "Using instanceof for items/blocks. Prefer tags where possible.",
    severity = BugPattern.SeverityLevel.WARNING,
    tags = BugPattern.StandardTags.FRAGILE_CODE,
    linkType = BugPattern.LinkType.NONE
)
@SuppressWarnings("serial")
public class ItemInstanceOf extends BugChecker implements BugChecker.InstanceOfTreeMatcher {
    private static final Matcher<Tree> FORBIDDEN_TYPE = Matchers.typePredicateMatcher(
        TypePredicates.isDescendantOfAny(MinecraftTypes.ITEM, MinecraftTypes.BLOCK)
    );

    @Override
    public Description matchInstanceOf(InstanceOfTree tree, VisitorState state) {
        return FORBIDDEN_TYPE.matches(tree.getType(), state) ? buildDescription(tree).build() : Description.NO_MATCH;
    }
}
