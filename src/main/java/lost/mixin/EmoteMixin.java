package lost.mixin;
import lost.Emotes;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityModel.class)
public class EmoteMixin {
    @Inject(method = "setAngles(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;)V", at = @At("TAIL"))
    private void lost$emote(PlayerEntityRenderState state, CallbackInfo ci) {
        var player = MinecraftClient.getInstance().player;
        if (Emotes.current >= 0 && player != null && state.id == player.getId()) Emotes.pose((PlayerEntityModel) (Object) this);
    }
}
