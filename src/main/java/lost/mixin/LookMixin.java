package lost.mixin;
import lost.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;

@Mixin(Entity.class)
public class LookMixin {
    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    private void lost$look(double x, double y, CallbackInfo ci) {
        if ((Features.freecam || Features.freelook) && (Object) this == MinecraftClient.getInstance().player) {
            Features.yaw += (float) x * 0.15f;
            Features.pitch = Math.max(-90f, Math.min(90f, Features.pitch + (float) y * 0.15f));
            ci.cancel();
        }
    }
}
