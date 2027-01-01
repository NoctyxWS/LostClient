package lost.mixin;
import lost.Config;
import lost.LostClient;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameOverlayRenderer.class)
public class OverlayMixin {
    @Inject(method = "renderFireOverlay", at = @At("HEAD"))
    private static void lost$lowFireStart(MatrixStack m, VertexConsumerProvider v, Sprite s, CallbackInfo ci) {
        m.push();
        if (LostClient.cfg.on[Config.FIRE]) m.translate(0.0f, new float[]{-0.3f, -0.45f, 0f}[LostClient.cfg.v(Config.FIRE, 0) % 3], 0.0f);
    }

    @Inject(method = "renderFireOverlay", at = @At("RETURN"))
    private static void lost$lowFireEnd(MatrixStack m, VertexConsumerProvider v, Sprite s, CallbackInfo ci) {
        m.pop();
    }
}
