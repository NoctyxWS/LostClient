package lost.mixin;
import lost.XrayManager;
import net.minecraft.block.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// só é aplicado quando o Sodium está instalado (feito para o 0.8.14)
@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.model.AbstractBlockRenderContext", remap = false)
public class SodiumXrayMixin {
    @Shadow protected BlockState state;

    @Inject(method = "isFaceCulled", at = @At("HEAD"), cancellable = true, remap = false)
    private void lost$xray(CallbackInfoReturnable<Boolean> cir) {
        if (XrayManager.isEnabled()) cir.setReturnValue(!XrayManager.shows(state));
    }
}
