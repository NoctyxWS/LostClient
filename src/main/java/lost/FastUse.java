package lost;
import lost.mixin.ClientAccessor;
import lost.mixin.MerchantAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.MerchantScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.SelectMerchantTradeC2SPacket;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

// Fast XP e Trade All
public class FastUse {
    private static MerchantScreen trading;
    private static int trade, wait, left;

    private static int opt(int k) { return LostClient.cfg.v(Config.FASTUSE, k); }

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof MerchantScreen shop) || !LostClient.cfg.on[Config.FASTUSE] || opt(2) != 0) return;
            Screens.getButtons(screen).add(ButtonWidget.builder(Text.literal("Trade All"), b -> {
                // vale só para a troca selecionada no momento do clique
                trading = shop;
                trade = ((MerchantAccessor) shop).lost$selected();
                wait = 0;
                left = 2000; // trava de segurança
            }).dimensions(w / 2 + 40, Math.max(2, h / 2 - 107), 80, 20).build());
        });
    }

    static void tick(MinecraftClient mc) {
        Config c = LostClient.cfg;
        if (mc.player == null) { trading = null; return; }
        if (c.on[Config.FASTUSE] && opt(0) == 0) {
            boolean xp = mc.player.getMainHandStack().isOf(Items.EXPERIENCE_BOTTLE) || mc.player.getOffHandStack().isOf(Items.EXPERIENCE_BOTTLE);
            int delay = new int[]{0, 1, 2}[opt(1) % 3];
            var access = (ClientAccessor) mc;
            if ((xp || opt(4) == 1) && access.lost$getUseCooldown() > delay) access.lost$setUseCooldown(delay);
        }
        if (trading == null) return;
        if (mc.currentScreen != trading || !c.on[Config.FASTUSE]) { trading = null; return; }
        if (wait-- > 0) return;
        int speed = opt(3) % 4;
        wait = new int[]{0, 1, 3, 8}[speed];
        // na velocidade máxima faz todas as trocas no mesmo tick
        for (int i = speed == 0 ? 256 : 1; i > 0 && trading != null; i--) step(mc);
    }

    private static void step(MinecraftClient mc) {
        var handler = trading.getScreenHandler();
        var offers = handler.getRecipes();
        if (left-- <= 0 || trade < 0 || trade >= offers.size() || offers.get(trade).isDisabled()) { done(mc, "troca esgotada"); return; }
        if (handler.getSlot(2).hasStack()) {
            mc.interactionManager.clickSlot(handler.syncId, 2, 0, SlotActionType.QUICK_MOVE, mc.player);
            if (handler.getSlot(2).hasStack() && mc.player.getInventory().getEmptySlot() < 0) done(mc, "inventário cheio");
            return;
        }
        // recoloca os itens do inventário na troca escolhida
        handler.setRecipeIndex(trade);
        handler.switchTo(trade);
        mc.getNetworkHandler().sendPacket(new SelectMerchantTradeC2SPacket(trade));
        if (!handler.getSlot(2).hasStack()) done(mc, "sem itens para trocar");
    }

    private static void done(MinecraftClient mc, String why) {
        trading = null;
        mc.player.sendMessage(Text.literal("Trade All parou: " + why), true);
    }
}
