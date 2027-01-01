package lost.mixin;
import lost.Config;
import lost.LostClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public class HeldItemMixin {
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void lost$start(AbstractClientPlayerEntity p, float tick, float pitch, Hand hand, float swing, ItemStack item,
            float equip, MatrixStack m, OrderedRenderCommandQueue q, int light, CallbackInfo ci) {
        m.push();
        if (LostClient.cfg.on[Config.SHIELD] && item.isOf(Items.SHIELD)) m.translate(0.0f, new float[]{-0.2f, -0.32f, -0.1f}[LostClient.cfg.v(Config.SHIELD, 0) % 3], 0.0f);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void lost$end(AbstractClientPlayerEntity p, float tick, float pitch, Hand hand, float swing, ItemStack item,
            float equip, MatrixStack m, OrderedRenderCommandQueue q, int light, CallbackInfo ci) {
        m.pop();
    }

    private static final String ITEM = "renderItem(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;I)V";

    @Inject(method = ITEM, at = @At("HEAD"))
    private void lost$small(LivingEntity e, ItemStack item, ItemDisplayContext c, MatrixStack m, OrderedRenderCommandQueue q, int light, CallbackInfo ci) {
        m.push();
        if (LostClient.cfg.on[Config.SMALL] && c.isFirstPerson()) { float k = new float[]{0.7f, 0.5f, 0.85f}[LostClient.cfg.v(Config.SMALL, 0) % 3]; m.scale(k, k, k); }
    }

    @Inject(method = ITEM, at = @At("RETURN"))
    private void lost$smallEnd(LivingEntity e, ItemStack item, ItemDisplayContext c, MatrixStack m, OrderedRenderCommandQueue q, int light, CallbackInfo ci) {
        m.pop();
    }
}
