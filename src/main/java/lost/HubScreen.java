package lost;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

// tela inicial do Shift direito
public class HubScreen extends Screen {
    HubScreen() { super(Text.literal("LostClient")); }

    private final long opened = System.currentTimeMillis();

    private void button(DrawContext ctx, int y, String label, int mx, int my, int n) {
        boolean over = mx >= width / 2 - 70 && mx < width / 2 + 70 && my >= y && my < y + 24;
        float h = Ui.anim(1000 + n, over ? 1f : 0f, 14f);
        float enter = !LostClient.cfg.animation ? 1f : Math.max(0f, Math.min(1f, (System.currentTimeMillis() - opened - n * 70) / 220f));
        int x = width / 2 - 70 - Math.round(h * 6), w = 140 + Math.round(h * 12);
        y += Math.round((1 - enter) * (1 - enter) * 30);
        Ui.round(ctx, x, y, w, 24, Ui.mix(0xC0262626, 0xF0696969, h));
        ctx.fill(x + 2, y + 6, x + 4, y + 18, 0xFFAEAEAE);
        ctx.fill(x + w / 2 - Math.round(h * w / 3), y + 23, x + w / 2 + Math.round(h * w / 3), y + 24, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, label, width / 2 - textRenderer.getWidth(label) / 2, y + 8, 0xFFFFFFFF);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) { }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        ctx.fill(0, 0, width, height, 0x60000000);
        int y = height / 2 - 84;
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, Identifier.of("lostclient", "banner.png"), width / 2 - 70, y, 0f, 0f, 140, 79, 352, 198, 352, 198);
        button(ctx, y + 88, "Mods Lost", mx, my, 0);
        button(ctx, y + 116, "Cosméticos", mx, my, 1);
        button(ctx, y + 144, "Emotes", mx, my, 2);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int y = height / 2 - 84;
        if (mx < width / 2 - 70 || mx >= width / 2 + 70) return false;
        if (my >= y + 88 && my < y + 112) client.setScreen(new ModuleListScreen());
        else if (my >= y + 116 && my < y + 140) client.setScreen(new CosmeticScreen());
        else if (my >= y + 144 && my < y + 168) client.setScreen(new EmoteScreen());
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (LostClient.menuKey.matchesKey(input)) { close(); return true; }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() { return false; }
}
