package lost.cosmetic;

import lost.CosmeticFeature.Pen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.RotationAxis;

public interface Cosmetic {
    void render(Pen pen, float time, float speed, boolean flying, int color);
}