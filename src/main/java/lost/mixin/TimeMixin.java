package lost.mixin;
import lost.Config;
import lost.LostClient;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientWorld.Properties.class)
public class TimeMixin {
    @Inject(method = "getTimeOfDay", at = @At("HEAD"), cancellable = true)
    private void lost$time(CallbackInfoReturnable<Long> cir) {
        if (LostClient.cfg.on[Config.TIME]) cir.setReturnValue(new long[]{6000, 12500, 18000, 0}[LostClient.cfg.v(Config.TIME, 0) % 4]);
    }
}
