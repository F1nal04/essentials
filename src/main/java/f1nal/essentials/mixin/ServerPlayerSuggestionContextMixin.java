package f1nal.essentials.mixin;

import java.util.Collection;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import f1nal.essentials.vanish.VanishManager;
import net.minecraft.commands.ServerPlayerSuggestionContext;
import net.minecraft.server.level.ServerPlayer;

/** Filters generic online-player command suggestions per requesting player. */
@Mixin(ServerPlayerSuggestionContext.class)
abstract class ServerPlayerSuggestionContextMixin {
    @Shadow @Final private ServerPlayer serverPlayer;

    @Inject(method = "onlinePlayerNames", at = @At("RETURN"), cancellable = true)
    private void essentials$filterPlayerNames(CallbackInfoReturnable<Collection<String>> callback) {
        ServerPlayer viewer = this.serverPlayer;
        callback.setReturnValue(callback.getReturnValue().stream().filter(name -> {
            ServerPlayer target = viewer.level().getServer().getPlayerList().getPlayerByName(name);
            return target == null || VanishManager.canSee(viewer, target);
        }).toList());
    }
}
