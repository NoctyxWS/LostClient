package lost;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

// seletor de cor: quadrado de saturação/brilho, barra de matiz, transparência, HEX e cores prontas
public class ColorScreen extends Screen {
    private static final int[] PRESETS = {0xFFFFFF, 0xAEAEAE, 0x696969, 0x000000, 0xFF5555, 0xFFAA00, 0xFFFF55, 0x55FF55, 0x55FFFF, 0x5577FF, 0xAA55FF, 0xFF55FF};
    private static final int S = 96;
    private final Screen parent;
    private final IntConsumer out;
    private final int original;
    private float hue, sat, val;
    private int alpha, drag;
    private TextFieldWidget hex;
    private boolean syncing;

    ColorScreen(Screen parent, int color, IntConsumer out) {
        super(Text.literal("Cor"));
        this.parent = parent;
        this.out = out;
        original = color;
        set(color);
    }

    private void set(int argb) {
        float[] h = java.awt.Color.RGBtoHSB(argb >> 16 & 255, argb >> 8 & 255, argb & 255, null);
        hue = h[0]; sat = h[1]; val = h[2];
        alpha = argb >>> 24;
    }

    private int color() { return alpha << 24 | (java.awt.Color.HSBtoRGB(hue, sat, val) & 0xFFFFFF); }
    private int left() { return width / 2 - 82; }
    private int top() { return Math.max(24, height / 2 - 90); }

    private void apply() {
        out.accept(color());
        syncing = true;
        hex.setText(String.format("#%06X", color() & 0xFFFFFF));
        syncing = false;
    }

    @Override
    protected void init() {
        hex = new TextFieldWidget(textRenderer, left(), top() + S + 46, 76, 16, Text.literal("HEX"));
        hex.setMaxLength(7);
        hex.setText(String.format("#%06X", color() & 0xFFFFFF));
        hex.setChangedListener(t -> {
            String c = t.replace("#", "");
            if (!syncing && c.matches("[0-9a-fA-F]{6}")) {
                set(alpha << 24 | Integer.parseInt(c, 16));
                out.accept(color());
            }
        });
        addDrawableChild(hex);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) { }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        int x = left(), y = top();
        ctx.fill(x - 10, y - 20, x + 174, y + S + 92, 0xD0000000);
        ctx.drawTextWithShadow(textRenderer, "Escolher cor", x, y - 13, 0xFFFFFFFF);
        for (int i = 0; i < S; i += 2)
            ctx.fillGradient(x + i, y, x + i + 2, y + S, 0xFF000000 | java.awt.Color.HSBtoRGB(hue, i / (float) S, 1f), 0xFF000000);
        int cx = x + (int) (sat * S), cy = y + (int) ((1 - val) * S);
        ctx.fill(cx - 3, cy - 3, cx + 3, cy + 3, 0xFFFFFFFF);
        ctx.fill(cx - 2, cy - 2, cx + 2, cy + 2, color() | 0xFF000000);
        for (int i = 0; i < 6; i++)
            ctx.fillGradient(x + 104, y + i * 16, x + 118, y + i * 16 + 16,
                0xFF000000 | java.awt.Color.HSBtoRGB(i / 6f, 1f, 1f), 0xFF000000 | java.awt.Color.HSBtoRGB((i + 1) / 6f, 1f, 1f));
        ctx.fill(x + 102, y + (int) (hue * (S - 2)), x + 120, y + (int) (hue * (S - 2)) + 2, 0xFFFFFFFF);
        ctx.fillGradient(x + 128, y, x + 142, y + S, color() | 0xFF000000, color() & 0xFFFFFF);
        int ay = y + (int) ((1 - alpha / 255f) * (S - 2));
        ctx.fill(x + 126, ay, x + 144, ay + 2, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, alpha * 100 / 255 + "%", x + 146, y + S - 9, 0xFFAEAEAE);
        for (int i = 0; i < PRESETS.length; i++) ctx.fill(x + i * 13, y + S + 8, x + i * 13 + 11, y + S + 19, 0xFF000000 | PRESETS[i]);
        ctx.fill(x, y + S + 25, x + 76, y + S + 40, original | 0xFF000000);
        ctx.fill(x + 78, y + S + 25, x + 156, y + S + 40, color() | 0xFF000000);
        ctx.fill(x + 84, y + S + 46, x + 156, y + S + 62, 0xFF3F3F3F);
        ctx.drawTextWithShadow(textRenderer, "Pronto", x + 103, y + S + 50, 0xFFFFFFFF);
        ctx.drawTextWithShadow(textRenderer, "Clique na cor antiga para voltar", x, y + S + 72, 0xFF8C8C8C);
        super.render(ctx, mx, my, delta);
    }

    private void pick(double mx, double my) {
        float u = (float) Math.max(0, Math.min(1, (mx - left()) / S)), v = (float) Math.max(0, Math.min(1, (my - top()) / S));
        if (drag == 1) { sat = u; val = 1 - v; }
        if (drag == 2) hue = Math.min(v, 0.999f);
        if (drag == 3) alpha = Math.round((1 - v) * 255);
        apply();
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x() - left(), my = click.y() - top();
        drag = my < 0 || my >= S ? 0 : mx >= 0 && mx < S ? 1 : mx >= 102 && mx < 120 ? 2 : mx >= 126 && mx < 144 ? 3 : 0;
        if (drag != 0) { pick(click.x(), click.y()); return true; }
        int i = (int) (mx / 13);
        if (my >= S + 8 && my < S + 19 && mx >= 0 && i < PRESETS.length) { set(alpha << 24 | PRESETS[i]); apply(); return true; }
        if (my >= S + 25 && my < S + 40 && mx >= 0 && mx < 76) { set(original); apply(); return true; }
        if (my >= S + 46 && my < S + 62 && mx >= 84 && mx < 156) { close(); return true; }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double ox, double oy) {
        if (drag == 0) return super.mouseDragged(click, ox, oy);
        pick(click.x(), click.y());
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) { drag = 0; return super.mouseReleased(click); }

    @Override
    public void close() { LostClient.cfg.save(); client.setScreen(parent); }

    @Override
    public boolean shouldPause() { return false; }
}
