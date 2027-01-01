package lost.mixin;
import lost.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.AssetInfo;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayerEntity.class)
public class CapeMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void lost$cape(CallbackInfoReturnable<SkinTextures> cir) {
        if ((Object) this != MinecraftClient.getInstance().player || !LostClient.cfg.cos[CosmeticFeature.CAPE]) return;
        var cape = new AssetInfo.TextureAssetInfo(Identifier.of("lostclient", "cape/logo"));
        SkinTextures s = cir.getReturnValue();
        cir.setReturnValue(new SkinTextures(s.body(), cape, cape, s.model(), s.secure()));
    }
}
