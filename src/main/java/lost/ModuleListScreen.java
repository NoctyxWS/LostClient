package lost;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.item.Items;

public class ModuleListScreen extends Screen {
    private static final String[] SIDE = {"Todos", "HUD", "Visual", "Jogo", "Waypoints", "Editar HUD", "Configurações"};
    private static final int[] ACCENTS = {0xFFAEAEAE, 0xFFFFFFFF, 0xFF55FFFF, 0xFFFF5555, 0xFF55FF55};
    private static final int[] CAT = {1,1,1,1,1,1, 2,2,2,2,3,2, 1,1,1,1,1,2,2,3,1, 3,3,3,3,2,1,2,2,2, 3,3,3,3,3, 3,3};
    private static final int CW = 84, CH = 62;
    private static final net.minecraft.util.Identifier BACKGROUND = net.minecraft.util.Identifier.of("lostclient", "background.png");
    private static final net.minecraft.util.Identifier BANNER = net.minecraft.util.Identifier.of("lostclient", "banner.png");

    private TextFieldWidget search;
    private int cat = 0, scroll;
    private long opened = System.currentTimeMillis();

    private int pw() { return Math.min(470, width - 16); }
    private int ph() { return Math.min(280, height - 16); }
    private int px() { return (width - pw()) / 2; }
    private int py() { return (height - ph()) / 2; }
    private int cols() { return Math.max(1, (pw() - 112) / (CW + 4)); }
    private int accent() { return ACCENTS[LostClient.cfg.accent % ACCENTS.length]; }
    private int sideY(int i) { return i < 4 ? py() + 56 + i * 20 : py() + ph() - 66 + (i - 4) * 20; }

    private List<Integer> mods() {
        List<Integer> l = new ArrayList<>();
        for (int i = 0; i < Config.NAMES.length; i++) {
            String q = search.getText().toLowerCase();
            if (q.isEmpty() ? cat == 0 || CAT[i] == cat : Config.NAMES[i].toLowerCase().contains(q)) l.add(i);
        }
        return l;
    }

    ModuleListScreen() { super(Text.literal("LostClient")); }

    @Override
    protected void init() {
        search = new TextFieldWidget(textRenderer, px() + pw() - 128, py() + 6, 118, 14, Text.literal("Pesquisar"));
        search.setPlaceholder(Text.literal("Pesquisar..."));
        search.setChangedListener(t -> scroll = 0);
        addDrawableChild(search);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        Config c = LostClient.cfg;
        float anim = !c.animation ? 1f : Math.min(1f, (System.currentTimeMillis() - opened) / 140f);
        int slide = (int) ((1 - anim) * (1 - anim) * 14);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(0, slide);
        int x = px(), y = py(), alpha = new int[]{0x90, 0x60, 0xC8}[c.opacity % 3] << 24;
        Ui.round(ctx, x, y, pw(), ph(), alpha);
        ctx.fill(x + 8, y + ph() - 2, x + pw() - 8, y + ph() - 1, accent() & 0x80FFFFFF);
        ctx.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, BANNER, x + 6, y + 4, 0f, 0f, 88, 50, 352, 198, 352, 198);
        int selected = cat;
        int slideY = Math.round(Ui.anim(700, sideY(selected), 18f));
        Ui.round(ctx, x + 6, slideY, 88, 18, 0x90696969);
        ctx.fill(x + 6, slideY + 3, x + 8, slideY + 15, accent());
        for (int i = 0; i < SIDE.length; i++) {
            int sy = sideY(i);
            float h = Ui.anim(710 + i, in(mx, my, x + 6, sy, 88, 18) ? 1f : 0f, 16f);
            if (h > 0.01f && i != selected) Ui.round(ctx, x + 6, sy, 88, 18, (int) (h * 0x40) << 24 | 0xAEAEAE);
            ctx.drawTextWithShadow(textRenderer, SIDE[i], x + 14 + Math.round(h * 3), sy + 5, i == selected ? 0xFFFFFFFF : 0xFFAEAEAE);
        }
        ctx.fill(x + 100, y + 8, x + 101, y + ph() - 8, 0xA0AEAEAE);

