package f1nal.essentials.command;

import java.util.List;
import java.util.Locale;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;

import f1nal.essentials.vanish.VanishManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.commands.suggestions.SuggestionProviders;
import net.minecraft.server.level.ServerPlayer;

/**
 * Shared server-side suggestion providers. Since 26.4, custom {@code suggests(...)}
 * providers must be vanilla {@link SuggestionProviders} rather than plain lambdas.
 */
public final class CommandSuggestions {
    private CommandSuggestions() {
    }

    /** The player requesting suggestions, or {@code null} for non-player sources. */
    public static ServerPlayer viewer(CommandContext<? extends SuggestionContext> context) {
        return context.getSource().entity() instanceof ServerPlayer player ? player : null;
    }

    /** Online player names the requesting player is allowed to see (vanish-aware). */
    public static SuggestionProvider<CommandSourceStack> visiblePlayers() {
        return SuggestionProviders.serverOnly((server, context, builder) -> {
            ServerPlayer viewer = viewer(context);
            String remaining = builder.getRemaining().toLowerCase(Locale.ROOT);
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                String name = player.getName().getString();
                if (name.toLowerCase(Locale.ROOT).startsWith(remaining)
                        && (viewer == null || VanishManager.canSee(viewer, player))) {
                    builder.suggest(name);
                }
            }
            return builder.buildFuture();
        });
    }

    /** A fixed list of literal suggestions. */
    public static SuggestionProvider<CommandSourceStack> literals(String... values) {
        List<String> options = List.of(values);
        return SuggestionProviders.serverOnly((server, context, builder) ->
                SuggestionContext.suggest(options, builder));
    }
}
