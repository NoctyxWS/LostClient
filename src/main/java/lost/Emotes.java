package lost;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.render.entity.model.PlayerEntityModel;

// emotes: mexem os braços, pernas e cabeça do seu próprio boneco
public class Emotes {
    public static final int WAVE = 0, SIT = 1, JAMAL = 2, FLAG = 3, TAKE_L = 4;
    public static int current = -1;
    private static long start;
    private static Perspective before;

    static void play(MinecraftClient mc, int emote) {
        if (current < 0) before = mc.options.getPerspective();
        current = emote;
        start = System.currentTimeMillis();
        mc.options.setPerspective(Perspective.THIRD_PERSON_FRONT);
    }

    static void tick(MinecraftClient mc) {
        if (current < 0) return;
        if (mc.player == null) { current = -1; return; }
        var o = mc.options;
        boolean moved = o.forwardKey.isPressed() || o.backKey.isPressed() || o.leftKey.isPressed() || o.rightKey.isPressed()
                || o.jumpKey.isPressed() || o.sneakKey.isPressed() || o.attackKey.isPressed() || o.useKey.isPressed();
        if (moved && System.currentTimeMillis() - start > 300 || mc.player.hurtTime > 0) {
            current = -1;
            o.setPerspective(before);
        }
    }

    private static void set(ModelPart p, float pitch, float yaw, float roll) { p.pitch = pitch; p.yaw = yaw; p.roll = roll; }

    public static void pose(PlayerEntityModel m) {
        float t = (System.currentTimeMillis() - start) / 1000f;
        float s = (float) Math.sin(t * 8), c = (float) Math.cos(t * 8), hop = Math.abs(s);
        switch (current) {
            case WAVE -> {
                set(m.rightArm, -0.2f, 0f, 2.5f + s * 0.45f);
                m.head.roll = 0.08f;
            }
            case SIT -> {
                set(m.rightLeg, -1.45f, 0.32f, 0f);
                set(m.leftLeg, -1.45f, -0.32f, 0f);
                set(m.rightArm, -0.65f, 0f, 0.08f);
                set(m.leftArm, -0.65f, 0f, -0.08f);
                for (ModelPart p : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) p.originY += 10f;
            }
            case JAMAL -> { // passinho: ginga de lado, braços cruzando e pés alternando
                float half = (float) Math.sin(t * 4);
                set(m.rightArm, -1.1f + s * 0.5f, half * 0.7f, 0.25f);
                set(m.leftArm, -1.1f - s * 0.5f, half * 0.7f, -0.25f);
                set(m.rightLeg, s * 0.55f, 0f, Math.max(0f, half) * 0.35f);
                set(m.leftLeg, -s * 0.55f, 0f, Math.min(0f, half) * 0.35f);
                m.body.yaw = half * 0.3f;
                m.head.yaw = -half * 0.25f;
                m.head.pitch = hop * 0.18f;
                for (ModelPart p : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm}) p.originY += hop * 1.2f;
            }
            case FLAG -> {
                float sway = (float) Math.sin(t * 3);
                set(m.rightArm, -2.55f, -0.25f + sway * 0.3f, 0f);
                set(m.leftArm, -2.35f, 0.35f + sway * 0.3f, 0f);
                m.body.yaw = sway * 0.2f;
                m.head.pitch = -0.2f;
            }
            case TAKE_L -> { // L na testa e chutinhos alternados
                boolean right = (int) (t * 8 / Math.PI) % 2 == 0;
                set(m.rightArm, -2.35f, -0.75f, 0f);
                set(m.leftArm, 0f, 0f, -0.55f);
                set(m.rightLeg, 0f, 0f, right ? hop * 0.9f : 0f);
                set(m.leftLeg, 0f, 0f, right ? 0f : -hop * 0.9f);
                m.head.roll = c * 0.15f;
                for (ModelPart p : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg}) p.originY -= hop * 2f;
            }
            default -> { }
        }
    }
}
