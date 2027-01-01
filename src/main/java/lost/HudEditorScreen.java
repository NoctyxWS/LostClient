package lost;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

public class HudEditorScreen extends Screen {
    private static final net.minecraft.util.Identifier BANNER = net.minecraft.util.Identifier.of("lostclient", "banner.png");
    private int drag = -1, selected = -1, dx, dy;

    HudEditorScreen() { super(Text.literal("Editar HUD")); }

    private int sw(int n) { return (int) (Math.max(Hud.W[Config.HUD[n]], 20) * LostClient.cfg.scale[n] * Config.SCALES[LostClient.cfg.hudScale]); }
    private int sh(int n) { return (int) (Math.max(Hud.H[Config.HUD[n]], 9) * LostClient.cfg.scale[n] * Config.SCALES[LostClient.cfg.hudScale]); }
    private int accent() { return new int[]{0xFFAEAEAE, 0xFFFFFFFF, 0xFF55FFFF, 0xFFFF5555, 0xFF55FF55}[LostClient.cfg.accent % 5]; }

    private static void box(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x, y, x + w, y + 1, color);
        ctx.fill(x, y + h - 1, x + w, y + h, color);
        ctx.fill(x, y, x + 1, y + h, color);
        ctx.fill(x + w - 1, y, x + w, y + h, color);
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private int hovered(double mx, double my) {
        Config c = LostClient.cfg;
        for (int n = Config.HUD_COUNT - 1; n >= 0; n--) {
            int id = Config.HUD[n];
            if (id != Config.SAT && c.on[id] && in(mx, my, c.pos[n][0] - 4, c.pos[n][1] - 4, sw(n) + 8, sh(n) + 8)) return n;
        }
        return -1;
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        Config c = LostClient.cfg;
        ctx.fill(0, 0, width, height, 0x50000000);
        if (drag >= 0) {
            ctx.fill(width / 2, 0, width / 2 + 1, height, 0x60AEAEAE);
            ctx.fill(0, height / 2, width, height / 2 + 1, 0x60AEAEAE);
        }
        if (c.grid) {
            for (int gx = 0; gx < width; gx += 20) ctx.fill(gx, 0, gx + 1, height, 0x20FFFFFF);
            for (int gy = 0; gy < height; gy += 20) ctx.fill(0, gy, width, gy + 1, 0x20FFFFFF);
        }
        Hud.render(ctx, true);
        int over = drag >= 0 ? drag : hovered(mx, my);
        for (int n = 0; n < Config.HUD_COUNT; n++) {
            int id = Config.HUD[n];
            if (!c.on[id] || id == Config.SAT) continue;
            int x = c.pos[n][0] - 4, y = c.pos[n][1] - 4, w = sw(n) + 8, h = sh(n) + 8, col = n == over ? accent() : 0x70AEAEAE;
            ctx.fill(x, y, x + w, y + 1, col);
            ctx.fill(x, y + h - 1, x + w, y + h, col);
            ctx.fill(x, y, x + 1, y + h, col);
            ctx.fill(x + w - 1, y, x + w, y + h, col);
            if (n == over) ctx.drawTextWithShadow(textRenderer, Config.NAMES[id] + "  " + Math.round(c.scale[n] * 100) + "%",
                x, y > 12 ? y - 11 : y + h + 2, 0xFFFFFFFF);
        }
        box(ctx, width / 2 - 154, height - 54, 100, 20, 0xC03F3F3F);
        box(ctx, width / 2 + 54, height - 54, 100, 20, 0xC03F3F3F);
        ctx.drawTextWithShadow(textRenderer, "Voltar", width / 2 - 120, height - 48, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Restaurar", width / 2 + 78, height - 48, 0xFFFFFFFF);
        String help = "Arraste para mover  •  Rodinha muda o tamanho  •  Setas: mover  •  R: tamanho  •  Del: desativar  •  Direito: opções";
        ctx.drawTextWithShadow(textRenderer, help, (width - textRenderer.getWidth(help)) / 2, height - 24, 0xFFAEAEAE);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        Config c = LostClient.cfg;
        double mx = click.x(), my = click.y();
        int b = click.button();
        if (in(mx, my, width / 2 - 154, height - 54, 100, 20)) { client.setScreen(new ModuleListScreen()); return true; }
        if (in(mx, my, width / 2 + 54, height - 54, 100, 20)) { c.pos = Config.defaults(); c.scale = Config.ones(); return true; }
        int n = hovered(mx, my);
        if (n >= 0 && b == 1) { client.setScreen(new ModuleConfigScreen(Config.HUD[n])); }
        else if (n >= 0) { drag = n; selected = n; dx = (int) mx - c.pos[n][0]; dy = (int) my - c.pos[n][1]; }
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (drag < 0) return false;
        int w = sw(drag), h = sh(drag);
        int x = Math.max(0, Math.min(width - w, (int) click.x() - dx));
        int y = Math.max(0, Math.min(height - h, (int) click.y() - dy));
        if (LostClient.cfg.snap) {
            if (Math.abs(x + w / 2 - width / 2) < 5) x = width / 2 - w / 2;
            if (Math.abs(y + h / 2 - height / 2) < 5) y = height / 2 - h / 2;
            if (x < 7) x = 4;
            if (y < 7) y = 4;
            if (width - x - w < 7) x = width - w - 4;
        }
        LostClient.cfg.pos[drag][0] = x;
        LostClient.cfg.pos[drag][1] = y;
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) { drag = -1; return true; }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        int n = hovered(mx, my);
        if (n >= 0) LostClient.cfg.scale[n] = Math.max(0.5f, Math.min(2.5f, LostClient.cfg.scale[n] + (vertical > 0 ? 0.1f : -0.1f)));
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (selected >= 0 && input.key() >= 262 && input.key() <= 265) {
            int[] p = LostClient.cfg.pos[selected];
            if (input.key() == 262) p[0]++;
            else if (input.key() == 263) p[0]--;
            else if (input.key() == 264) p[1]++;
            else p[1]--;
            return true;
        }
        if (selected >= 0 && input.key() == 261) {
            LostClient.cfg.on[Config.HUD[selected]] = false;
            selected = -1;
            return true;
        }
        if (selected >= 0 && input.key() == 82) {
            LostClient.cfg.scale[selected] = 1f;
            return true;
        }
        if (input.key() == 256 || LostClient.menuKey.matchesKey(input)) {
            client.setScreen(new ModuleListScreen());
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public void removed() { LostClient.cfg.save(); }

    @Override
    public boolean shouldPause() { return false; }
}