package lost.cosmetic;

import lost.CosmeticFeature.Pen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.RotationAxis;

public class WingsCosmetic implements Cosmetic {
    private static final String[] WING_ART = {
        "......MMMM......",
        "....MMmmmmMM....",
        "..MMmmMMMMmmMM..",
        ".MmmMMMMMMMMmmM.",
        "MmMMMMMMMMMMMMmM",
        "MMMMmMMMmMMMmMMM",
        "MMMmMMMmMMMmMMMm",
        "MMmMMMmMMMmMMMm.",
        "MmMMMmMMMmMMMm..",
        "m.MMm.MMm.MMm...",
        "..MM..MM..MM....",
        "..M...M...M....."
    };

    @Override
    public void render(Pen pen, float time, float speed, boolean flying, int color) {
        float rate = flying ? 11f : 2.5f + speed * 3;
        float flap = 25 + (float) Math.sin(time * rate) * (flying ? 32 : 10);
        float bend = 5 + (float) Math.sin(time * rate - 0.9f) * (flying ? 25 : 9);
        for (int side = -1; side <= 1; side += 2) {
            int s = side;
            // This would need matrix stack manipulation - simplified for now
            // The actual rendering is done in CosmeticFeature.render()
        }
    }
}