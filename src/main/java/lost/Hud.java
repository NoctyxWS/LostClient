package lost;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.ItemStack;

public class Hud {
    private static final int[] COLORS = {0xFFFFFFFF, 0xFFAEAEAE, 0xFFFF5555, 0xFF55FF55, 0xFF55FFFF, 0xFF5577FF, 0xFFFFFF55, 0xFFFF55FF};
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
    public static final int[] W = new int[Config.NAMES.length], H = new int[Config.NAMES.length];
    // textos calculados 20x por segundo, não a cada frame
    private static String fps = "", dir = "", ping = "", day = "", combo = "", cps = "";
    private static String[] coords = {""};
    private static final List<String> potions = new ArrayList<>();
    private static boolean lowDurability;
    private static int latency;
    static int hits;
    private static int lastHits;
    static long lastHit;
    public static final java.util.ArrayDeque<Long> right = new java.util.ArrayDeque<>();
    private static boolean useWas;
    private static int cur;

    // 8 = arco-íris
    public static int color(int i) {
        if (i < COLORS.length) return COLORS[i];
        float h = (System.currentTimeMillis() % 3000) / 3000f;
        return 0xFF000000 | java.awt.Color.HSBtoRGB(h, 0.7f, 1f);
    }

    // cor escolhida no seletor (modo 2 = arco-íris)
    public static int tint(int id) {
        Config.Style s = LostClient.cfg.style[id];
        return s.mode == 2 ? color(8) : s.color;
    }

    private static void box(DrawContext ctx, int x, int y, int x2, int y2, int col, boolean round) {
        int r = round ? 1 : 0;
        ctx.fill(x + r, y, x2 - r, y2, col);
        if (round) {
            ctx.fill(x, y + 1, x + 1, y2 - 1, col);
            ctx.fill(x2 - 1, y + 1, x2, y2 - 1, col);
        }
    }

    private static void frame(DrawContext ctx, int id) {
        Config.Style s = LostClient.cfg.style[id];
        if (id == Config.KEYS || W[id] == 0) return;
        int p = s.pad, x1 = -p - (s.bar ? 3 : 0), y1 = -p;
        // o cartão cresce e encolhe suavemente quando o texto muda
        int x2 = Math.round(Ui.anim(200 + id, W[id], 14f)) + p, y2 = Math.round(Ui.anim(250 + id, H[id], 14f)) + p - 1;
        if (s.showBg) {
            if (s.depth) { // sombra suave em volta do cartão
                box(ctx, x1 + 1, y1 + 2, x2 + 1, y2 + 2, 0x30000000, s.rounded);
                box(ctx, x1 + 2, y1 + 3, x2 + 2, y2 + 3, 0x18000000, s.rounded);
            }
            box(ctx, x1, y1, x2, y2, s.bg, s.rounded);
            if (s.depth) ctx.fill(x1 + 1, y1, x2 - 1, y1 + 1, 0x28FFFFFF); // brilho no topo
        }
        if (s.bar) ctx.fill(x1, y1 + 1, x1 + 2, y2 - 1, s.mode == 2 ? color(8) : s.accent);
        if (s.showBorder) {
            ctx.fill(x1, y1 - 1, x2, y1, s.border);
            ctx.fill(x1, y2, x2, y2 + 1, s.border);
            ctx.fill(x1 - 1, y1, x1, y2, s.border);
            ctx.fill(x2, y1, x2 + 1, y2, s.border);
        }
    }

    private static boolean hasIcon(int id) {
        return id == Config.FPS || id == Config.COORDS || id == Config.CPS || id == Config.DIR || id == Config.PING
            || id == Config.DAY || id == Config.COMBO || id == Config.DAMAGE || id == Config.WAYPOINTS || id == Config.POTIONS;
    }

    private static net.minecraft.text.Text styled(String s) {
        var t = net.minecraft.text.Text.literal(s);
        return LostClient.cfg.style[cur].bold ? t.formatted(net.minecraft.util.Formatting.BOLD) : t;
    }

    private static int width(MinecraftClient mc, String s) { return mc.textRenderer.getWidth(styled(s)); }

