package lost;
import java.io.InputStream;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

public class Features {
    public static boolean freecam, freelook;
    public static float yaw, pitch;
    public static double x, y, z, px, py, pz;
    private static Perspective before;
    private static int glint = 0;

    private static boolean latch;
    private static long lastGlintCheck = 0;

    public static boolean xrayShows(net.minecraft.block.BlockState state) {
        return XrayManager.shows(state);
    }

    static void tick(MinecraftClient mc) {
        boolean toggle = false;
        while (LostClient.freecamKey.wasPressed()) toggle = !toggle;
        boolean mark = false;
        while (LostClient.waypointKey.wasPressed()) mark = true;
        if (mc.player == null) { if (freecam || freelook) stop(mc); return; }

        Config c = LostClient.cfg;

        XrayManager.tick(mc);
        FastUse.tick(mc);
        Emotes.tick(mc);
        Combat.autoMine(mc);
        Combat.triggerBot(mc);
        Combat.shield(mc);

        if (freecam && (toggle || !c.on[Config.FREECAM] || mc.player.hurtTime > 0 || !mc.player.isAlive())) stop(mc);
        else if (!freecam && toggle && c.on[Config.FREECAM]) {
            stop(mc);
            start(mc);
            freecam = true;
            x = px = mc.player.getX(); y = py = mc.player.getEyeY(); z = pz = mc.player.getZ();
        }
        while (LostClient.freelookKey.wasPressed()) latch = !latch;
        boolean key = c.v(Config.FREELOOK, 1) == 0 ? LostClient.freelookKey.isPressed() : latch;
        boolean look = c.on[Config.FREELOOK] && key && !freecam && mc.currentScreen == null;
        if (look && !freelook) { start(mc); freelook = true; }
        else if (!look && freelook) stop(mc);

        if (freecam) {
            px = x; py = y; pz = z;
            var o = mc.options;
            int f = (o.forwardKey.isPressed() ? 1 : 0) - (o.backKey.isPressed() ? 1 : 0);
            int s = (o.leftKey.isPressed() ? 1 : 0) - (o.rightKey.isPressed() ? 1 : 0);
            double base = new double[]{0.5, 0.2, 1.1}[c.v(Config.FREECAM, 0) % 3];
            double speed = o.sprintKey.isPressed() ? base * 2 : base, r = Math.toRadians(yaw);
            x += (-Math.sin(r) * f + Math.cos(r) * s) * speed;
            z += (Math.cos(r) * f + Math.sin(r) * s) * speed;
            y += ((o.jumpKey.isPressed() ? 1 : 0) - (o.sneakKey.isPressed() ? 1 : 0)) * speed;
        }

        if (mark && c.on[Config.WAYPOINTS]) Waypoints.add(mc, "Waypoint " + (c.waypoints.size() + 1), 4);
        Waypoints.tick(mc);

        long now = System.currentTimeMillis();
        if (now - lastGlintCheck > 500) {
            lastGlintCheck = now;
            int want = c.on[Config.GLINT] ? c.style[Config.GLINT].color | 0xFF000000 : 0;
            if (want != glint) {
                glint = want;
                tint(mc, "item", want);
                tint(mc, "armor", want);
            }
        }
    }

    private static void start(MinecraftClient mc) {
        yaw = mc.player.getYaw();
        pitch = mc.player.getPitch();
        before = mc.options.getPerspective();
        mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
    }

    private static void stop(MinecraftClient mc) {
        if (freecam || freelook) mc.options.setPerspective(before);
        freecam = freelook = false;
    }

    // repinta a textura do brilho de encantamento; n = 0 volta ao normal
    private static void tint(MinecraftClient mc, String type, int n) {
        Identifier id = Identifier.ofVanilla("textures/misc/enchanted_glint_" + type + ".png");
        try (InputStream in = mc.getResourceManager().getResourceOrThrow(id).getInputStream()) {
            NativeImage img = NativeImage.read(in);
            if (n != 0) {
                int color = n & 0xFFFFFF;
                for (int i = 0; i < img.getWidth(); i++) for (int j = 0; j < img.getHeight(); j++) {
                    int p = img.getColorArgb(i, j);
                    int l = Math.max((p >> 16) & 255, Math.max((p >> 8) & 255, p & 255));
                    int rgb = (((color >> 16 & 255) * l / 255) << 16) | (((color >> 8 & 255) * l / 255) << 8) | ((color & 255) * l / 255);
                    img.setColorArgb(i, j, (p & 0xFF000000) | rgb);
                }
            }
            mc.getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "lost glint", img));
        } catch (Exception e) { System.err.println("LostClient glint: " + e); }
    }
}
