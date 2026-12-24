package com.tfcr.tfcrfixes.mixin;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Pseudo
@Mixin(targets = "com.mas6y6.sablefinder.networking.Networking", remap = false)
public abstract class SableFinderPermissionMixin {
    // 1.3.11: detail, list, delete, search, cancel, lock. The version handshake
    // is bidirectional and not a management action. Check the actual sender on
    // every request, not just when an operator opens the screen via SFCommands.
    @ModifyArg(method = "registerPayloadHandlers(Lnet/neoforged/neoforge/network/registration/PayloadRegistrar;)V",
            at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/network/registration/PayloadRegistrar;playToServer("
                    + "Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload$Type;"
                    + "Lnet/minecraft/network/codec/StreamCodec;Lnet/neoforged/neoforge/network/handling/IPayloadHandler;)"
                    + "Lnet/neoforged/neoforge/network/registration/PayloadRegistrar;"),
            index = 2, require = 6, allow = 6, remap = false)
    private static <T extends CustomPacketPayload> IPayloadHandler<T> tfcr_fixes$guardAction(IPayloadHandler<T> action) {
        return (request, context) -> {
            if (context.player() instanceof ServerPlayer player && player.createCommandSourceStack().hasPermission(3)) {
                action.handle(request, context);
            }
        };
    }
}
