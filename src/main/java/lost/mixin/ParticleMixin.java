package lost.mixin;
import lost.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;

@Mixin(ParticleManager.class)
public class ParticleMixin {
    private int lost$n;

    // com o módulo ligado, só 1 a cada 4 partículas aparece
    @Inject(method = "addParticle(Lnet/minecraft/client/particle/Particle;)V", at = @At("HEAD"), cancellable = true)
    private void lost$less(Particle p, CallbackInfo ci) {
        if (LostClient.cfg.on[Config.PARTICLES] && (lost$n++ % 20) >= new int[]{5, 2, 10, 0}[LostClient.cfg.v(Config.PARTICLES, 0) % 4]) ci.cancel();
    }
}
