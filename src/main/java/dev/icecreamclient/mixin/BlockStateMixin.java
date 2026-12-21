package dev.icecreamclient.mixin;

import dev.icecreamclient.IceCreamClient;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes non-whitelisted blocks invisible and non-occluding while see-through is on.
 * Works with Sodium because it asks the vanilla block state these same questions.
 * Every injection is optional (require = 0) so a changed method name can never crash the game.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateMixin {

    @Inject(method = "getRenderShape", at = @At("HEAD"), cancellable = true, require = 0)
    private void icecream$renderShape(CallbackInfoReturnable<RenderShape> cir) {
        if (IceCreamClient.seeThrough() && IceCreamClient.hidesBlock((BlockState) (Object) this)) {
            cir.setReturnValue(RenderShape.INVISIBLE);
        }
    }

    @Inject(method = "canOcclude", at = @At("HEAD"), cancellable = true, require = 0)
    private void icecream$canOcclude(CallbackInfoReturnable<Boolean> cir) {
        if (IceCreamClient.seeThrough() && IceCreamClient.hidesBlock((BlockState) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "isSolidRender", at = @At("HEAD"), cancellable = true, require = 0)
    private void icecream$isSolidRender(CallbackInfoReturnable<Boolean> cir) {
        if (IceCreamClient.seeThrough() && IceCreamClient.hidesBlock((BlockState) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
