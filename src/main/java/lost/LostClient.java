package lost;
import java.util.ArrayDeque;
import lost.mixin.OptionAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class LostClient implements ClientModInitializer {
    public static Config cfg;
    public static KeyBinding menuKey, zoomKey, freecamKey, freelookKey, waypointKey, lungeKey, waypointsKey, emoteKey;

    private static KeyBinding bind(String name, int code, KeyBinding.Category cat) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(name, InputUtil.Type.KEYSYM, code, cat));
    }
    public static final ArrayDeque<Long> clicks = new ArrayDeque<>();
    private boolean sprinting, bright;
    private double oldGamma;
    private final boolean[] held = new boolean[Config.NAMES.length];

    @Override
    public void onInitializeClient() {
        cfg = Config.load();
        FastUse.register();
        net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof net.minecraft.client.render.entity.PlayerEntityRenderer<?> player) helper.register(new CosmeticFeature(player));
        });
        KeyBinding.Category cat = KeyBinding.Category.create(Identifier.of("lostclient", "main"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("Menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, cat));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("Zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, cat));
        HudElementRegistry.addLast(Identifier.of("lostclient", "hud"), (ctx, counter) -> Hud.render(ctx, false));
        freecamKey = bind("Freecam", GLFW.GLFW_KEY_G, cat);
        freelookKey = bind("Freelook (segurar)", GLFW.GLFW_KEY_V, cat);
        waypointKey = bind("Criar waypoint", GLFW.GLFW_KEY_B, cat);
        lungeKey = bind("Lunge Swap", GLFW.GLFW_KEY_R, cat);
        waypointsKey = bind("Abrir Waypoints", GLFW.GLFW_KEY_H, cat);
        emoteKey = bind("Roda de Emotes", GLFW.GLFW_KEY_N, cat);
        ClientTickEvents.START_CLIENT_TICK.register(Combat::lunge);
        ClientTickEvents.START_CLIENT_TICK.register(Combat::autoClick);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && entity instanceof LivingEntity target && target.hurtTime == 0) {
                Hud.hits++;
                Hud.lastHit = System.currentTimeMillis();
            }
            return ActionResult.PASS;
        });

        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, vanilla -> (ctx, counter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (!cfg.on[Config.CROSS] || !mc.options.getPerspective().isFirstPerson()) {
                vanilla.render(ctx, counter);
                return;
            }
            int x = ctx.getScaledWindowWidth() / 2, y = ctx.getScaledWindowHeight() / 2;
            int color = Hud.tint(Config.CROSS);
            int shape = cfg.v(Config.CROSS, 1), len = Integer.parseInt(cfg.s(Config.CROSS, 2)), gap = Integer.parseInt(cfg.s(Config.CROSS, 3));
            if (shape != 1) {
                ctx.fill(x - gap - len, y, x - gap, y + 1, color);
                ctx.fill(x + gap + 1, y, x + gap + len + 1, y + 1, color);
                ctx.fill(x, y - gap - len, x + 1, y - gap, color);
                ctx.fill(x, y + gap + 1, x + 1, y + gap + len + 1, color);
            }
            if (shape != 0) ctx.fill(x - 1, y - 1, x + 2, y + 2, color);
        });
    }

    @SuppressWarnings("unchecked")
    private void tick(MinecraftClient mc) {
        while (menuKey.wasPressed()) mc.setScreen(new HubScreen());
        for (int i = 0; i < held.length; i++) {
            boolean down = cfg.hot[i] > 0 && InputUtil.isKeyPressed(mc.getWindow(), cfg.hot[i]);
            if (down && !held[i] && mc.currentScreen == null) {
                cfg.on[i] = !cfg.on[i];
                if (i == Config.SNEAK) mc.options.getSneakToggled().setValue(cfg.on[i]);
                cfg.save();
                if (cfg.notify && mc.player != null) mc.player.sendMessage(net.minecraft.text.Text.literal(Config.NAMES[i] + (cfg.on[i] ? ": ligado" : ": desligado")), true);
            }
            held[i] = down;
        }
        while (waypointsKey.wasPressed()) if (mc.player != null) mc.setScreen(new WaypointScreen());
        while (emoteKey.wasPressed()) if (mc.player != null) mc.setScreen(new EmoteScreen());
        Features.tick(mc);

        boolean want = cfg.on[Config.SPRINT] && !mc.options.getSprintToggled().getValue() && mc.currentScreen == null;
        if (want) mc.options.sprintKey.setPressed(true);
        else if (sprinting && mc.currentScreen == null) mc.options.sprintKey.setPressed(false);
        sprinting = want;

        // Fullbright: grava o gamma direto, sem passar pelo limite de 100%
        OptionAccessor<Double> gamma = (OptionAccessor<Double>) (Object) mc.options.getGamma();
        if (cfg.on[Config.BRIGHT] || cfg.on[Config.XRAY]) {
            if (!bright) oldGamma = Math.min(1.0, mc.options.getGamma().getValue());
            gamma.lost$setValue(cfg.v(Config.BRIGHT, 0) == 0 ? 16.0 : 4.0);
        } else if (bright) gamma.lost$setValue(oldGamma);
        bright = cfg.on[Config.BRIGHT] || cfg.on[Config.XRAY];
        if (cfg.on[Config.SNEAK] && !mc.options.getSneakToggled().getValue()) mc.options.getSneakToggled().setValue(true);
        Hud.update(mc);
    }
}
