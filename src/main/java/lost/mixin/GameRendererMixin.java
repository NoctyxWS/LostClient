package lost.mixin;
import lost.Config;
import lost.LostClient;
import lost.Waypoints;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
    @Inject(method = "tiltViewWhenHurt", at = @At("HEAD"), cancellable = true)
    private void lost$noHurtCam(MatrixStack matrices, float tickProgress, CallbackInfo ci) {
        if (LostClient.cfg.on[Config.HURT]) ci.cancel();
    }

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void lost$zoom(Camera camera, float tickProgress, boolean changingFov, CallbackInfoReturnable<Float> cir) {
        if (changingFov) Waypoints.fov = cir.getReturnValueF()
            / (LostClient.cfg.on[Config.ZOOM] && LostClient.zoomKey.isPressed() ? new float[]{4, 2, 3, 6, 8}[LostClient.cfg.v(Config.ZOOM, 0) % 5] : 1f);
        if (changingFov && LostClient.cfg.on[Config.ZOOM] && LostClient.zoomKey.isPressed())
            cir.setReturnValue(cir.getReturnValueF() / new float[]{4, 2, 3, 6, 8}[LostClient.cfg.v(Config.ZOOM, 0) % 5]);
    }
}
