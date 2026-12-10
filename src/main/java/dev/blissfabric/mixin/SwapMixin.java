package dev.blissfabric.mixin;
import dev.blissfabric.BlissNative;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class SwapMixin {
    @Shadow public ServerPlayer player;
    @Inject(method = "handlePlayerAction", at = @At("HEAD"), cancellable = true)
    private void bliss$swap(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
        if (packet.getAction() != ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND) return;
        // The first invocation may be on the network thread. Vanilla requeues it.
        if (BlissNative.SERVER == null || !BlissNative.SERVER.isSameThread()) return;
        if (BlissNative.swap(player)) ci.cancel();
    }
}