        int gx = x + 108, top = y + 26;
        ctx.drawTextWithShadow(textRenderer, "Módulos", gx, y + 10, 0xFFFFFFFF);
        if (c.bgImage % 4 != 3) {
            int gw = x + pw() - 4 - gx, gh = y + ph() - 6 - top;
            int rw = Math.min(836, 470 * gw / gh), rh = Math.min(470, 836 * gh / gw);
            int tint = new int[]{0x38, 0x60, 0x99}[c.bgImage % 3] << 24 | 0xFFFFFF;
            ctx.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, BACKGROUND, gx, top,
                (836 - rw) / 2f, (470 - rh) / 2f, gw, gh, rw, rh, 836, 470, tint);
        }
        int target = scroll;
        scroll = Math.round(Ui.anim(701, target, 18f));
        ctx.enableScissor(gx, top, x + pw() - 4, y + ph() - 6);
        List<Integer> l = mods();
        for (int n = 0; n < l.size(); n++) {
            int id = l.get(n), cx = gx + (n % cols()) * (CW + 4), cy = top + (n / cols()) * (CH + 4) - scroll;
            boolean on = c.on[id], hover = in(mx, my, cx, cy, CW, CH);
            float h = Ui.anim(500 + id, hover ? 1f : 0f, 14f), k = Ui.anim(600 + id, on ? 1f : 0f, 14f);
            float enter = !c.animation ? 1f : Math.max(0f, Math.min(1f, (System.currentTimeMillis() - opened - n * 16) / 180f));
            cy += Math.round((1 - enter) * (1 - enter) * 18 - h * 2);
            if (h > 0.01f) Ui.round(ctx, cx + 1, cy + 3, CW, CH, (int) (h * 0x50) << 24);
            Ui.round(ctx, cx, cy, CW, CH, Ui.mix(Ui.mix(0x703F3F3F, 0x90505050, k), 0xB0696969, h));
            int line = Math.round((CW - 8) * k / 2);
            ctx.fill(cx + CW / 2 - line, cy, cx + CW / 2 + line, cy + 1, accent());
            ctx.drawItem(MenuConstants.ICONS[id].getDefaultStack(), cx + CW / 2 - 8, cy + 9);
            ctx.drawTextWithShadow(textRenderer, "⚙", cx + CW - 11, cy + 4, hover ? accent() : 0xFF8C8C8C);
            String name = textRenderer.trimToWidth(Config.NAMES[id], CW - 6);
            ctx.drawTextWithShadow(textRenderer, name, cx + (CW - textRenderer.getWidth(name)) / 2, cy + 30, Ui.mix(0xFF8C8C8C, 0xFFFFFFFF, k));
            int sx = cx + CW / 2 - 14, sy = cy + CH - 16;
            Ui.round(ctx, sx, sy, 28, 11, Ui.mix(0xC0000000, accent(), k));
            Ui.round(ctx, sx + 1 + Math.round(17 * k), sy + 1, 9, 9, Ui.mix(0xFF8C8C8C, 0xFF101010, k));
        }
        ctx.disableScissor();
        scroll = target;
        super.render(ctx, mx, my, delta);
        if (c.tips && my >= top && my < y + ph() - 6) {
            List<Integer> shown = mods();
            for (int n = 0; n < shown.size(); n++) {
                if (in(mx, my, gx + (n % cols()) * (CW + 4), top + (n / cols()) * (CH + 4) - scroll, CW, CH))
                    ctx.drawTooltip(textRenderer, Text.literal(MenuConstants.DESC[shown.get(n)]), mx, my);
            }
        }
        ctx.getMatrices().popMatrix();
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.gui.Click click, boolean doubled) {
        Config c = LostClient.cfg;
        double mx = click.x(), my = click.y();
        int b = click.button();
        if (search.visible && super.mouseClicked(click, doubled)) return true;
        int x = px();
        for (int i = 0; i < SIDE.length; i++) {
            if (!in(mx, my, x + 6, sideY(i), 88, 18)) continue;
            if (i == 4) client.setScreen(new WaypointScreen());
            else if (i == 5) client.setScreen(new HudEditorScreen());
            else if (i == 6) client.setScreen(new ConfigScreen());
            else { cat = i; scroll = 0; opened = System.currentTimeMillis(); Ui.set(701, 0); }
            return true;
        }
        int gx = x + 108, top = py() + 26;
        if (my < top || my > py() + ph() - 6) return false;
        List<Integer> l = mods();
        for (int n = 0; n < l.size(); n++) {
            int cx = gx + (n % cols()) * (CW + 4), cy = top + (n / cols()) * (CH + 4) - scroll;
            if (!in(mx, my, cx, cy, CW, CH)) continue;
            if (b == 1 || in(mx, my, cx + CW - 18, cy, 18, 16)) client.setScreen(new ModuleConfigScreen(l.get(n)));
            else {
                c.on[l.get(n)] = !c.on[l.get(n)];
                if (l.get(n) == Config.SNEAK) client.options.getSneakToggled().setValue(c.on[l.get(n)]);
            }
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        int total = (mods().size() + cols() - 1) / cols() * (CH + 4);
        scroll = Math.max(0, Math.min(Math.max(0, total - (ph() - 32)), scroll - (int) (vertical * 22)));
        return true;
    }

    @Override
    public boolean keyPressed(net.minecraft.client.input.KeyInput input) {
        if (input.key() == 256) { close(); return true; }
        if (LostClient.menuKey.matchesKey(input)) { close(); return true; }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() { return false; }
}