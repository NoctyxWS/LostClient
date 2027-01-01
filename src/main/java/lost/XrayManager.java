package lost;
import net.minecraft.client.MinecraftClient;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import java.util.concurrent.ConcurrentHashMap;

public class XrayManager {
    private static volatile boolean enabled;
    private static int mode;
    private static final ConcurrentHashMap<BlockState, Boolean> cache = new ConcurrentHashMap<>();

    static void tick(MinecraftClient mc) {
        Config c = LostClient.cfg;
        boolean want = c.on[Config.XRAY];
        if (want != enabled || (want && mode != c.v(Config.XRAY, 0))) {
            enabled = want;
            mode = c.v(Config.XRAY, 0);
            mc.chunkCullingEnabled = !want;
            if (want) cache.clear();
            mc.worldRenderer.reload();
        }
    }

    public static boolean shows(BlockState state) {
        if (!enabled) return true;
        return cache.computeIfAbsent(state, s -> {
            String id = Registries.BLOCK.getId(s.getBlock()).getPath();
            return id.endsWith("_ore") || id.equals("ancient_debris")
                || mode == 1 && (id.contains("chest") || id.contains("shulker_box") || id.equals("spawner") || id.equals("barrel"));
        });
    }

    public static boolean isEnabled() { return enabled; }
}