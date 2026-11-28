// SPDX-FileCopyrightText: 2026 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package cc.tweaked.linter;

import com.google.errorprone.BugPattern;
import com.google.errorprone.VisitorState;
import com.google.errorprone.bugpatterns.BugChecker;
import com.google.errorprone.fixes.SuggestedFix;
import com.google.errorprone.matchers.Description;
import com.google.errorprone.matchers.Matcher;
import com.google.errorprone.matchers.Matchers;
import com.sun.source.tree.*;

/// Looks for patterns like `x.getItem() == item`, and recommends replacing with `x.is(item)`.
@BugPattern(
    summary = "Comparison using reference equality",
    severity = BugPattern.SeverityLevel.WARNING,
    tags = BugPattern.StandardTags.FRAGILE_CODE,
    linkType = BugPattern.LinkType.NONE
)
@SuppressWarnings("serial")
public class ItemComparison extends BugChecker implements BugChecker.BinaryTreeMatcher {
    private static final Matcher<ExpressionTree> ITEM_STACK_ITEM = Matchers.instanceMethod()
        .onDescendantOf(MinecraftTypes.ITEM_STACK)
        .named("getItem");

    private static final Matcher<ExpressionTree> BLOCK_STATE_BLOCK = Matchers.instanceMethod()
        .onDescendantOf(MinecraftTypes.BLOCK_STATE)
        .named("getBlock");

    @Override
    public final Description matchBinary(BinaryTree tree, VisitorState state) {
        var kind = tree.getKind();
        if (kind != Tree.Kind.EQUAL_TO && kind != Tree.Kind.NOT_EQUAL_TO) return Description.NO_MATCH;

        var left = tree.getLeftOperand();
        var right = tree.getRightOperand();

        // Skip equality where the LHS/RHS is null.
        if (left.getKind() == Tree.Kind.NULL_LITERAL || right.getKind() == Tree.Kind.NULL_LITERAL) {
            return Description.NO_MATCH;
        }

        // Look for "x.getItem() == ...".
        var leftIsGetItem = ITEM_STACK_ITEM.matches(left, state);
        var rightIsGetItem = ITEM_STACK_ITEM.matches(right, state);
        if (leftIsGetItem && rightIsGetItem) {
            return makeDescription("%sItemStack.isSameItem(%s, %s)", tree, getContainerFromGetter(left), getContainerFromGetter(right), state);
        } else if (leftIsGetItem) {
            return makeDescription("%s%s.is(%s)", tree, getContainerFromGetter(left), right, state);
        } else if (rightIsGetItem) {
            return makeDescription("%s%s.is(%s)", tree, getContainerFromGetter(right), left, state);
        }

        // Look for "x.getBlock() == ...".
        if (BLOCK_STATE_BLOCK.matches(left, state)) {
            return makeDescription("%s%s.is(%s)", tree, getContainerFromGetter(left), right, state);
        } else if (BLOCK_STATE_BLOCK.matches(right, state)) {
            return makeDescription("%s%s.is(%s)", tree, getContainerFromGetter(right), left, state);
        }

        return Description.NO_MATCH;
    }

    private Description makeDescription(String format, BinaryTree root, ExpressionTree left, ExpressionTree right, VisitorState state) {
        return buildDescription(root).addFix(SuggestedFix.builder().replace(root, String.format(
            format,
            root.getKind() == Tree.Kind.NOT_EQUAL_TO ? "!" : "",
            state.getSourceForNode(left),
            state.getSourceForNode(right)
        )).build()).build();
    }

    /**
     * Given a {@link #ITEM_STACK_ITEM x.getItem()} call, return {@code x}.
     *
     * @param tree The call to {@link #ITEM_STACK_ITEM}
     * @return The full item stack expression.
     */
    private static ExpressionTree getContainerFromGetter(ExpressionTree tree) {
        var methodSelect = ((MethodInvocationTree) tree).getMethodSelect();
        return ((MemberSelectTree) methodSelect).getExpression();
    }
}
