// SPDX-FileCopyrightText: 2026 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package cc.tweaked.linter;

import com.google.errorprone.BugPattern;
import com.google.errorprone.ErrorProneFlags;
import com.google.errorprone.VisitorState;
import com.google.errorprone.bugpatterns.AbstractReferenceEquality;
import com.google.errorprone.matchers.Description;
import com.google.errorprone.predicates.TypePredicate;
import com.google.errorprone.predicates.TypePredicates;
import com.google.errorprone.util.ASTHelpers;
import com.google.errorprone.util.ErrorProneLog;
import com.sun.source.tree.BinaryTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.ExpressionTree;
import com.sun.tools.javac.code.Symbol;
import com.sun.tools.javac.comp.AttrContext;
import com.sun.tools.javac.comp.Enter;
import com.sun.tools.javac.comp.Env;
import com.sun.tools.javac.comp.Resolve;
import com.sun.tools.javac.tree.JCTree;
import com.sun.tools.javac.util.FatalError;
import com.sun.tools.javac.util.Log;
import org.jspecify.annotations.Nullable;

import javax.inject.Inject;
import java.util.List;

/// A weaker version of the built-in [com.google.errorprone.bugpatterns.ReferenceEquality].
///
/// This only warns for types which definitely define [Object#equals(Object)], rather than for all types except those
/// which definitely don't.
@BugPattern(
    summary = "Comparison using reference equality",
    severity = BugPattern.SeverityLevel.WARNING,
    tags = BugPattern.StandardTags.FRAGILE_CODE,
    linkType = BugPattern.LinkType.NONE
)
@SuppressWarnings("serial")
public class LessReferenceEquality extends AbstractReferenceEquality {
    private static final TypePredicate ALLOW_EQUALITY = TypePredicates.anyOf(
        TypePredicates.isPrimitive(),
        // Enums override equals, but in a boring way such that
        TypePredicates.isDescendantOf("java.lang.Enum"),
        // Booleans are basically an enum.
        TypePredicates.isExactType("java.lang.Boolean")
    );

    private final TypePredicate userAllowEquality;

    public LessReferenceEquality() {
        this(null);
    }

    @Inject
    public LessReferenceEquality(@Nullable ErrorProneFlags flags) {
        userAllowEquality = TypePredicates.isDescendantOfAny(flags == null ? List.of() : flags.getListOrEmpty("HasIdentity"));
    }

    @Override
    protected boolean matchArgument(ExpressionTree tree, VisitorState state) {
        var type = ASTHelpers.getType(tree);
        if (type == null || ALLOW_EQUALITY.apply(type, state) || userAllowEquality.apply(type, state)) return false;

        return ValueClassIdentity.isValueClass(type, state) || overridesObjectEquals(type.tsym, state);
    }

    private @Nullable String getReason(ExpressionTree tree, VisitorState state) {
        var type = ASTHelpers.getType(tree);
        if (type != null && overridesObjectEquals(type.tsym, state)) return type.tsym + " overrides equals()";

        return null;
    }

    @Override
    protected void addFixes(Description.Builder builder, BinaryTree tree, VisitorState state) {
        var leftReason = getReason(tree.getLeftOperand(), state);
        if (leftReason != null) builder.setMessage(message() + ": " + leftReason);

        var rightReason = getReason(tree.getRightOperand(), state);
        if (rightReason != null) builder.setMessage(message() + ": " + rightReason);

        super.addFixes(builder, tree, state);
    }

    /**
     * Similar to {@link ASTHelpers#overridesObjectEquals(Symbol.TypeSymbol, VisitorState)}, but can cope when the
     * type is outside the current class.
     *
     * @param base  The base type.
     * @param state The current visitor state.
     * @return Whether this class overrides {@link Object#equals(Object)}.
     */
    public static boolean overridesObjectEquals(Symbol.TypeSymbol base, VisitorState state) {
        if (base.isInterface()) return false;

        var resolve = Resolve.instance(state.context);
        var log = Log.instance(state.context);
        var handler = ErrorProneLog.deferredDiagnosticHandler(log);

        Symbol.MethodSymbol resolved;
        try {
            resolved = resolve.resolveInternalMethod(
                null,
                getEnv(state),
                base.type,
                state.getNames().equals,
                com.sun.tools.javac.util.List.of(state.getSymtab().objectType),
                com.sun.tools.javac.util.List.nil()
            );
        } catch (FatalError e) {
            return false;
        } finally {
            log.popDiagnosticHandler(handler);
        }

        return resolved.owner != state.getSymtab().objectType.tsym;
    }

    private static Env<AttrContext> getEnv(VisitorState state) {
        var enter = Enter.instance(state.context);
        var current = state.getPath();
        while (current != null) {
            if (current.getLeaf() instanceof ClassTree klass) {
                var ty = ASTHelpers.getType(klass);
                if (ty != null) return enter.getEnv(ty.tsym);
            }

            current = current.getParentPath();
        }

        return enter.getTopLevelEnv((JCTree.JCCompilationUnit) state.getPath().getCompilationUnit());
    }
}
