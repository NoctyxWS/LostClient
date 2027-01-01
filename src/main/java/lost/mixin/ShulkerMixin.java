package lost.mixin;
import lost.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;

@Mixin(HandledScreen.class)
public class ShulkerMixin {
    @Shadow protected Slot focusedSlot;

    @Inject(method = "drawMouseoverTooltip", at = @At("TAIL"))
    private void lost$preview(DrawContext ctx, int mouseX, int mouseY, CallbackInfo ci) {
        if (!LostClient.cfg.on[Config.SHULKER] || focusedSlot == null) return;
        ContainerComponent box = focusedSlot.getStack().get(DataComponentTypes.CONTAINER);
        if (box == null) return;
        int x = ctx.getScaledWindowWidth() / 2 - 81, y = LostClient.cfg.v(Config.SHULKER, 0) == 0 ? 4 : ctx.getScaledWindowHeight() - 60, i = 0;
        ctx.fill(x - 3, y - 3, x + 165, y + 57, 0xF0000000);
        for (ItemStack s : (Iterable<ItemStack>) box.stream()::iterator) {
            if (i >= 27) break;
            int sx = x + (i % 9) * 18, sy = y + (i / 9) * 18;
            ctx.drawItem(s, sx, sy);
            ctx.drawStackOverlay(net.minecraft.client.MinecraftClient.getInstance().textRenderer, s, sx, sy);
            i++;
        }
    }
}
