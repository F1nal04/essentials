package f1nal.essentials.permission;

import java.util.Map;
import java.util.function.Predicate;

import f1nal.essentials.Essentials;
import net.fabricmc.fabric.api.permission.v1.PermissionContext;
import net.fabricmc.fabric.api.permission.v1.PermissionNode;
import net.fabricmc.fabric.api.permission.v1.PermissionPredicates;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.server.players.NameAndId;

/** Stable permission nodes and provider-aware command requirements. */
public final class EssentialsPermissions {

    /** Vanilla operator level 2 check (replaces EssentialsPermissions.GAMEMASTERS, removed in 26.4). */
    public static final PermissionCheck GAMEMASTERS =
            new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER);

    private static final Map<String, String> KNOWN_PROVIDERS = Map.of(
            "luckperms", "LuckPerms");

    private EssentialsPermissions() {
    }

    public static Predicate<CommandSourceStack> require(
            String path,
            Predicate<CommandSourceStack> legacyRequirement) {
        PermissionNode<Boolean> node = node(PermissionCatalog.path(path));
        // Since 26.4, brigadier requirements must be vanilla or Fabric permission
        // checks; plain lambdas are rejected when the command tree is built.
        return PermissionPredicates.custom(context -> {
            CommandSourceStack source = context.get(PermissionContext.COMMAND_SOURCE_STACK);
            if (source == null) {
                return false;
            }
            boolean legacyAllowed = legacyRequirement.test(source);
            // Permission providers are player-oriented. Keeping non-player
            // sources on the legacy path preserves every command's console behavior.
            boolean playerSource = source.getPlayer() != null;
            Boolean providerResult = playerSource ? source.checkPermission(node) : null;
            return PermissionDecision.resolve(
                    providerResult, legacyAllowed, playerSource);
        }, false);
    }

    public static PermissionNode<Boolean> node(String path) {
        if (!path.matches("[a-z0-9]+(?:\\.[a-z0-9]+)*")) {
            throw new IllegalArgumentException("Invalid Essentials permission path: " + path);
        }
        return PermissionNode.of(Essentials.MOD_ID, path);
    }

    /** Provider-aware update notification permission with configurable OP fallback. */
    public static boolean canReceiveUpdateNotification(ServerPlayer player, boolean opFallback) {
        Boolean providerResult = player.createCommandSourceStack()
                .checkPermission(node("update.notify"));
        boolean legacyAllowed = opFallback && player.level().getServer().getPlayerList().isOp(
                new NameAndId(player.getUUID(), player.getName().getString()));
        return PermissionDecision.resolve(providerResult, legacyAllowed, true);
    }

    public static void logDetectedProvider() {
        for (Map.Entry<String, String> provider : KNOWN_PROVIDERS.entrySet()) {
            if (FabricLoader.getInstance().isModLoaded(provider.getKey())) {
                Essentials.LOGGER.info(
                        "Using {} through Fabric's permission API for Essentials permission nodes",
                        provider.getValue());
                return;
            }
        }
        Essentials.LOGGER.info(
                "No supported permission provider detected; using commands.*.access (op/all)");
    }
}
