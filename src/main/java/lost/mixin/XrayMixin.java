package lost.mixin;
import lost.*;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Block.class)
public class XrayMixin {
    @Inject(method = "shouldDrawSide", at = @At("HEAD"), cancellable = true)
    private static void lost$xray(BlockState state, BlockState other, Direction side, CallbackInfoReturnable<Boolean> cir) {
        if (!XrayManager.isEnabled()) return;
        cir.setReturnValue(XrayManager.shows(state));
    }
}
