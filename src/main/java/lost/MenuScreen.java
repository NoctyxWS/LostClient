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

public class MenuScreen extends Screen {
    private static final String[] SIDE = {"Todos", "HUD", "Visual", "Jogo", "Waypoints", "Editar HUD", "Configurações"};
    private static final int[] ACCENTS = {0xFFAEAEAE, 0xFFFFFFFF, 0xFF55FFFF, 0xFFFF5555, 0xFF55FF55};
    static final Item[] ICONS = {Items.CLOCK, Items.FILLED_MAP, Items.DIAMOND_CHESTPLATE, Items.POTION, Items.STONE_BUTTON, Items.OAK_BUTTON,
        Items.FEATHER, Items.TORCH, Items.FLINT_AND_STEEL, Items.DAYLIGHT_DETECTOR, Items.LEATHER_BOOTS, Items.SPYGLASS,
        Items.COMPASS, Items.REPEATER, Items.SUNFLOWER, Items.COOKED_BEEF, Items.IRON_SWORD, Items.ARROW, Items.SHIELD, Items.CHAINMAIL_BOOTS, Items.ANVIL,
        Items.ENDER_EYE, Items.PLAYER_HEAD, Items.LODESTONE, Items.SHULKER_BOX, Items.GLASS, Items.REDSTONE, Items.FIREWORK_STAR, Items.STICK, Items.ENCHANTED_BOOK, Items.DIAMOND_ORE, Items.DIAMOND_PICKAXE, Items.BOW, Items.DIAMOND_AXE, Items.IRON_SPEAR, Items.EXPERIENCE_BOTTLE, Items.LEVER};
    private static final int[] CAT = {1,1,1,1,1,1, 2,2,2,2,3,2, 1,1,1,1,1,2,2,3,1, 3,3,3,3,2,1,2,2,2, 3,3,3,3,3, 3,3};
    private static final int CW = 84, CH = 62;
    private static final net.minecraft.util.Identifier BACKGROUND = net.minecraft.util.Identifier.of("lostclient", "background.png");
    private static final net.minecraft.util.Identifier BANNER = net.minecraft.util.Identifier.of("lostclient", "banner.png");
    private static final String[] DESC = {"Mostra os quadros por segundo", "Sua posição no mundo", "Armadura e durabilidade", "Efeitos e tempo restante",
        "Cliques por segundo", "Teclas e mouse na tela", "Tira o balanço ao levar dano", "Brilho máximo", "Fogo mais baixo na tela", "Muda a hora (só para você)",
        "Corre sem segurar a tecla", "Aproxima a visão", "Para onde você está olhando", "Latência com o servidor", "Dias do mundo", "Saturação sobre a comida",
        "Conta golpes seguidos", "Mira personalizada", "Escudo mais baixo", "Agachar alternado", "Avisa quando um item vai quebrar", "Câmera livre",
        "Olhar em volta sem virar", "Marcadores de lugares", "Vê dentro de shulkers", "Cor do contorno do bloco", "Vida de quem você mira",
        "Menos partículas, mais FPS", "Itens menores na mão", "Cor do encantamento", "Vê minérios através da pedra (dá ban em muitos servidores)",
        "Quebra o bloco da mira sozinho (dá ban em muitos servidores)",
        "Ataca o que está na mira", "Troca para o machado contra escudo",
        "Golpe com a spear de Lunge e volta",
        "XP rápido e Trade All nos villagers",
        "Clica sozinho enquanto você segura o botão esquerdo"};

    private record Row(String label, Supplier<String> value, IntConsumer click, java.util.function.IntSupplier swatch) {
        Row(String label, Supplier<String> value, IntConsumer click) { this(label, value, click, null); }
    }
    private long opened = System.currentTimeMillis();

    private Row colorRow(String label, java.util.function.IntSupplier get, IntConsumer set) {
        return new Row(label, () -> String.format("#%06X", get.getAsInt() & 0xFFFFFF),
            d -> client.setScreen(new ColorScreen(this, get.getAsInt(), set)), get);
    }

    private static Row onOff(String label, java.util.function.BooleanSupplier get, Runnable flip) {
        return new Row(label, () -> get.getAsBoolean() ? "Sim" : "Não", d -> flip.run());
    }

