package lost;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

public class ModuleConfigScreen extends Screen {
    private record Row(String label, Supplier<String> value, IntConsumer click, java.util.function.IntSupplier swatch) {
        Row(String label, Supplier<String> value, IntConsumer click) { this(label, value, click, null); }
    }

    private static final int[] ACCENTS = {0xFFAEAEAE, 0xFFFFFFFF, 0xFF55FFFF, 0xFFFF5555, 0xFF55FF55};
    private static final net.minecraft.util.Identifier BANNER = net.minecraft.util.Identifier.of("lostclient", "banner.png");

    private final int id;
    private final Screen parent;
    private int scroll;
    private Object waitId;
    private IntConsumer waiting;
    private long opened = System.currentTimeMillis();

    private int accent() { return ACCENTS[LostClient.cfg.accent % ACCENTS.length]; }
    private int pw() { return Math.min(470, width - 16); }
    private int ph() { return Math.min(280, height - 16); }
    private int px() { return (width - pw()) / 2; }
    private int py() { return (height - ph()) / 2; }

    private static Row header(String title) { return new Row(title, null, null); }
    private static Row onOff(String label, java.util.function.BooleanSupplier get, Runnable flip) {
        return new Row(label, () -> get.getAsBoolean() ? "Sim" : "Não", d -> flip.run());
    }
    private Row colorRow(String label, java.util.function.IntSupplier get, IntConsumer set) {
        return new Row(label, () -> String.format("#%06X", get.getAsInt() & 0xFFFFFF),
            d -> client.setScreen(new ColorScreen(this, get.getAsInt(), set)), get);
    }
    private Row keyRow(String label, KeyBinding k) {
        return new Row(label, () -> waitId == k ? "aperte..." : k.getBoundKeyLocalizedText().getString(), d -> {
            waitId = k;
            waiting = code -> {
                k.setBoundKey(InputUtil.Type.KEYSYM.createFromCode(code));
                KeyBinding.updateKeysByCode();
                client.options.write();
            };
        });
    }
    private void toggle(int id) {
        Config c = LostClient.cfg;
        if (c.click) client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.ui(net.minecraft.sound.SoundEvents.UI_BUTTON_CLICK, 1f));
        c.on[id] = !c.on[id];
        if (id == Config.SNEAK) client.options.getSneakToggled().setValue(c.on[id]);
    }

    private static void before(List<Row> r, String label, String title) {
        for (int i = 0; i < r.size(); i++)
            if (r.get(i).label().startsWith(label)) { r.add(i, header(title)); return; }
    }

    private boolean hudModule(int id) {
        for (int h : Config.HUD) if (h == id && id != Config.SAT) return true;
        return false;
    }

    private void styleRows(List<Row> r, int id) {
        Config c = LostClient.cfg;
        boolean hud = hudModule(id);
        if (!hud && id != Config.CROSS && id != Config.BLOCK && id != Config.SAT && id != Config.GLINT) return;
        r.add(colorRow(id == Config.GLINT ? "Cor do brilho" : "Cor principal", () -> c.style[id].color, v -> c.style[id].color = v));
        if (id != Config.GLINT) r.add(new Row("Modo de cor", () -> new String[]{"Sólida", "Degradê", "Arco-íris"}[c.style[id].mode],
            d -> c.style[id].mode = Math.floorMod(c.style[id].mode + d, 3)));
        if (!hud) return;
        r.add(new Row("Modelo pronto (clique)", () -> !c.style[id].showBg ? "Minimalista" : c.style[id].bar ? "Moderno" : "Clássico", d -> {
            Config.Style s = c.style[id];
            int next = Math.floorMod((!s.showBg ? 1 : s.bar ? 0 : 2) + d, 3);
            s.showBg = next != 1;
            s.bar = next == 0;
            s.depth = next == 0;
            s.icon = next != 1;
            s.rounded = next == 0;
            s.showBorder = next == 2;
        }));
        r.add(onOff("Negrito", () -> c.style[id].bold, () -> c.style[id].bold ^= true));
        r.add(onOff("Ícone", () -> c.style[id].icon, () -> c.style[id].icon ^= true));
        r.add(onOff("Barra lateral", () -> c.style[id].bar, () -> c.style[id].bar ^= true));
        r.add(colorRow("Cor do detalhe", () -> c.style[id].accent, v -> c.style[id].accent = v));
        r.add(onOff("Sombra do cartão", () -> c.style[id].depth, () -> c.style[id].depth ^= true));
        r.add(onOff("Rótulo com outra cor", () -> c.style[id].label, () -> c.style[id].label ^= true));
        r.add(colorRow("Cor do rótulo", () -> c.style[id].labelColor, v -> c.style[id].labelColor = v));
        r.add(colorRow("Segunda cor (degradê)", () -> c.style[id].color2, v -> c.style[id].color2 = v));
        r.add(onOff("Sombra no texto", () -> c.style[id].shadow, () -> c.style[id].shadow ^= true));
        r.add(onOff("Fundo", () -> c.style[id].showBg, () -> c.style[id].showBg ^= true));
        r.add(colorRow("Cor do fundo", () -> c.style[id].bg, v -> c.style[id].bg = v));
        r.add(onOff("Borda", () -> c.style[id].showBorder, () -> c.style[id].showBorder ^= true));
        r.add(colorRow("Cor da borda", () -> c.style[id].border, v -> c.style[id].border = v));
        r.add(onOff("Cantos arredondados", () -> c.style[id].rounded, () -> c.style[id].rounded ^= true));
        r.add(new Row("Espaçamento interno", () -> c.style[id].pad + " px", d -> c.style[id].pad = Math.floorMod(c.style[id].pad + d - 1, 8) + 1));
        for (int n = 0; n < Config.HUD_COUNT; n++) {
            if (Config.HUD[n] != id) continue;
            int i = n;
            r.add(new Row("Tamanho", () -> Math.round(c.scale[i] * 100) + "%",
                d -> c.scale[i] = Math.max(0.5f, Math.min(2.5f, c.scale[i] + d * 0.1f))));
        }
        r.add(new Row("Copiar este estilo para todos", () -> "aplicar", d -> {
            var gson = new com.google.gson.Gson();
            for (int h : Config.HUD) if (h != id) c.style[h] = gson.fromJson(gson.toJson(c.style[id]), Config.Style.class);
        }));
        r.add(new Row("Restaurar estilo", () -> "padrão", d -> c.style[id] = Config.def(id)));
    }

    ModuleConfigScreen(int moduleId) {
        this(moduleId, new ModuleListScreen());
    }

    ModuleConfigScreen(int moduleId, Screen parent) {
        super(Text.literal(Config.NAMES[moduleId]));
        this.id = moduleId;
        this.parent = parent;
    }

    private List<Row> rows() {
        Config c = LostClient.cfg;
        List<Row> r = new ArrayList<>();
        r.add(header("Geral"));
        r.add(new Row("Ativado", () -> c.on[id] ? "Sim" : "Não", d -> toggle(id)));
        r.add(new Row("Atalho liga/desliga", () -> "hot".equals(waitId) ? "aperte... (Esc limpa)"
            : c.hot[id] == 0 ? "Nenhum" : InputUtil.Type.KEYSYM.createFromCode(c.hot[id]).getLocalizedText().getString(), d -> {
            waitId = "hot";
            waiting = code -> c.hot[id] = code;
        }));
        r.add(header("Opções"));
        int start = r.size();
        for (int i = 0; i < Config.labels(id).length; i++) {
            int k = i;
            String label = Config.labels(id)[i];
            if (label.startsWith("Cor:") || label.startsWith("Fundo:") || label.startsWith("Sombra:")) continue;
            r.add(new Row(label.substring(0, label.indexOf(':')), () -> c.s(id, k),
                d -> c.opt[id][k] = Math.floorMod(c.opt[id][k] + d, Config.choices(id, k).length)));
        }
        if (id == Config.LUNGE) r.add(keyRow("Tecla do Lunge Swap", LostClient.lungeKey));
        if (id == Config.ZOOM) r.add(keyRow("Tecla do zoom", LostClient.zoomKey));
        if (id == Config.FREECAM) r.add(keyRow("Tecla do freecam", LostClient.freecamKey));
        if (id == Config.FREELOOK) r.add(keyRow("Tecla do freelook", LostClient.freelookKey));
        if (id == Config.AUTOMINE) r.add(new Row("Escolher blocos", () -> c.blocks.size() + " marcados", d -> client.setScreen(new BlockScreen(this))));
        if (id == Config.WAYPOINTS) r.add(keyRow("Tecla de criar waypoint", LostClient.waypointKey));
        if (id == Config.WAYPOINTS) r.add(new Row("Gerenciar waypoints", () -> "abrir", d -> client.setScreen(new WaypointScreen())));
        if (r.size() == start) r.remove(start - 1);
        int styleStart = r.size();
        styleRows(r, id);
        if (r.size() > styleStart) {
            r.add(styleStart, header("Cor e texto"));
            before(r, "Fundo", "Cartão");
        }
        return r;
    }

    private static void box(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 2, y, x + w - 2, y + h, color);
        ctx.fill(x, y + 2, x + 2, y + h - 2, color);
        ctx.fill(x + w - 2, y + 2, x + w, y + h - 2, color);
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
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
        int gx = x + 108, top = y + 26;
        String title = "< " + Config.NAMES[id];
        ctx.drawTextWithShadow(textRenderer, title, gx, y + 10, 0xFFFFFFFF);
        ctx.fill(x + 100, y + 8, x + 101, y + ph() - 8, 0xA0AEAEAE);

        int target = scroll;
        scroll = Math.round(Ui.anim(701, target, 18f));
        ctx.enableScissor(gx, top, x + pw() - 4, y + ph() - 6);
        List<Row> r = rows();
        for (int i = 0; i < r.size(); i++) {
            int ry = top + i * 22 - scroll, w = pw() - 116;
            if (r.get(i).value() == null) {
                String t = r.get(i).label().toUpperCase();
                ctx.drawTextWithShadow(textRenderer, t, gx + 2, ry + 9, accent());
                ctx.fill(gx + 8 + textRenderer.getWidth(t), ry + 12, gx + w, ry + 13, 0x60AEAEAE);
                continue;
            }
            float rh = Ui.anim(900 + i, in(mx, my, gx, ry, w, 20) ? 1f : 0f, 16f);
            Ui.round(ctx, gx, ry, w, 20, Ui.mix(0x703F3F3F, 0xA0696969, rh));
            ctx.fill(gx, ry + 4, gx + Math.round(rh * 2), ry + 16, accent());
            String v = r.get(i).value().get();
            ctx.drawTextWithShadow(textRenderer, r.get(i).label(), gx + 8, ry + 6, 0xFFFFFFFF);
            ctx.drawTextWithShadow(textRenderer, v, gx + w - 8 - textRenderer.getWidth(v), ry + 6, accent());
            if (r.get(i).swatch() != null) {
                int sx = gx + w - 30 - textRenderer.getWidth(v);
                ctx.fill(sx - 1, ry + 3, sx + 15, ry + 17, 0xFFAEAEAE);
                ctx.fill(sx, ry + 4, sx + 14, ry + 16, r.get(i).swatch().getAsInt() | 0xFF000000);
            }
        }
        ctx.disableScissor();
        scroll = target;
        super.render(ctx, mx, my, delta);
        ctx.getMatrices().popMatrix();
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int b = click.button();
        int x = px();
        if (in(mx, my, x + 108, py() + 6, 150, 16)) {
            client.setScreen(parent);
            return true;
        }
        int gx = x + 108, top = py() + 26;
        if (my < top || my > py() + ph() - 6) return false;
        List<Row> r = rows();
        for (int i = 0; i < r.size(); i++) {
            if (in(mx, my, gx, top + i * 22 - scroll, pw() - 116, 20)) {
                if (r.get(i).click() != null) r.get(i).click().accept(b == 1 ? -1 : 1);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        int total = rows().size() * 22;
        scroll = Math.max(0, Math.min(Math.max(0, total - (ph() - 32)), scroll - (int) (vertical * 22)));
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (waiting != null) {
            if (input.key() != 256) waiting.accept(input.key());
            else if (id >= 0) LostClient.cfg.hot[id] = 0;
            waiting = null;
            waitId = null;
            return true;
        }
        if (input.key() == 256) {
            client.setScreen(parent);
            return true;
        }
        if (LostClient.menuKey.matchesKey(input)) { close(); return true; }
        return super.keyPressed(input);
    }

    @Override
    public void removed() { LostClient.cfg.save(); }

    @Override
    public boolean shouldPause() { return false; }
}