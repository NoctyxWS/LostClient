package lost;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

// roda de emotes
public class EmoteScreen extends Screen {
    // as 5 primeiras fatias têm emote; as outras ficam vazias
    private static final String[] NAMES = {"Acenar", "Sentar", "Passinho", "Bandeirão", "Take the L", "", "", ""};
    private static final Item[] ICONS = {Items.FEATHER, Items.OAK_STAIRS, Items.MUSIC_DISC_CAT, Items.WHITE_BANNER, Items.FIREWORK_ROCKET};
    private static final int R = 110, HOLE = 42;
    private final long opened = System.currentTimeMillis();

    EmoteScreen() { super(Text.literal("Emotes")); }

    // fatia embaixo do ponto, ou -1
    private int slice(double dx, double dy, double r) {
        double d = Math.hypot(dx, dy);
        if (d < HOLE || d > r) return -1;
        return (int) Math.floor((Math.atan2(dy, dx) + Math.PI / 2 + Math.PI / 8 + Math.PI * 2) / (Math.PI / 4)) % 8;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) { }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        int cx = width / 2, cy = height / 2;
        float in = !LostClient.cfg.animation ? 1f : Math.min(1f, (System.currentTimeMillis() - opened) / 160f);
        int r = (int) (R * (0.6f + 0.4f * (1 - (1 - in) * (1 - in))));
        int over = slice(mx - cx, my - cy, R + 20);
        ctx.fill(0, 0, width, height, (int) (in * 0x60) << 24);
        for (int y = -r; y < r; y += 2) { // desenha em faixas, juntando pixels da mesma cor
            int start = -r, color = 0;
            for (int x = -r; x <= r; x += 2) {
                int s = x == r ? -1 : slice(x + 1, y + 1, r);
                int c = s < 0 ? 0 : s == over ? 0xE0AEAEAE : s % 2 == 0 ? 0xD0262626 : 0xD03A3A3A;
                if (c != color) {
                    if (color != 0) ctx.fill(cx + start, cy + y, cx + x, cy + y + 2, color);
                    start = x;
                    color = c;
                }
            }
        }
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 - Math.PI / 2;
            int x = cx + (int) (Math.cos(a) * r * 0.69), y = cy + (int) (Math.sin(a) * r * 0.69);
            if (i >= ICONS.length) continue;
            ctx.drawItem(ICONS[i].getDefaultStack(), x - 8, y - 12);
            ctx.drawTextWithShadow(textRenderer, NAMES[i], x - textRenderer.getWidth(NAMES[i]) / 2, y + 6, 0xFFFFFFFF);
        }
        String center = over < 0 || NAMES[over].isEmpty() ? "Emotes" : NAMES[over];
        ctx.drawTextWithShadow(textRenderer, center, cx - textRenderer.getWidth(center) / 2, cy - 4, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int i = slice(click.x() - width / 2, click.y() - height / 2, R + 20);
        if (i >= 0 && i < ICONS.length) {
            Emotes.play(client, i);
            close();
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (LostClient.emoteKey.matchesKey(input)) { close(); return true; }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() { return false; }
}