    private static boolean hudModule(int id) {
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
            int next = Math.floorMod((!s.showBg ? 1 : s.bar ? 0 : 2) + d, 3); // 0 moderno, 1 minimalista, 2 clássico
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

    private int cat = 0, scroll, module = -1, drag = -1, dx, dy;
    private boolean config, editor;
    private Object waitId;
    private IntConsumer waiting;

    // cada abertura cria uma tela nova, então sempre volta para os módulos
    MenuScreen() { super(Text.literal("LostClient")); }

    private net.minecraft.client.gui.widget.TextFieldWidget search;
    private int selected = -1;

    @Override
    protected void init() {
        search = new net.minecraft.client.gui.widget.TextFieldWidget(textRenderer, px() + pw() - 128, py() + 6, 118, 14, Text.literal("Pesquisar"));
        search.setPlaceholder(Text.literal("Pesquisar..."));
        search.setChangedListener(t -> scroll = 0);
        addDrawableChild(search);
    }

    boolean editing() { return editor; }

    private int pw() { return Math.min(470, width - 16); }
    private int ph() { return Math.min(280, height - 16); }
    private int px() { return (width - pw()) / 2; }
    private int py() { return (height - ph()) / 2; }
    private int cols() { return Math.max(1, (pw() - 112) / (CW + 4)); }
    private int accent() { return ACCENTS[LostClient.cfg.accent % ACCENTS.length]; }

    private List<Integer> mods() {
        List<Integer> l = new ArrayList<>();
        for (int i = 0; i < Config.NAMES.length; i++) {
            String q = search.getText().toLowerCase();
            if (q.isEmpty() ? cat == 0 || CAT[i] == cat : Config.NAMES[i].toLowerCase().contains(q)) l.add(i);
        }
        return l;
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

    private static Row header(String title) { return new Row(title, null, null); }

    private static void before(List<Row> r, String label, String title) {
        for (int i = 0; i < r.size(); i++)
            if (r.get(i).label().startsWith(label)) { r.add(i, header(title)); return; }
    }

    private List<Row> rows() {
        Config c = LostClient.cfg;
        List<Row> r = new ArrayList<>();
        if (config) {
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
        int id = module;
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
        if (r.size() == start) r.remove(start - 1); // módulo sem opções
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
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) { }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        search.visible = !editor && !config && module < 0;
        if (editor) { renderEditor(ctx, mx, my); return; }
        Config c = LostClient.cfg;
        float anim = !c.animation ? 1f : Math.min(1f, (System.currentTimeMillis() - opened) / 140f);
        int slide = (int) ((1 - anim) * (1 - anim) * 14);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(0, slide);
        int x = px(), y = py(), alpha = new int[]{0x90, 0x60, 0xC8}[c.opacity % 3] << 24;
        Ui.round(ctx, x, y, pw(), ph(), alpha);
        ctx.fill(x + 8, y + ph() - 2, x + pw() - 8, y + ph() - 1, accent() & 0x80FFFFFF);
        ctx.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, BANNER, x + 6, y + 4, 0f, 0f, 88, 50, 352, 198, 352, 198);
        int selected = config ? 6 : cat;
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
        String title = config ? "Configurações do client" : module >= 0 ? "< " + Config.NAMES[module] : "Módulos";
        ctx.drawTextWithShadow(textRenderer, title, gx, y + 10, 0xFFFFFFFF);
        if (!config && module < 0 && c.bgImage % 4 != 3) {
            int gw = x + pw() - 4 - gx, gh = y + ph() - 6 - top;
            int rw = Math.min(836, 470 * gw / gh), rh = Math.min(470, 836 * gh / gw);
            int tint = new int[]{0x38, 0x60, 0x99}[c.bgImage % 3] << 24 | 0xFFFFFF;
            ctx.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, BACKGROUND, gx, top,
                (836 - rw) / 2f, (470 - rh) / 2f, gw, gh, rw, rh, 836, 470, tint);
        }
        int target = scroll;
        scroll = Math.round(Ui.anim(701, target, 18f));
        ctx.enableScissor(gx, top, x + pw() - 4, y + ph() - 6);
        if (config || module >= 0) {
            List<Row> r = rows();
            for (int i = 0; i < r.size(); i++) {
                int ry = top + i * 22 - scroll, w = pw() - 116;
                if (r.get(i).value() == null) { // título de seção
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
        } else {
            List<Integer> l = mods();
            for (int n = 0; n < l.size(); n++) {
                int id = l.get(n), cx = gx + (n % cols()) * (CW + 4), cy = top + (n / cols()) * (CH + 4) - scroll;
                boolean on = c.on[id], hover = in(mx, my, cx, cy, CW, CH);
                float h = Ui.anim(500 + id, hover ? 1f : 0f, 14f), k = Ui.anim(600 + id, on ? 1f : 0f, 14f);
                float enter = !c.animation ? 1f : Math.max(0f, Math.min(1f, (System.currentTimeMillis() - opened - n * 16) / 180f));
                cy += Math.round((1 - enter) * (1 - enter) * 18 - h * 2); // entrada em cascata e elevação
                if (h > 0.01f) Ui.round(ctx, cx + 1, cy + 3, CW, CH, (int) (h * 0x50) << 24);
                Ui.round(ctx, cx, cy, CW, CH, Ui.mix(Ui.mix(0x703F3F3F, 0x90505050, k), 0xB0696969, h));
                int line = Math.round((CW - 8) * k / 2);
                ctx.fill(cx + CW / 2 - line, cy, cx + CW / 2 + line, cy + 1, accent());
                ctx.drawItem(ICONS[id].getDefaultStack(), cx + CW / 2 - 8, cy + 9);
                ctx.drawTextWithShadow(textRenderer, "⚙", cx + CW - 11, cy + 4, hover ? accent() : 0xFF8C8C8C);
                String name = textRenderer.trimToWidth(Config.NAMES[id], CW - 6);
                ctx.drawTextWithShadow(textRenderer, name, cx + (CW - textRenderer.getWidth(name)) / 2, cy + 30, Ui.mix(0xFF8C8C8C, 0xFFFFFFFF, k));
                // chave liga/desliga animada
                int sx = cx + CW / 2 - 14, sy = cy + CH - 16;
                Ui.round(ctx, sx, sy, 28, 11, Ui.mix(0xC0000000, accent(), k));
                Ui.round(ctx, sx + 1 + Math.round(17 * k), sy + 1, 9, 9, Ui.mix(0xFF8C8C8C, 0xFF101010, k));
            }
        }
        ctx.disableScissor();
        scroll = target;
        super.render(ctx, mx, my, delta);
        if (c.tips && !config && module < 0 && my >= top && my < y + ph() - 6) {
            List<Integer> shown = mods();
            for (int n = 0; n < shown.size(); n++) {
                if (in(mx, my, gx + (n % cols()) * (CW + 4), top + (n / cols()) * (CH + 4) - scroll, CW, CH))
                    ctx.drawTooltip(textRenderer, Text.literal(DESC[shown.get(n)]), mx, my);
            }
        }
        ctx.getMatrices().popMatrix();
    }

    private int sideY(int i) { return i < 4 ? py() + 56 + i * 20 : py() + ph() - 66 + (i - 4) * 20; }

    private void renderEditor(DrawContext ctx, int mx, int my) {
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

    private int sw(int n) { return (int) (Math.max(Hud.W[Config.HUD[n]], 20) * LostClient.cfg.scale[n] * Config.SCALES[LostClient.cfg.hudScale]); }
    private int sh(int n) { return (int) (Math.max(Hud.H[Config.HUD[n]], 9) * LostClient.cfg.scale[n] * Config.SCALES[LostClient.cfg.hudScale]); }

    private int hovered(double mx, double my) {
        Config c = LostClient.cfg;
        for (int n = Config.HUD_COUNT - 1; n >= 0; n--) {
            int id = Config.HUD[n];
            if (id != Config.SAT && c.on[id] && in(mx, my, c.pos[n][0] - 4, c.pos[n][1] - 4, sw(n) + 8, sh(n) + 8)) return n;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        Config c = LostClient.cfg;
        double mx = click.x(), my = click.y();
        int b = click.button();
        if (editor) {
            if (in(mx, my, width / 2 - 154, height - 54, 100, 20)) { editor = false; return true; }
            if (in(mx, my, width / 2 + 54, height - 54, 100, 20)) { c.pos = Config.defaults(); c.scale = Config.ones(); return true; }
            int n = hovered(mx, my);
            if (n >= 0 && b == 1) { editor = false; config = false; module = Config.HUD[n]; scroll = 0; }
            else if (n >= 0) { drag = n; selected = n; dx = (int) mx - c.pos[n][0]; dy = (int) my - c.pos[n][1]; }
            return true;
        }
        if (search.visible && super.mouseClicked(click, doubled)) return true;
        int x = px();
        for (int i = 0; i < SIDE.length; i++) {
            if (!in(mx, my, x + 6, sideY(i), 88, 18)) continue;
            waiting = null;
            waitId = null;
            if (i == 4) client.setScreen(new WaypointScreen());
            else if (i == 5) editor = true;
            else { config = i == 6; if (i < 4) cat = i; module = -1; scroll = 0; opened = System.currentTimeMillis(); Ui.set(701, 0); }
            return true;
        }
        int gx = x + 108, top = py() + 26;
        if (module >= 0 && !config && in(mx, my, gx, py() + 6, 150, 16)) { module = -1; scroll = 0; return true; }
        if (my < top || my > py() + ph() - 6) return false;
        if (config || module >= 0) {
            List<Row> r = rows();
            for (int i = 0; i < r.size(); i++) {
                if (in(mx, my, gx, top + i * 22 - scroll, pw() - 116, 20)) { if (r.get(i).click() != null) r.get(i).click().accept(b == 1 ? -1 : 1); return true; }
            }
            return false;
        }
        List<Integer> l = mods();
        for (int n = 0; n < l.size(); n++) {
            int cx = gx + (n % cols()) * (CW + 4), cy = top + (n / cols()) * (CH + 4) - scroll;
            if (!in(mx, my, cx, cy, CW, CH)) continue;
            if (b == 1 || in(mx, my, cx + CW - 18, cy, 18, 16)) { module = l.get(n); scroll = 0; }
            else toggle(l.get(n));
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (drag < 0) return false;
        int w = sw(drag), h = sh(drag);
        int x = Math.max(0, Math.min(width - w, (int) click.x() - dx));
        int y = Math.max(0, Math.min(height - h, (int) click.y() - dy));
        if (LostClient.cfg.snap) { // ímã no centro e nas bordas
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
        if (editor) {
            int n = hovered(mx, my);
            if (n >= 0) LostClient.cfg.scale[n] = Math.max(0.5f, Math.min(2.5f, LostClient.cfg.scale[n] + (vertical > 0 ? 0.1f : -0.1f)));
            return true;
        }
        int total = config || module >= 0 ? rows().size() * 22 : (mods().size() + cols() - 1) / cols() * (CH + 4);
        scroll = Math.max(0, Math.min(Math.max(0, total - (ph() - 32)), scroll - (int) (vertical * 22)));
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (waiting != null) {
            if (input.key() != 256) waiting.accept(input.key());
            else if (module >= 0) LostClient.cfg.hot[module] = 0;
            waiting = null;
            waitId = null;
            return true;
        }
        if (editor && selected >= 0 && input.key() >= 262 && input.key() <= 265) { // setas: direita, esquerda, baixo, cima
            int[] p = LostClient.cfg.pos[selected];
            if (input.key() == 262) p[0]++;
            else if (input.key() == 263) p[0]--;
            else if (input.key() == 264) p[1]++;
            else p[1]--;
            return true;
        }
        if (editor && selected >= 0 && input.key() == 261) { // Delete desativa o item
            LostClient.cfg.on[Config.HUD[selected]] = false;
            selected = -1;
            return true;
        }
        if (editor && selected >= 0 && input.key() == 82) { // R volta o tamanho
            LostClient.cfg.scale[selected] = 1f;
            return true;
        }
        if (input.key() == 256 && (editor || module >= 0)) {
            if (editor) editor = false; else module = -1;
            scroll = 0;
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