    static void update(MinecraftClient mc) {
        if (mc.player == null) return;
        Config c = LostClient.cfg;
        long now = System.currentTimeMillis();
        while (!LostClient.clicks.isEmpty() && now - LostClient.clicks.peekFirst() > 1000) LostClient.clicks.pollFirst();
        boolean use = mc.options.useKey.isPressed() && mc.currentScreen == null;
        if (use && !useWas) right.add(now);
        useWas = use;
        while (!right.isEmpty() && now - right.peekFirst() > 1000) right.pollFirst();
        int f = mc.getCurrentFps();
        fps = switch (c.v(Config.FPS, 3) % 3) { case 1 -> f + " FPS"; case 2 -> "" + f; default -> "FPS: " + f; };
        int yaw = Math.floorMod(Math.round(mc.player.getYaw() / 45f), 8);
        String[] full = {"Sul", "Sudoeste", "Oeste", "Noroeste", "Norte", "Nordeste", "Leste", "Sudeste"};
        String[] small = {"S", "SO", "O", "NO", "N", "NE", "L", "SE"};
        dir = c.v(Config.DIR, 3) == 0 ? "Direção: " + full[yaw] : small[yaw];
        int x = mc.player.getBlockX(), y = mc.player.getBlockY(), z = mc.player.getBlockZ();
        String face = c.v(Config.COORDS, 4) == 0 ? "  [" + small[yaw] + "]" : "";
        coords = c.v(Config.COORDS, 3) == 0 ? new String[]{"XYZ: " + x + " " + y + " " + z + face}
            : new String[]{"X: " + x + face, "Y: " + y, "Z: " + z};
        cps = "CPS: " + LostClient.clicks.size() + (c.v(Config.CPS, 3) == 1 ? " | " + right.size() : "");
        var net = mc.getNetworkHandler();
        var entry = net == null ? null : net.getPlayerListEntry(mc.player.getUuid());
        latency = entry == null ? 0 : entry.getLatency();
        ping = "Ping: " + latency + " ms";
        day = "Dia: " + mc.world.getTime() / 24000;
        if (now - lastHit > new int[]{3000, 5000, 10000}[c.v(Config.COMBO, 3) % 3] || mc.player.hurtTime > 0) hits = 0;
        combo = "Combo: " + hits;
        int limit = (c.v(Config.DURA, 0) % 3 + 1) * 10;
        lowDurability = false;
        for (EquipmentSlot slot : ARMOR) {
            ItemStack s = mc.player.getEquippedStack(slot);
            if (s.isDamageable() && (s.getMaxDamage() - s.getDamage()) * 100 < s.getMaxDamage() * limit) lowDurability = true;
        }
        potions.clear();
        for (StatusEffectInstance e : mc.player.getStatusEffects()) {
            int s = e.getDuration() / 20;
            String time = c.v(Config.POTIONS, 3) == 1 ? "" : "  " + (e.isInfinite() ? "∞" : s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60);
            potions.add(e.getEffectType().value().getName().getString() + " " + (e.getAmplifier() + 1) + time);
        }
    }

