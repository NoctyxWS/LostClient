package lost;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class Waypoints {
    // posição, rotação e FOV do último frame (preenchidos pelos mixins)
    public static Vec3d camPos = Vec3d.ZERO;
    public static final Quaternionf camRot = new Quaternionf();
    public static float fov = 70f;
    private static boolean wasAlive = true;

    static String world(MinecraftClient mc) {
        if (mc.getCurrentServerEntry() != null) return mc.getCurrentServerEntry().address;
        return mc.getServer() != null ? "local:" + mc.getServer().getSaveProperties().getLevelName() : "?";
    }

    private static String dim(MinecraftClient mc) { return mc.world.getRegistryKey().getValue().toString(); }

    // waypoints antigos (sem mundo salvo) continuam aparecendo em qualquer lugar
    static boolean sameWorld(MinecraftClient mc, Config.Waypoint w) { return w.world == null || w.world.equals(world(mc)); }
    static boolean here(MinecraftClient mc, Config.Waypoint w) { return sameWorld(mc, w) && dim(mc).equals(w.dim); }
    static String name(Config.Waypoint w) { return w.name == null || w.name.isBlank() ? "Waypoint" : w.name; }
    static int distance(MinecraftClient mc, Config.Waypoint w) {
        return (int) Math.sqrt(mc.player.squaredDistanceTo(w.x + 0.5, w.y, w.z + 0.5));
    }

    static Config.Waypoint add(MinecraftClient mc, String name, int color) {
        Config.Waypoint w = new Config.Waypoint();
        w.x = mc.player.getBlockX(); w.y = mc.player.getBlockY(); w.z = mc.player.getBlockZ();
        w.dim = dim(mc); w.world = world(mc); w.name = name; w.color = color;
        LostClient.cfg.waypoints.add(w);
        LostClient.cfg.save();
        return w;
    }

    static void tick(MinecraftClient mc) {
        boolean alive = mc.player.isAlive();
        Config c = LostClient.cfg;
        if (wasAlive && !alive && c.on[Config.WAYPOINTS] && c.v(Config.WAYPOINTS, 5) == 0) {
            c.waypoints.removeIf(w -> "Morte".equals(w.name) && sameWorld(mc, w));
            add(mc, "Morte", 2);
        }
        wasAlive = alive;
    }

    // etiqueta na tela, em cima do local do waypoint
    static void renderWorld(DrawContext ctx, MinecraftClient mc) {
        Config c = LostClient.cfg;
        if (!c.on[Config.WAYPOINTS] || c.v(Config.WAYPOINTS, 4) != 0) return;
        int sw = ctx.getScaledWindowWidth(), sh = ctx.getScaledWindowHeight();
        float focal = (float) (sh / 2.0 / Math.tan(Math.toRadians(fov) / 2.0));
        Quaternionf inverse = new Quaternionf(camRot).conjugate();
        for (Config.Waypoint w : c.waypoints) {
            if (w.hidden || !here(mc, w)) continue;
            Vector3f v = new Vector3f((float) (w.x + 0.5 - camPos.x), (float) (w.y + 1.5 - camPos.y), (float) (w.z + 0.5 - camPos.z));
            inverse.transform(v);
            if (v.z > -0.1f) continue; // atrás da câmera
            int x = sw / 2 + (int) (v.x / -v.z * focal), y = sh / 2 - (int) (v.y / -v.z * focal);
            if (x < 0 || x > sw || y < 0 || y > sh) continue;
            String label = name(w) + "  " + distance(mc, w) + "m";
            int half = mc.textRenderer.getWidth(label) / 2, color = Hud.color(w.color);
            ctx.fill(x - half - 3, y - 13, x + half + 3, y - 2, 0x90000000);
            ctx.fill(x - 2, y - 1, x + 2, y + 3, color);
            ctx.drawTextWithShadow(mc.textRenderer, label, x - half, y - 11, color);
        }
    }
}
