package lost.mixin;
import lost.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.MathHelper;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow protected abstract void setPos(double x, double y, double z);

    @Shadow protected abstract void setRotation(float yaw, float pitch);
    @Shadow protected abstract void moveBy(float forward, float up, float side);
    @Shadow protected abstract float clipToSpace(float distance);

    // roda no fim do update: sobrescreve a câmera calculada pelo jogo
    @Inject(method = "update", at = @At("TAIL"))
    private void lost$camera(World world, Entity e, boolean third, boolean inverse, float t, CallbackInfo ci) {
        if (!Features.freecam && !Features.freelook) return;
        boolean front = Features.freelook && LostClient.cfg.v(Config.FREELOOK, 0) == 1;
        setRotation(front ? Features.yaw + 180f : Features.yaw, front ? -Features.pitch : Features.pitch);
        if (Features.freecam) {
            setPos(MathHelper.lerp(t, Features.px, Features.x), MathHelper.lerp(t, Features.py, Features.y),
                MathHelper.lerp(t, Features.pz, Features.z));
        } else {
            var eye = e.getCameraPosVec(t);
            setPos(eye.x, eye.y, eye.z);
            moveBy(-clipToSpace(4.0f), 0f, 0f);
        }
    }

    @Shadow private Vec3d pos;

    // guarda a câmera final para desenhar os waypoints
    @Inject(method = "update", at = @At("TAIL"))
    private void lost$remember(World world, Entity e, boolean third, boolean inverse, float t, CallbackInfo ci) {
        Waypoints.camPos = pos;
        Waypoints.camRot.set(((Camera) (Object) this).getRotation());
    }
}