    static void render(DrawContext ctx, boolean editing) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        // só o F1 esconde; no editor o próprio menu desenha o HUD
        if (!editing && mc.currentScreen instanceof HudEditorScreen) return;
        Config c = LostClient.cfg;
        if (!editing) {
            Waypoints.renderWorld(ctx, mc);
        }
        for (int n = 0; n < Config.HUD_COUNT; n++) {
            int id = Config.HUD[n];
            if (id == Config.SAT) continue;
            if (!c.on[id]) { Ui.set(100 + id, 0f); continue; }
            var m = ctx.getMatrices();
            m.pushMatrix();
            m.translate(c.pos[n][0], c.pos[n][1]);
            m.scale(c.scale[n] * Config.SCALES[c.hudScale], c.scale[n] * Config.SCALES[c.hudScale]);
            if (!editing) { // entra deslizando quando é ligado
                float in = Ui.anim(100 + id, 1f, 9f);
                m.translate((1f - in) * -24f, 0f);
                if (id == Config.COMBO) { // o combo "pula" a cada golpe
                    if (hits > lastHits) Ui.set(400, 1f);
                    lastHits = hits;
                    float pop = 1f + 0.3f * Ui.anim(400, 0f, 8f);
                    m.scale(pop, pop);
                }
            }
            frame(ctx, id); // usa o tamanho medido no frame anterior
            cur = id;
            int off = c.style[id].icon && hasIcon(id) ? 13 : 0;
            if (off > 0 && W[id] > 0) {
                m.pushMatrix();
                m.scale(0.625f, 0.625f);
                ctx.drawItem(MenuConstants.ICONS[id].getDefaultStack(), 0, -2);
                m.popMatrix();
            }
            m.translate(off, 0);
            W[id] = 0;
            H[id] = 0;
            element(ctx, mc, id, editing);
            if (W[id] > 0) W[id] += off;
            m.popMatrix();
        }
        if (editing) return;
        if (c.on[Config.SAT]) saturation(ctx, mc);
        if (c.on[Config.DURA] && lowDurability) {
            String w = "DURABILIDADE BAIXA!";
            ctx.drawTextWithShadow(mc.textRenderer, w, (ctx.getScaledWindowWidth() - mc.textRenderer.getWidth(w)) / 2,
                ctx.getScaledWindowHeight() / 2 + 20, 0xFFFF5555);
        }
    }

    private static void element(DrawContext ctx, MinecraftClient mc, int id, boolean editing) {
        Config c = LostClient.cfg;
        switch (id) {
            case Config.FPS -> text(ctx, mc, fps, 0, 0);
            case Config.COORDS -> { for (int i = 0; i < coords.length; i++) text(ctx, mc, coords[i], 0, i * 11); }
            case Config.CPS -> text(ctx, mc, cps, 0, 0);
            case Config.DIR -> text(ctx, mc, dir, 0, 0);
            case Config.PING -> {
                int col = c.v(id, 3) == 0 ? tint(id) : latency < 80 ? 0xFF55FF55 : latency < 160 ? 0xFFFFFF55 : 0xFFFF5555;
                text(ctx, mc, ping, 0, 0, col);
            }
            case Config.DAY -> text(ctx, mc, day, 0, 0);
            case Config.COMBO -> text(ctx, mc, combo, 0, 0);
            case Config.DAMAGE -> {
                if (mc.targetedEntity instanceof LivingEntity t) {
                    String hp = "❤ " + (int) Math.ceil(t.getHealth()) + "/" + (int) t.getMaxHealth();
                    text(ctx, mc, c.v(id, 3) == 0 ? t.getName().getString() + "  " + hp : hp, 0, 0);
                } else if (editing) text(ctx, mc, "Vida do alvo", 0, 0);
            }
            case Config.WAYPOINTS -> {
                if (editing) { text(ctx, mc, "Waypoints", 0, 0); return; }
                int y = 0, max = Integer.parseInt(c.s(id, 3));
                for (Config.Waypoint w : c.waypoints) {
                    if (w.hidden || !Waypoints.here(mc, w) || y >= max * 11) continue;
                    text(ctx, mc, Waypoints.name(w) + "  " + Waypoints.distance(mc, w) + "m", 0, y, color(w.color));
                    y += 11;
                }
            }
            case Config.ARMOR -> {
                int y = 0, mode = c.v(id, 3);
                for (EquipmentSlot slot : ARMOR) {
                    if (slot == EquipmentSlot.MAINHAND && c.v(id, 4) == 0) continue;
                    ItemStack s = mc.player.getEquippedStack(slot);
                    if (!s.isEmpty()) {
                        ctx.drawItem(s, 0, y);
                        if (s.isDamageable() && mode != 2) {
                            int left = s.getMaxDamage() - s.getDamage();
                            int pct = left * 100 / s.getMaxDamage();
                            text(ctx, mc, mode == 0 ? "" + left : pct + "%", 20, y + 4, pct > 50 ? 0xFF55FF55 : pct > 20 ? 0xFFFFFF55 : 0xFFFF5555);
                            ctx.fill(1, y + 16, 15, y + 17, 0xFF000000);
                            ctx.fill(1, y + 16, 1 + Math.max(1, pct * 14 / 100), y + 17, pct > 50 ? 0xFF55FF55 : pct > 20 ? 0xFFFFFF55 : 0xFFFF5555);
                        }
                        y += 18;
                    } else if (editing) y += 18;
                }
                W[id] = Math.max(W[id], 46);
                H[id] = Math.max(y, 18);
            }
            case Config.POTIONS -> {
                if (editing && potions.isEmpty()) text(ctx, mc, "Poções", 0, 0);
                for (int i = 0; i < potions.size(); i++) text(ctx, mc, potions.get(i), 0, i * 11);
            }
            case Config.KEYS -> {
                GameOptions o = mc.options;
                key(ctx, mc, o.forwardKey, "W", 19, 0, 18);
                key(ctx, mc, o.leftKey, "A", 0, 19, 18);
                key(ctx, mc, o.backKey, "S", 19, 19, 18);
                key(ctx, mc, o.rightKey, "D", 38, 19, 18);
                int y = 38;
                if (c.v(id, 3) == 0) {
                    key(ctx, mc, o.attackKey, "LMB", 0, y, 27);
                    key(ctx, mc, o.useKey, "RMB", 29, y, 27);
                    y += 19;
                }
                if (c.v(id, 4) == 0) key(ctx, mc, o.jumpKey, "───", 0, y, 56);
            }
        }
    }

    // contorno sobre a barra de comida: cada coxa = 2 de saturação
    private static void saturation(DrawContext ctx, MinecraftClient mc) {
        if (!mc.interactionManager.hasStatusBars() || mc.player.getVehicle() instanceof LivingEntity) return;
        float s = mc.player.getHungerManager().getSaturationLevel();
        int col = tint(Config.SAT);
        int r0 = ctx.getScaledWindowWidth() / 2 + 91, y = ctx.getScaledWindowHeight() - 39;
        for (int i = 0; i < 10 && s > i * 2; i++) {
            int w = s - i * 2 >= 1.5f ? 9 : 5, r = r0 - i * 8;
            ctx.fill(r - w, y - 1, r, y, col);
            ctx.fill(r - w, y + 9, r, y + 10, col);
            ctx.fill(r - 1, y, r, y + 9, col);
        }
        if (LostClient.cfg.v(Config.SAT, 1) == 1) ctx.drawTextWithShadow(mc.textRenderer, "" + (int) s, r0 + 4, y, col);
    }

    private static void key(DrawContext ctx, MinecraftClient mc, KeyBinding k, String label, int x, int y, int w) {
        Config.Style s = LostClient.cfg.style[Config.KEYS];
        boolean down = k.isPressed();
        float press = Ui.anim(300 + x * 100 + y, down ? 1f : 0f, 20f);
        int sink = Math.round(press * 1.4f);
        if (press > 0.01f || s.showBg) box(ctx, x + sink, y + sink, x + w - sink, y + 18 - sink,
            Ui.mix(s.showBg ? s.bg : 0, tint(Config.KEYS), press), s.rounded);
        if (s.showBorder) ctx.fill(x, y + 17, x + w, y + 18, s.border);
        if (down) ctx.fill(x + 1, y + 16, x + w - 1, y + 17, s.accent);
        ctx.drawText(mc.textRenderer, styled(label), x + (w - width(mc, label)) / 2, y + 5,
            down ? 0xFF000000 : tint(Config.KEYS), !down && s.shadow);
        W[cur] = Math.max(W[cur], x + w);
        H[cur] = Math.max(H[cur], y + 18);
    }

    private static int mix(int a, int b, float t) {
        int out = 0;
        for (int i = 0; i < 32; i += 8) out |= (int) ((a >>> i & 255) + ((b >>> i & 255) - (a >>> i & 255)) * t) << i;
        return out;
    }

    private static void text(DrawContext ctx, MinecraftClient mc, String s, int x, int y) {
        Config.Style st = LostClient.cfg.style[cur];
        int colon = s.indexOf(": ");
        if (st.mode != 1) {
            if (st.label && st.mode == 0 && colon > 0) { // rótulo e valor em cores diferentes
                String name = s.substring(0, colon + 2);
                text(ctx, mc, name, x, y, st.labelColor);
                text(ctx, mc, s.substring(colon + 2), x + width(mc, name), y, st.color);
            } else text(ctx, mc, s, x, y, tint(cur));
            return;
        }
        // degradê: uma cor por letra
        int w = width(mc, s), px = x;
        for (int i = 0; i < s.length(); i++) {
            String ch = s.substring(i, i + 1);
            ctx.drawText(mc.textRenderer, styled(ch), px, y, mix(st.color, st.color2, w == 0 ? 0 : (px - x) / (float) w), st.shadow);
            px += width(mc, ch);
        }
        W[cur] = Math.max(W[cur], x + w);
        H[cur] = Math.max(H[cur], y + 9);
    }

    private static void text(DrawContext ctx, MinecraftClient mc, String s, int x, int y, int col) {
        ctx.drawText(mc.textRenderer, styled(s), x, y, col, LostClient.cfg.style[cur].shadow);
        W[cur] = Math.max(W[cur], x + width(mc, s));
        H[cur] = Math.max(H[cur], y + 9);
    }
}
