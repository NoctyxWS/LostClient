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
import net.minecraft.text.Text;

public class ConfigScreen extends Screen {
    private record Row(String label, Supplier<String> value, IntConsumer click, java.util.function.IntSupplier swatch) {
        Row(String label, Supplier<String> value, IntConsumer click) { this(label, value, click, null); }
    }

    private static final int[] ACCENTS = {0xFFAEAEAE, 0xFFFFFFFF, 0xFF55FFFF, 0xFFFF5555, 0xFF55FF55};
    private static final net.minecraft.util.Identifier BANNER = net.minecraft.util.Identifier.of("lostclient", "banner.png");
    private static final String[] DESC = {"Tecla para abrir o menu", "Tecla para abrir waypoints", "Tecla para abrir emotes",
        "Intensidade da imagem de fundo", "Animações no menu e HUD", "Mostrar descrições dos módulos",
        "Aviso ao usar atalho de módulo", "Som de clique no menu", "Desliga todos os módulos de uma vez",
        "Transparência do menu", "Cor de destaque do menu", "Restaura posições padrão do HUD",
        "Escala geral do HUD", "Ímã no editor de HUD", "Grade no editor de HUD", "Negrito em todos os textos",
        "Cor de todos os textos", "Cor de todos os fundos", "Carregar/salvar perfil 1", "Carregar/salvar perfil 2", "Carregar/salvar perfil 3"};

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

    private static void before(List<Row> r, String label, String title) {
        for (int i = 0; i < r.size(); i++)
            if (r.get(i).label().startsWith(label)) { r.add(i, header(title)); return; }
    }

    ConfigScreen() { super(Text.literal("Configurações")); }

    private List<Row> rows() {
        Config c = LostClient.cfg;
        List<Row> r = new ArrayList<>();
        r.add(keyRow("Tecla do menu", LostClient.menuKey));
        r.add(keyRow("Tecla dos waypoints", LostClient.waypointsKey));
        r.add(keyRow("Tecla dos emotes", LostClient.emoteKey));
        r.add(new Row("Imagem de fundo", () -> new String[]{"Fraca", "Média", "Forte", "Desligada"}[c.bgImage % 4], d -> c.bgImage = Math.floorMod(c.bgImage + d, 4)));
        r.add(onOff("Animações (menu e HUD)", () -> c.animation, () -> c.animation ^= true));
        r.add(onOff("Descrições dos módulos", () -> c.tips, () -> c.tips ^= true));
        r.add(onOff("Aviso ao usar atalho", () -> c.notify, () -> c.notify ^= true));
        r.add(onOff("Som de clique", () -> c.click, () -> c.click ^= true));
        r.add(new Row("Desligar todos os módulos", () -> "clique", d -> {
            java.util.Arrays.fill(c.on, false);
            client.options.getSneakToggled().setValue(false);
        }));
        r.add(new Row("Transparência", () -> new String[]{"Média", "Alta", "Baixa"}[c.opacity % 3], d -> c.opacity = Math.floorMod(c.opacity + d, 3)));
        r.add(new Row("Cor de destaque", () -> new String[]{"Cinza", "Branco", "Ciano", "Vermelho", "Verde"}[c.accent % 5], d -> c.accent = Math.floorMod(c.accent + d, 5)));
        r.add(new Row("Restaurar posições do HUD", () -> "clique", d -> { c.pos = Config.defaults(); c.scale = Config.ones(); }));
        r.add(new Row("Escala geral do HUD", () -> Math.round(Config.SCALES[c.hudScale] * 100) + "%",
            d -> c.hudScale = Math.floorMod(c.hudScale + d, Config.SCALES.length)));
        r.add(onOff("Ímã no editor", () -> c.snap, () -> c.snap ^= true));
        r.add(onOff("Grade no editor", () -> c.grid, () -> c.grid ^= true));
        r.add(onOff("Negrito em todos", () -> c.style[Config.FPS].bold, () -> {
            boolean b = !c.style[Config.FPS].bold;
            for (Config.Style s : c.style) s.bold = b;
        }));
        r.add(colorRow("Cor de todos os textos", () -> c.style[Config.FPS].color, v -> { for (int h : Config.HUD) c.style[h].color = v; }));
        r.add(colorRow("Cor de todos os fundos", () -> c.style[Config.FPS].bg, v -> { for (int h : Config.HUD) c.style[h].bg = v; }));
        for (int i = 1; i <= 3; i++) {
            int n = i;
            r.add(new Row("Perfil " + n + " (esq: carregar | dir: salvar)", () -> Config.profile(n) == null ? "vazio" : "salvo", d -> {
                if (d < 0) { c.saveProfile(n); return; }
                Config p = Config.profile(n);
                if (p != null) { LostClient.cfg = p; p.save(); }
            }));
        }
        before(r, "Tecla do menu", "Teclas");
        before(r, "Imagem de fundo", "Menu");
        before(r, "Escala geral", "HUD");
        before(r, "Perfil 1", "Perfis");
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
        ctx.drawTextWithShadow(textRenderer, "Configurações do client", gx, y + 10, 0xFFFFFFFF);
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
            waiting = null;
            waitId = null;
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