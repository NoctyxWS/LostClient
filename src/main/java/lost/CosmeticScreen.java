package lost;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

public class CosmeticScreen extends Screen {
    private static final String[] NAMES = {"Asas", "Chapéu", "Auréola", "Kitsune", "Capa Lost", "Aura", "Faixa Ninja", "Katana", "Orelhas", "Coroa"};
    private static final Item[] ICONS = {Items.ELYTRA, Items.LEATHER_HELMET, Items.GOLD_INGOT, Items.BONE_MEAL, Items.WHITE_BANNER,
        Items.BLAZE_POWDER, Items.STRING, Items.IRON_SWORD, Items.STRING, Items.GOLDEN_HELMET};
    private static final String[] SETS = {"Ninja", "Rei", "Anjo", "Guerreiro", "Limpar"};
    private static final int[][] PARTS = {{6, 7, 3}, {9, 4}, {0, 2}, {5, 7, 6}, {}};
    private static final int CW = 66, CH = 52;

    CosmeticScreen() { super(Text.literal("Cosméticos")); }

    private int left() { return (width - (4 * (CW + 4) + 130)) / 2; }
    private int top() { return Math.max(24, (height - 196) / 2); }

    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) { }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        Config c = LostClient.cfg;
        int x = left(), y = top(), div = x + 4 * (CW + 4) + 4;
        Ui.round(ctx, x - 8, y - 20, div + 134 - x, 216, 0xB8000000);
        ctx.drawTextWithShadow(textRenderer, "< COSMÉTICOS", x, y - 13, 0xFFFFFFFF);
        for (int i = 0; i < NAMES.length; i++) {
            int cx = x + i % 4 * (CW + 4), cy = y + i / 4 * (CH + 4);
            float h = Ui.anim(1100 + i, in(mx, my, cx, cy, CW, CH) ? 1f : 0f, 14f), k = Ui.anim(1120 + i, c.cos[i] ? 1f : 0f, 12f);
            cy -= Math.round(h * 2);
            if (k > 0.01f) Ui.round(ctx, cx - 1, cy - 1, CW + 2, CH + 2, Ui.mix(0x00FFFFFF, 0xFFAEAEAE, k));
            Ui.round(ctx, cx, cy, CW, CH, Ui.mix(Ui.mix(0xD0262626, 0xF0404040, k), 0xF0696969, h));
            ctx.drawItem(ICONS[i].getDefaultStack(), cx + CW / 2 - 8, cy + 8);
            ctx.drawTextWithShadow(textRenderer, NAMES[i], cx + (CW - textRenderer.getWidth(NAMES[i])) / 2, cy + 29, c.cos[i] ? 0xFFFFFFFF : 0xFF8C8C8C);
            ctx.fill(cx + CW / 2 - 8, cy + 42, cx + CW / 2 + 8, cy + 47, c.cos[i] ? 0xFF000000 | c.cosColor[i] : 0xFF000000);
        }
        ctx.drawTextWithShadow(textRenderer, "Conjuntos:", x, y + 172, 0xFFAEAEAE);
        for (int i = 0; i < SETS.length; i++) {
            int bx = x + i * 56;
            ctx.fill(bx, y + 182, bx + 52, y + 194, in(mx, my, bx, y + 182, 52, 12) ? 0xFF696969 : 0xFF3F3F3F);
            ctx.drawTextWithShadow(textRenderer, SETS[i], bx + (52 - textRenderer.getWidth(SETS[i])) / 2, y + 184, 0xFFFFFFFF);
        }
        ctx.fill(div, y - 4, div + 1, y + 192, 0xFFAEAEAE);
        InventoryScreen.drawEntity(ctx, div + 4, y, div + 124, y + 170, 62, 0.0625f, mx, my, client.player);
        ctx.drawTextWithShadow(textRenderer, "Direito: cor | F5: ver costas", div + 4, y + 182, 0xFF8C8C8C);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        Config c = LostClient.cfg;
        double mx = click.x(), my = click.y();
        int x = left(), y = top();
        if (in(mx, my, x, y - 16, 90, 14)) { client.setScreen(new HubScreen()); return true; }
        for (int i = 0; i < NAMES.length; i++) {
            if (!in(mx, my, x + i % 4 * (CW + 4), y + i / 4 * (CH + 4), CW, CH)) continue;
            int n = i;
            if (click.button() == 1) client.setScreen(new ColorScreen(this, 0xFF000000 | c.cosColor[n], v -> c.cosColor[n] = v & 0xFFFFFF));
            else c.cos[i] = !c.cos[i];
            return true;
        }
        for (int i = 0; i < SETS.length; i++) {
            if (!in(mx, my, x + i * 56, y + 182, 52, 12)) continue;
            java.util.Arrays.fill(c.cos, false);
            for (int part : PARTS[i]) c.cos[part] = true;
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (LostClient.menuKey.matchesKey(input)) { close(); return true; }
        return super.keyPressed(input);
    }

    @Override
    public void removed() { LostClient.cfg.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
