package lost;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

// cosméticos 3D melhorados: geometria procedural com shading suave, animações e detalhes
public class CosmeticFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    public static final int WINGS=0, HAT=1, HALO=2, MASK=3, CAPE=4, AURA=5, BAND=6, KATANA=7, EARS=8, CROWN=9;
    private static final Identifier PLAIN = Identifier.of("lostclient", "textures/cos/plain.png");
    private static final int GLOW = 0xF000F0;

    public CosmeticFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) { super(context); }

    public interface Shape { void draw(Pen p, float t, float speed, boolean flying, int color); }

    private static int shade(int c, float k) {
        int r = (int) Math.min(255, (c >> 16 & 255) * k), g = (int) Math.min(255, (c >> 8 & 255) * k), b = (int) Math.min(255, (c & 255) * k);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static int mix(int a, int b, float t) {
        return 0xFF000000 |
            (int)((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t) << 16 |
            (int)((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t) << 8 |
            (int)((a & 255) + ((b & 255) - (a & 255)) * t);
    }

    public static final class Pen {
        private final MatrixStack.Entry e;
        private final VertexConsumer v;
        private final int light;
        Pen(MatrixStack.Entry e, VertexConsumer v, int light) { this.e = e; this.v = v; this.light = light; }

        private void quad(int c, float nx, float ny, float nz, float... p) {
            for (int i = 0; i < 12; i += 3)
                v.vertex(e, p[i] / 16f, p[i + 1] / 16f, p[i + 2] / 16f).color(c).texture(0.5f, 0.5f)
                    .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(e, nx, ny, nz);
        }

        void box(float x, float y, float z, float w, float h, float d, int c) {
            float X = x + w, Y = y + h, Z = z + d;
            quad(c, 0,0,-1, x,y,z, X,y,z, X,Y,z, x,Y,z);
            quad(c, 0,0,1, X,y,Z, x,y,Z, x,Y,Z, X,Y,Z);
            quad(c, -1,0,0, x,y,Z, x,y,z, x,Y,z, x,Y,Z);
            quad(c, 1,0,0, X,y,z, X,y,Z, X,Y,Z, X,Y,z);
            quad(c, 0,-1,0, x,y,Z, X,y,Z, X,y,z, x,y,z);
            quad(c, 0,1,0, x,Y,z, X,Y,z, X,Y,Z, x,Y,Z);
        }

        // caixa com gradiente vertical (topo mais claro)
        void boxGradient(float x, float y, float z, float w, float h, float d, int cBottom, int cTop) {
            for (int i = 0; i < 4; i++) {
                float fy = y + h * i / 4f, fh = h / 4f;
                int c = mix(cBottom, cTop, (i + 0.5f) / 4f);
                box(x, fy, z, w, fh, d, c);
            }
        }

        // cilindro aproximado (para hastes, colunas)
        void cylinder(float x, float y, float z, float r, float h, int c, int segments) {
            for (int i = 0; i < segments; i++) {
                double a1 = i * 2 * Math.PI / segments, a2 = (i + 1) * 2 * Math.PI / segments;
                float x1 = (float) Math.cos(a1) * r, z1 = (float) Math.sin(a1) * r;
                float x2 = (float) Math.cos(a2) * r, z2 = (float) Math.sin(a2) * r;
                int cc = shade(c, 0.8f + (i % 4) * 0.05f);
                quad(cc, (float)(x1/ r), 0, (float)(z1/ r), x+x1,y,z+z1, x+x2,y,z+z2, x+x2,y+h,z+z2, x+x1,y+h,z+z1);
            }
            // tampas
            for (int i = 0; i < segments; i++) {
                double a1 = i * 2 * Math.PI / segments, a2 = (i + 1) * 2 * Math.PI / segments;
                float x1 = (float) Math.cos(a1) * r, z1 = (float) Math.sin(a1) * r;
                float x2 = (float) Math.cos(a2) * r, z2 = (float) Math.sin(a2) * r;
                int cc = shade(c, 0.9f);
                quad(cc, 0,1,0, x,y,z, x+x1,y,z+z1, x+x2,y,z+z2);
                quad(cc, 0,-1,0, x+x1,y+h,z+z1, x,y+h,z, x+x2,y+h,z+z2);
            }
        }

        // prisma triangular (para pontas, lâminas)
        void wedge(float x, float y, float z, float w, float h, float d, int c, boolean inverted) {
            float X = x + w, Y = y + h, Z = z + d;
            float cx = x + w / 2f;
            if (!inverted) {
                quad(c, 0,0,-1, x,y,z, X,y,z, cx,Y,z);
                quad(c, 0,0,1, X,y,Z, x,y,Z, cx,Y,Z);
                quad(c, -1,0,0, x,y,Z, x,y,z, cx,Y,z, cx,Y,Z);
                quad(c, 1,0,0, X,y,z, X,y,Z, cx,Y,Z, cx,Y,z);
                quad(c, 0,-1,0, x,y,Z, X,y,Z, X,y,z, x,y,z);
                quad(c, 0,1,0, cx,Y,z, cx,Y,Z, X,Y,Z, x,Y,Z);
            } else {
                quad(c, 0,0,-1, cx,Y,z, X,y,z, x,y,z);
                quad(c, 0,0,1, x,y,Z, X,y,Z, cx,Y,Z);
                quad(c, -1,0,0, cx,Y,Z, cx,Y,z, x,y,z, x,y,Z);
                quad(c, 1,0,0, cx,Y,z, cx,Y,Z, X,y,Z, X,y,z);
                quad(c, 0,-1,0, x,y,Z, X,y,Z, X,y,z, x,y,z);
                quad(c, 0,1,0, x,Y,z, X,Y,z, cx,Y,Z, cx,Y,z);
            }
        }

        // esfera aproximada (para gemas, olhos)
        void sphere(float cx, float cy, float cz, float r, int c, int rings, int segs) {
            for (int ri = 0; ri < rings; ri++) {
                float v1 = ri * (float) Math.PI / rings, v2 = (ri + 1) * (float) Math.PI / rings;
                float r1 = (float) Math.sin(v1) * r, r2 = (float) Math.sin(v2) * r;
                float y1 = (float) Math.cos(v1) * r, y2 = (float) Math.cos(v2) * r;
                for (int si = 0; si < segs; si++) {
                    double a1 = si * 2 * Math.PI / segs, a2 = (si + 1) * 2 * Math.PI / segs;
                    float x1 = (float) Math.cos(a1), z1 = (float) Math.sin(a1);
                    float x2 = (float) Math.cos(a2), z2 = (float) Math.sin(a2);
                    int cc = shade(c, 0.7f + (ri + si) % 4 * 0.08f);
                    quad(cc, x1 * r1 / r, (y2 - y1) / r, z1 * r1 / r,
                        cx + x1 * r1, cy + y1, cz + z1 * r1,
                        cx + x2 * r1, cy + y1, cz + z2 * r1,
                        cx + x2 * r2, cy + y2, cz + z2 * r2,
                        cx + x1 * r2, cy + y2, cz + z1 * r2);
                }
            }
        }

        // losango (para asas estilizadas)
        void kite(float x, float y, float z, float w, float h, float d, int c) {
            float cx = x + w / 2f, cz = z + d / 2f;
            int cc = c;
            quad(cc, 0,-1,0, cx,y,cz, x,y,cz, cx,y+h/2f,z, cx,y+h/2f,z+d);
            quad(cc, 0,1,0, cx,y+h,cz, cx,y+h/2f,z+d, x,y+h/2f,z, cx,y+h/2f,z);
            // lados
            quad(shade(c,0.8f), -1,0,0, x,y+h/2f,z, x,y,cz, cx,y+h/2f,z+d, cx,y+h/2f,z);
            quad(shade(c,1.1f), 1,0,0, x+w,y+h/2f,z+d, cx,y+h/2f,z+d, cx,y,cz, x+w,y,cz);
        }
    }

    private void draw(MatrixStack m, OrderedRenderCommandQueue q, int light, Shape shape, float t, float speed, boolean flying, int color) {
        q.submitCustom(m, RenderLayers.entityCutoutNoCull(PLAIN), (entry, vc) -> shape.draw(new Pen(entry, vc, light), t, speed, flying, color));
    }

    @Override
    public void render(MatrixStack m, OrderedRenderCommandQueue q, int light, PlayerEntityRenderState state, float limbAngle, float limbDistance) {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null || state.id != mc.player.getId() || state.invisible) return;
        Config cfg = LostClient.cfg;
        boolean[] on = cfg.cos;
        int[] col = new int[10];
        for (int i = 0; i < 10; i++) col[i] = 0xFF000000 | cfg.cosColor[i];
        float t = (System.currentTimeMillis() % 100000) / 1000f;
        var vel = mc.player.getVelocity();
        float speed = (float) Math.min(1.0, Math.sqrt(vel.x * vel.x + vel.z * vel.z) * 4);
        boolean flying = !mc.player.isOnGround() && Math.abs(vel.y) > 0.1;
        float walkCycle = t * (3 + speed * 6);

        // === FLAG EMOTE ===
        if (Emotes.current == Emotes.FLAG) {
            m.push();
            getContextModel().body.applyTransform(m);
            m.translate(0f, 0f, -11 / 16f);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees((float) Math.sin(t * 3) * 18));
            draw(m, q, light, (p, tt, sp, fl, c) -> {
                // mastro com textura de madeira
                p.cylinder(-0.3f, -30, -0.3f, 0.3f, 34, 0xFF8B5A2B, 6);
                // bandeira ondulante com gradiente
                for (int x = 0; x < 24; x++) {
                    float z = (float) Math.sin(tt * 7 - x * 0.4f) * (x / 8f);
                    float wave = (float) Math.sin(tt * 7 - x * 0.4f);
                    for (int y = 0; y < 16; y++) {
                        boolean border = y == 0 || y == 15 || x == 0 || x == 23;
                        boolean logo = x >= 6 && x < 18 && (y == 5 || y == 6 || y == 9 || y == 10);
                        int cc = border ? 0xFFA0A0A0 : logo ? 0xFFFFFFFF : 0xFF1A1A2E;
                        float bright = 0.85f + wave * 0.15f;
                        p.box(0.5f + x, -30 + y, z, 1, 1, 0.5f, shade(cc, bright));
                    }
                }
            }, t, speed, flying, 0);
            m.pop();
        }

        // === HEAD ACCESSORIES ===
        m.push();
        getContextModel().head.applyTransform(m);

        // HAT - chapéu estilo cowboy/wizard com aba curva e copa cônica
        if (on[HAT]) draw(m, q, light, (p, tt, sp, fl, c) -> {
            int dark = shade(c, 0.6f), mid = shade(c, 0.85f), lightC = shade(c, 1.15f);
            // aba larga curvada
            for (int ring = 0; ring < 3; ring++) {
                float r = 8.5f - ring * 0.5f, y = -8.5f - ring * 0.3f, h = 0.6f;
                for (int i = -9; i < 9; i++) for (int j = -9; j < 9; j++) {
                    float dx = i + 0.5f, dz = j + 0.5f, dist = (float) Math.sqrt(dx*dx + dz*dz);
                    if (dist > r || dist < r - 1.5f) continue;
                    float curve = (float) Math.sin(dist / r * Math.PI) * 0.8f;
                    int cc = ring == 0 ? lightC : ring == 1 ? mid : dark;
                    p.box(i, y + curve, j, 1, h, 1, cc);
                }
            }
            // copa cônica (8 camadas diminuindo)
            for (int layer = 0; layer < 8; layer++) {
                float r = 4.5f - layer * 0.5f, y = -9.5f - layer, h = 1.1f;
                int cc = (layer % 2 == 0) ? lightC : mid;
                for (int i = -(int)r; i < r; i++) for (int j = -(int)r; j < r; j++) {
                    if (i*i + j*j > r*r) continue;
                    p.box(i, y, j, 1, h, 1, cc);
                }
            }
            // ponta
            p.box(-1, -17.5f, -1, 2, 2, 2, lightC);
            // faixa decorativa
            for (int i = -5; i < 5; i++) for (int j = -5; j < 5; j++) {
                if (i*i + j*j > 25) continue;
                p.box(i, -9.8f, j, 1, 0.4f, 1, 0xFFC03020);
            }
        }, t, speed, flying, col[HAT]);

        // HALO - anel flutuante com partículas orbitais e pulso
        if (on[HALO]) draw(m, q, light, (p, tt, sp, fl, c) -> {
            float pulse = 1f + 0.15f * (float) Math.sin(tt * 4);
            float y = -14f + (float) Math.sin(tt * 2) * 0.6f;
            int segments = 32;
            for (int i = 0; i < segments; i++) {
                double a1 = i * 2 * Math.PI / segments, a2 = (i + 1) * 2 * Math.PI / segments;
                float x1 = (float) Math.cos(a1) * 5.5f * pulse, z1 = (float) Math.sin(a1) * 5.5f * pulse;
                float x2 = (float) Math.cos(a2) * 5.5f * pulse, z2 = (float) Math.sin(a2) * 5.5f * pulse;
                int cc = mix(c, GLOW, (float) Math.sin(tt * 3 + a1) * 0.5f + 0.5f);
                p.box(x1, y, z1, x2 - x1, 1f, z2 - z1, cc);
            }
            // anel interno menor
            for (int i = 0; i < segments; i++) {
                double a1 = i * 2 * Math.PI / segments, a2 = (i + 1) * 2 * Math.PI / segments;
                float x1 = (float) Math.cos(a1) * 3.5f * pulse, z1 = (float) Math.sin(a1) * 3.5f * pulse;
                float x2 = (float) Math.cos(a2) * 3.5f * pulse, z2 = (float) Math.sin(a2) * 3.5f * pulse;
                p.box(x1, y + 0.5f, z1, x2 - x1, 0.5f, z2 - z1, c);
            }
            // partículas orbitais
            for (int i = 0; i < 8; i++) {
                double a = tt * 2 + i * 2 * Math.PI / 8;
                float x = (float) Math.cos(a) * 7f, z = (float) Math.sin(a) * 7f;
                p.sphere(x, y + 1f, z, 0.6f, GLOW, 4, 6);
            }
        }, t, speed, flying, col[HALO]);

        // MASK - máscara 3D com olheiras, nariz, tiras
        if (on[MASK]) draw(m, q, light, (p, tt, sp, fl, c) -> {
            int dark = shade(c, 0.5f), mid = shade(c, 0.8f), lightC = shade(c, 1.1f);
            // base da máscara (curva facial)
            for (int y = 0; y < 10; y++) for (int x = -5; x < 5; x++) {
                float dy = y - 4.5f;
                float curve = 2.5f - dy * dy * 0.12f;
                if (x < -curve || x > curve) continue;
                int cc = (y < 3 || y > 7) ? dark : mid;
                p.box(x - 0.5f, -9 + y, -5.5f, 1, 1, 1, cc);
            }
            // olheiras recortadas
            for (int eyeX : new int[]{-3, 2}) {
                for (int y = 2; y < 6; y++) for (int x = -1; x <= 1; x++) {
                    p.box(eyeX + x - 0.5f, -9 + y, -5.8f, 1, 1, 0.5f, 0xFF0A0A0A);
                }
            }
            // nariz proeminente
            p.wedge(-1, -5, -6.2f, 2, 3, 1.5f, mid, false);
            // tiras laterais
            for (int side : new int[]{-1, 1}) {
                float sx = side * 5.5f;
                for (int y = 0; y < 10; y++) {
                    p.box(sx, -9 + y, -4f, 0.5f, 1, 2, 0xFF8B2020);
                }
            }
            // tira superior
            for (int x = -4; x < 4; x++) p.box(x, -9, -4f, 1, 0.5f, 2, 0xFF8B2020);
        }, t, speed, flying, col[MASK]);

        // BAND - bandana com nó e pontas com física de tecido
        if (on[BAND]) draw(m, q, light, (p, tt, sp, fl, c) -> {
            int dark = shade(c, 0.6f), mid = shade(c, 0.9f), lightC = shade(c, 1.2f);
            // faixa principal na testa
            for (int x = -5; x < 5; x++) {
                int cc = (x % 2 == 0) ? lightC : mid;
                p.box(x, -7.5f, -4.8f, 1, 2.5f, 0.6f, cc);
            }
            // nó lateral esquerdo
            p.box(-5.5f, -8f, -4f, 2, 3, 2, dark);
            // pontas do nó com animação
            for (int tail = -1; tail <= 1; tail += 2) {
                for (int i = 0; i < 10; i++) {
                    float sway = (float) Math.sin(tt * 4 + i * 0.7) * (1.5f + sp * 2) * (i / 5f);
                    float droop = i * (0.8f - sp * 0.3f);
                    int segC = shade(c, 0.9f + (i % 3) * 0.1f);
                    p.box(tail * 2.5f + sway - 0.5f, -7 + i - droop, 4.5f + i * 0.3f, 1, 1, 0.5f, segC);
                }
            }
            // placa de metal no nó
            p.box(-4, -8.5f, -5f, 3, 1.5f, 0.4f, 0xFFB8BEC4);
            p.box(-3, -8f, -5.3f, 1, 0.5f, 0.2f, 0xFF5A6068); p.box(-2, -8f, -5.3f, 1, 0.5f, 0.2f, 0xFF5A6068);
            p.box(-1, -8f, -5.3f, 1, 0.5f, 0.2f, 0xFF5A6068);
        }, t, speed, flying, col[BAND]);

        // EARS - orelhas pontudas (elfo) com movimento sutil
        if (on[EARS]) draw(m, q, light, (p, tt, sp, fl, c) -> {
            int inner = 0xFFFFB0C0, mid = shade(c, 0.85f), tip = shade(c, 1.1f);
            for (int side : new int[]{-1, 1}) {
                float sx = side * 5.5f;
                float twitch = (tt * 5 % (2 * Math.PI)) < 0.3 ? -0.8f : 0f;
                // base da orelha
                for (int y = 0; y < 5; y++) {
                    float w = 1.5f - y * 0.2f;
                    p.box(sx - w/2, -13 + y + twitch, -2, w, 1, 2, mid);
                }
                // ponta triangular
                p.wedge(sx - 1.5f, -14 + twitch, -2.5f, 3, 2, 2.5f, tip, side < 0);
                // interior da orelha
                for (int y = 1; y < 4; y++) p.box(sx - 0.5f, -12 + y + twitch, -1.5f, 1, 1, 1, inner);
            }
        }, t, speed, flying, col[EARS]);

        // CROWN - coroa real com pontas, gemas e faixa
        if (on[CROWN]) draw(m, q, light, (p, tt, sp, fl, c) -> {
            int gold = c, gemRed = 0xFFE0303A, gemBlue = 0xFF3A7BE0, dark = shade(c, 0.5f);
            // faixa base
            p.cylinder(-5.5f, -10.5f, -5.5f, 5.5f, 1f, dark, 16);
            // pontas da coroa (5 pontas)
            for (int i = 0; i < 5; i++) {
                double a = i * 2 * Math.PI / 5 - Math.PI / 2;
                float px = (float) Math.cos(a) * 4.5f, pz = (float) Math.sin(a) * 4.5f;
                // haste da ponta
                for (int h = 0; h < 4; h++) {
                    float taper = 1f - h * 0.15f;
                    p.box(px - taper/2, -11.5f + h, pz - taper/2, taper, 1, taper, gold);
                }
                // gema no topo
                p.sphere(px, -7.5f, pz, 0.7f, i % 2 == 0 ? gemRed : gemBlue, 5, 8);
            }
            // gemas na faixa
            for (int i = 0; i < 8; i++) {
                double a = i * 2 * Math.PI / 8;
                float px = (float) Math.cos(a) * 4f, pz = (float) Math.sin(a) * 4f;
                p.sphere(px, -10f, pz, 0.4f, i % 2 == 0 ? gemRed : gemBlue, 4, 6);
            }
            // cruz no topo central
            p.box(-1, -9, -5.5f, 2, 3, 0.5f, gemRed);
            p.box(-4, -9.5f, -5.2f, 1, 1, 0.3f, gemBlue);
            p.box(3, -9.5f, -5.2f, 1, 1, 0.3f, gemBlue);
        }, t, speed, flying, col[CROWN]);

        m.pop();

        // === BODY ACCESSORIES ===
        m.push();
        getContextModel().body.applyTransform(m);

        // KATANA - espada detalhada com lâmina, guarda, cabo, bainha
        if (on[KATANA]) {
            m.push();
            m.translate(0f, 5 / 16f, 2.6f / 16f);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(45));
            draw(m, q, light, (p, tt, sp, fl, c) -> {
                int steel = 0xFFB8C0CC, darkSteel = 0xFF5A6070, gold = 0xFFD4A72C,
                    handle = 0xFF4A2670, tsuka = 0xFF8B3A1A, saya = 0xFF1C1A1E;
                // lâmina longa com bisel
                for (int y = 0; y < 28; y++) {
                    float w = 1.8f - y * 0.05f;
                    int cc = y < 24 ? steel : mix(steel, 0xFFFFFFFF, (y - 24) / 4f);
                    p.box(-w/2, -30 + y, 0.5f, w, 1, 0.4f, cc);
                    // fio da lâmina (mais brilhante)
                    if (y < 26) p.box(-w/2, -30 + y, 0.9f, w, 1, 0.1f, 0xFFFFFFFF);
                }
                // ponta (kissaki)
                p.wedge(-1.2f, -2, 0.5f, 2.4f, 2, 0.5f, steel, false);
                // habaki (anel na base da lâmina)
                p.cylinder(-0.7f, -2, 0.3f, 0.7f, 0.5f, gold, 8);
                // tsuba (guarda) - disco octogonal
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    float x = (float) Math.cos(a) * 2.2f, z = (float) Math.sin(a) * 2.2f;
                    p.box(x - 0.3f, -2.5f, z - 0.3f, 0.6f, 0.5f, 0.6f, darkSteel);
                }
                // seppa (arandelas)
                p.cylinder(-0.8f, -2.5f, 0.3f, 0.8f, 0.3f, gold, 8);
                // tsuka (cabo) - envolto em couro
                for (int y = 0; y < 8; y++) {
                    int cc = y % 2 == 0 ? handle : tsuka;
                    p.cylinder(-0.6f, -10.5f + y, 0.3f, 0.6f, 1, cc, 6);
                }
                // kashira (pomel)
                p.sphere(0, -2.5f, 0.3f, 0.7f, darkSteel, 5, 8);
                // menuki (ornamentos no cabo)
                p.sphere(-0.8f, -6f, 1f, 0.3f, gold, 4, 6);
                p.sphere(0.8f, -6f, 1f, 0.3f, gold, 4, 6);
                // saya (bainha) - madeira laqueada
                p.cylinder(-1f, -30, 1f, 1f, 28, saya, 8);
                // kurigata (passador de cordão)
                p.box(-1.5f, -6f, 1.5f, 1, 2, 0.5f, 0xFF2A2018);
                // kojiri (ponta da bainha)
                p.sphere(0, -2, 1.5f, 0.8f, 0xFFD4A72C, 5, 8);
            }, t, speed, flying, col[KATANA]);
            m.pop();
        }

        // WINGS - asas angelicais/demoníacas com penas individuais, membrana e animação suave
        if (on[WINGS]) {
            float rate = flying ? 10f : 2f + speed * 2.5f;
            float flap = 30 + (float) Math.sin(t * rate) * (flying ? 40 : 12);
            float bend = 8 + (float) Math.sin(t * rate - 1f) * (flying ? 30 : 10);
            float spread = flying ? 1f : 0.6f + 0.4f * (float) Math.sin(t * 0.5f);

            for (int side = -1; side <= 1; side += 2) {
                final float fFlap = flap;
                final float fBend = bend;
                final int s = side;
                m.push();
                m.translate(s * 0.8f, 1.5f, 2.5f);
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-s * flap * spread));
                m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-15));

                draw(m, q, light, (p, tt, sp, fl, c) -> {
                    int featherBase = c, featherTip = mix(c, 0xFFFFFFFF, 0.3f), membrane = shade(c, 0.3f);
                    int bone = shade(c, 0.4f);

                    // osso principal (úmero)
                    p.cylinder(0, 0, 0, 0.4f, 8, bone, 6);
                    // osso secundário (rádio/ulna) - desenhado com offset
                    for (int i = 0; i < 7; i++) {
                        float angle = -s * fBend * 0.5f * i / 7f;
                        float x = (float) Math.sin(angle) * 0.3f;
                        float z = (float) (1 - Math.cos(angle)) * 0.3f;
                        float y = -8 - i;
                        int cc = shade(bone, 0.8f + i * 0.03f);
                        p.box(x - 0.15f, y, z - 0.15f, 0.3f, 1, 0.3f, cc);
                    }
                    // osso terciário (mão/asas)
                    for (int i = 0; i < 5; i++) {
                        float angle = -s * fBend * i / 5f;
                        float x = (float) Math.sin(angle) * 0.25f;
                        float z = (float) (1 - Math.cos(angle)) * 0.25f;
                        float y = -15 - i;
                        int cc = shade(bone, 0.7f + i * 0.05f);
                        p.box(x - 0.12f, y, z - 0.12f, 0.25f, 1, 0.25f, cc);
                    }

                    // penas primárias (longas, na ponta)
                    for (int i = 0; i < 10; i++) {
                        final float idx1 = i;
                        float angle = -s * (idx1 * 8f + 10f);
                        float length = 14 - idx1 * 0.8f;
                        float baseAngle = angle;
                        for (int seg = 0; seg < (int)length; seg++) {
                            float w = 0.8f - seg * 0.04f;
                            int cc = mix(featherBase, featherTip, seg / length);
                            // rotaciona a pena em torno do eixo Y
                            float ca = (float) Math.cos(baseAngle), sa = (float) Math.sin(baseAngle);
                            float px = ca * (-seg - 8) * 0.1f;
                            float pz = sa * (-seg - 8) * 0.1f;
                            p.box(px - w/2, -seg - 8, -0.1f, w, 1, 0.2f, cc);
                            // vena central da pena
                            p.box(px - 0.05f, -seg - 8, -0.15f, 0.1f, 1, 0.1f, shade(cc, 0.7f));
                        }
                    }

                    // penas secundárias (mais curtas, alongam o braço)
                    for (int i = 0; i < 12; i++) {
                        final float idx2 = i;
                        float angle = -s * (idx2 * 6f + 5f);
                        float length = 8 - idx2 * 0.4f;
                        float baseY = -4 - idx2 * 0.3f;
                        for (int seg = 0; seg < (int)length; seg++) {
                            float w = 0.6f - seg * 0.03f;
                            int cc = mix(featherBase, featherTip, seg / length);
                            float ca = (float) Math.cos(angle), sa = (float) Math.sin(angle);
                            float px = ca * (-seg - 8) * 0.1f;
                            float pz = sa * (-seg - 8) * 0.1f;
                            p.box(px - w/2, baseY - seg, -0.1f, w, 1, 0.15f, cc);
                        }
                    }

                    // coberteiras (penas pequenas na base)
                    for (int row = 0; row < 3; row++) {
                        for (int i = 0; i < 8; i++) {
                            final float idx3 = i;
                            final int r = row;
                            float angle = -s * (idx3 * 10f);
                            float len = 4 - r;
                            float baseY = -2 - r * 1.5f;
                            for (int seg = 0; seg < len; seg++) {
                                float w = 0.5f;
                                int cc = shade(featherBase, 0.8f + r * 0.1f);
                                float ca = (float) Math.cos(angle), sa = (float) Math.sin(angle);
                                float px = ca * (-seg - 8) * 0.1f;
                                float pz = sa * (-seg - 8) * 0.1f;
                                p.box(px - w/2, baseY - seg, -0.1f, w, 1, 0.1f, cc);
                            }
                        }
                    }
                }, t, speed, flying, col[WINGS]);
                m.pop();
            }
        }

        // AURA - partículas orbitais com trilhas, pulsos e camadas
        if (on[AURA]) draw(m, q, light, (p, tt, sp, fl, c) -> {
            int innerC = c, outerC = mix(c, GLOW, 0.5f);
            // anel interno rápido
            for (int i = 0; i < 12; i++) {
                double a = tt * 3 + i * 2 * Math.PI / 12;
                float r = 5f + (float) Math.sin(tt * 2 + i) * 0.8f;
                float x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r;
                float y = (float) Math.sin(tt * 1.5 + i) * 3f;
                float sz = 0.5f + 0.3f * (float) Math.sin(tt * 4 + i);
                p.sphere(x, 2 + y, z, sz, innerC, 3, 5);
            }
            // anel médio contrário
            for (int i = 0; i < 10; i++) {
                double a = -tt * 2 + i * 2 * Math.PI / 10;
                float r = 8f + (float) Math.cos(tt + i) * 1.2f;
                float x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r;
                float y = (float) Math.cos(tt * 1.2 + i) * 4f;
                float sz = 0.4f + 0.2f * (float) Math.sin(tt * 3 + i);
                p.sphere(x, 4 + y, z, sz, outerC, 3, 5);
            }
            // anel externo lento
            for (int i = 0; i < 8; i++) {
                double a = tt * 0.8 + i * 2 * Math.PI / 8;
                float r = 12f + (float) Math.sin(tt * 0.5 + i) * 2f;
                float x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r;
                float y = (float) Math.sin(tt + i) * 6f;
                p.sphere(x, 8 + y, z, 0.6f, GLOW, 3, 5);
            }
            // partículas ascendentes centrais
            for (int i = 0; i < 15; i++) {
                double a = i * 0.8 + tt * 0.5;
                float h = (tt * 0.8f + i * 0.2f) % 8f;
                float r = 2f + (i % 5) * 0.5f;
                float x = (float) Math.cos(a) * r, z = (float) Math.sin(a) * r;
                float y = 18 - h * 3f;
                float sz = h < 2 ? 0.8f : h < 5 ? 0.5f : 0.3f;
                int cc = mix(c, GLOW, h / 8f);
                p.box(x - sz/2, y, z - sz/2, sz, sz, sz, cc);
            }
            // pulso central
            float pulse = 1f + 0.4f * (float) Math.sin(tt * 2);
            p.sphere(0, 2, 0, 1.5f * pulse, mix(c, GLOW, 0.7f), 4, 6);
        }, t, speed, flying, col[AURA]);

        m.pop();
    }
}
