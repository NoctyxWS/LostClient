package lost;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.gui.DrawContext;

// animações suaves (independentes do FPS) e formas arredondadas
public class Ui {
    private static final Map<Integer, float[]> VALUES = new HashMap<>();
    private static final Map<Integer, Long> TIMES = new HashMap<>();

    // aproxima o valor guardado do alvo; quanto maior a velocidade, mais rápido
    public static float anim(int key, float target, float speed) {
        if (!LostClient.cfg.animation) return target;
        long now = System.nanoTime();
        float[] v = VALUES.computeIfAbsent(key, k -> new float[]{target});
        float dt = Math.min(0.1f, (now - TIMES.getOrDefault(key, now)) / 1e9f);
        TIMES.put(key, now);
        v[0] += (target - v[0]) * (1f - (float) Math.exp(-speed * dt));
        if (Math.abs(target - v[0]) < 0.001f) v[0] = target;
        return v[0];
    }

    public static void set(int key, float value) {
        VALUES.computeIfAbsent(key, k -> new float[1])[0] = value;
        TIMES.put(key, System.nanoTime());
    }

    public static int mix(int a, int b, float t) {
        int out = 0;
        for (int i = 0; i < 32; i += 8) out |= (int) ((a >>> i & 255) + ((b >>> i & 255) - (a >>> i & 255)) * t) << i;
        return out;
    }

    // retângulo com cantos arredondados (raio 3)
    public static void round(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 3, y, x + w - 3, y + 1, color);
        ctx.fill(x + 1, y + 1, x + w - 1, y + 3, color);
        ctx.fill(x, y + 3, x + w, y + h - 3, color);
        ctx.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, color);
        ctx.fill(x + 3, y + h - 1, x + w - 3, y + h, color);
    }
}
