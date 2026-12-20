// SPDX-FileCopyrightText: 2019 The CC: Tweaked Developers
//
// SPDX-License-Identifier: MPL-2.0

package dan200.computercraft.shared.command.arguments;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dan200.computercraft.shared.command.Exceptions;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Reads one argument multiple times.
 * <p>
 * Note that this must be the last element in an argument chain: in order to improve the quality of error messages,
 * we will always try to consume another argument while there is input remaining.
 *
 * @param <T> The type of each value returned.
 */
public final class RepeatArgumentType<T> implements SerializableArgument<List<T>> {
    private static final Codec<SerializableArgument<?>> ARGUMENT_CODEC = BuiltInRegistries.COMMAND_ARGUMENT_TYPE
        .byNameCodec()
        .dispatch(SerializableArgument::type, SerializableArgument.Type::codec);

    private static final MapCodec<RepeatArgumentType<?>> CODEC = ARGUMENT_CODEC.fieldOf("argument")
        .xmap(x -> new RepeatArgumentType<>((SerializableArgument.ContextFree<?>) x), x -> x.child);

    public static final Type<RepeatArgumentType<?>> TYPE = new SerializableArgument.Type<>(
        CODEC, ByteBufCodecs.fromCodecWithRegistries(CODEC.codec())
    );

    private final SerializableArgument.ContextFree<T> child;

    private RepeatArgumentType(SerializableArgument.ContextFree<T> child) {
        this.child = child;
    }

    public static <T> RepeatArgumentType<T> some(SerializableArgument.ContextFree<T> appender) {
        return new RepeatArgumentType<>(appender);
    }

    @Override
    public List<T> parse(StringReader reader, ParseContext context) throws CommandSyntaxException {
        var hadSome = false;
        List<T> out = new ArrayList<>();
        while (true) {
            reader.skipWhitespace();
            if (!reader.canRead()) break;

            var startParse = reader.getCursor();
            out.add(child.parse(reader, context));
            hadSome = true;

            if (reader.getCursor() == startParse) {
                throw new IllegalStateException(child + " did not consume any input on " + reader.getRemaining());
            }
        }

        // Note that each child may return an empty list, we just require that some actual input
        // was consumed.
        // We should probably review that this is sensible in the future.
        if (!hadSome) throw Exceptions.ARGUMENT_EXPECTED.createWithContext(reader);

        return Collections.unmodifiableList(out);
    }

    @Override
    public CompletableFuture<Suggestions> listSuggestions(CommandContext<? extends SuggestionContext> context, SuggestionsBuilder builder) throws CommandSyntaxException {
        var reader = new StringReader(builder.getInput());
        reader.setCursor(builder.getStart());
        var previous = reader.getCursor();
        while (reader.canRead()) {
            try {
                child.parse(reader);
            } catch (CommandSyntaxException e) {
                break;
            }

            var cursor = reader.getCursor();
            reader.skipWhitespace();
            if (cursor == reader.getCursor()) break;
            previous = reader.getCursor();
        }

        reader.setCursor(previous);
        return child.listSuggestions(context, builder.createOffset(previous));
    }

    @Override
    public Collection<String> getExamples() {
        return child.getExamples();
    }

    @Override
    @SuppressWarnings("unchecked")
    public Type<RepeatArgumentType<T>> type() {
        return (Type<RepeatArgumentType<T>>) (Type<?>) TYPE;
    }
}
