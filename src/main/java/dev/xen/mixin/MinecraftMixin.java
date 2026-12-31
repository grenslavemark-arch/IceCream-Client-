package dev.xen.mixin;

import dev.xen.Freecam;
import dev.xen.XenClient;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class MinecraftMixin {
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void xen$noAttack(CallbackInfoReturnable<Boolean> cir) {
        if (Freecam.active()) cir.setReturnValue(false);
    }

    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void xen$noMining(boolean down, CallbackInfo ci) {
        if (Freecam.active()) ci.cancel();
    }

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void xen$noUse(CallbackInfo ci) {
        if (Freecam.active()) ci.cancel();
    }

    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void xen$playerEsp(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (XenClient.esp && entity instanceof Player
                && entity != ((Minecraft) (Object) this).player) {
            cir.setReturnValue(true);
        }
    }
}
