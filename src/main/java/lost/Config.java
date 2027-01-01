package lost;
import com.google.gson.Gson;
import java.nio.file.*;
import net.fabricmc.loader.api.FabricLoader;

public class Config {
    public static final String[] NAMES = {"FPS", "Coordenadas", "Armadura", "Poções", "CPS", "Keystrokes",
        "NoHurtCam", "Fullbright", "Low Fire", "Time Changer", "Toggle Sprint", "Zoom",
        "Direção", "Ping", "Contador de Dia", "Saturação", "Combo", "Crosshair", "Escudo Baixo", "Toggle Sneak", "Aviso Durab.",
        "Freecam", "Freelook", "Waypoints", "Shulker", "Contorno Bloco", "Vida do Alvo", "- Partículas", "Itens Menores", "Glint Custom", "X-Ray", "Auto Mine", "TriggerBot", "Shield Breaker", "Lunge Swap", "Fast Use", "Auto Click"};
    public static final int FPS=0, COORDS=1, ARMOR=2, POTIONS=3, CPS=4, KEYS=5, HURT=6, BRIGHT=7, FIRE=8, TIME=9, SPRINT=10, ZOOM=11,
        DIR=12, PING=13, DAY=14, SAT=15, COMBO=16, CROSS=17, SHIELD=18, SNEAK=19, DURA=20,
        FREECAM=21, FREELOOK=22, WAYPOINTS=23, SHULKER=24, BLOCK=25, DAMAGE=26, PARTICLES=27, SMALL=28, GLINT=29,
        XRAY=30, AUTOMINE=31, TRIGGER=32, SHIELDBREAK=33, LUNGE=34, FASTUSE=35, AUTOCLICK=36;
    // módulos que aparecem no HUD (posição i = HUD[i])
    public static final int[] HUD = {FPS, COORDS, ARMOR, POTIONS, CPS, KEYS, DIR, PING, DAY, SAT, COMBO, DAMAGE, WAYPOINTS};
    public static final int HUD_COUNT = HUD.length;
    private static final int[][] DEF = {{4,4},{4,16},{4,60},{4,140},{4,28},{70,60},{4,40},{120,4},{120,16},{120,28},{120,40},{120,60},{4,100}};

    public boolean[] on = {true, true, true, true, true, true, true, false, true, false, true, true,
        true, true, false, false, true, false, false, false, true,
        false, false, false, true, false, false, false, false, false,
        false, false, false, false, false, false, false};
    public int[][] pos = defaults();
    public float[] scale = ones();
    public java.util.List<Waypoint> waypoints = new java.util.ArrayList<>();
    public static class Waypoint { int x, y, z, color = 4; String dim, world, name; boolean hidden; }
    public int[][] opt = new int[NAMES.length][16];
    { opt[AUTOCLICK][0] = 11; } // começa em 12 CPS
    public int[] hot = new int[NAMES.length];   // tecla de atalho de cada módulo (0 = nenhuma)
    public java.util.List<String> blocks = new java.util.ArrayList<>();
    public boolean[] cos = new boolean[10];
    public int[] cosColor = {0xEEEEEE, 0x2B2B2B, 0xFFD84A, 0xF2F2F2, 0xFFFFFF, 0xFFCC33, 0x1C1C1C, 0x8C8C8C, 0x222222, 0xE8C547};
    public int opacity = 0, accent = 0, bgImage = 0;
    public boolean animation = true, tips = true, notify = true, click = true;
    public Style[] style = styles();
    public boolean snap = true, grid = false;
    public int hudScale = 2;
    public static final float[] SCALES = {0.8f, 0.9f, 1f, 1.1f, 1.25f, 1.5f};

    public static class Style {
        int color = 0xFFFFFFFF, color2 = 0xFF696969, mode = 0, bg = 0x70000000, border = 0xFFAEAEAE, pad = 3;
        boolean shadow = true, showBg = true, showBorder = false, rounded = true;
        boolean bold = false, bar = true, icon = true, label = true, depth = true;
        int accent = 0xFFAEAEAE, labelColor = 0xFFAEAEAE;
    }

    static Style def(int id) {
        Style s = new Style();
        if (id == SAT) s.color = 0xFFFFD000;
        if (id == GLINT) s.color = 0xFF55FFFF;
        return s;
    }

    static Style[] styles() {
        Style[] a = new Style[NAMES.length];
        for (int i = 0; i < a.length; i++) a[i] = def(i);
        return a;
    }

    static Config profile(int n) {
        try { return fix(new Gson().fromJson(Files.readString(FILE.resolveSibling("lostclient-perfil" + n + ".json")), Config.class)); }
        catch (Exception e) { return null; }
    }

    void saveProfile(int n) {
        try { Files.writeString(FILE.resolveSibling("lostclient-perfil" + n + ".json"), new Gson().toJson(this)); }
        catch (Exception e) { System.err.println("LostClient: " + e); }
    }

    private static final String CORES = "Cor:Branco,Cinza,Vermelho,Verde,Ciano,Azul,Amarelo,Rosa,Arco-íris";
    private static final String HUDOPT = CORES + ";Fundo:Sim,Não;Sombra:Sim,Não";
    // opções próprias de cada módulo, na ordem de NAMES. "Rótulo:valor padrão,outros"
    public static final String[] SPEC = {
        HUDOPT + ";Formato:FPS: 60,60 FPS,60", HUDOPT + ";Estilo:Uma linha,3 linhas;Mostrar direção:Sim,Não",
        HUDOPT + ";Durabilidade:Número,Porcentagem,Nada;Item na mão:Não,Sim", HUDOPT + ";Mostrar tempo:Sim,Não",
        HUDOPT + ";Botões:Esquerdo,Os dois", HUDOPT + ";Botões do mouse:Sim,Não;Barra de espaço:Sim,Não",
        "", "Intensidade:Máxima,Média", "Altura do fogo:Baixo,Muito baixo,Normal", "Hora:Meio-dia,Pôr do sol,Meia-noite,Amanhecer",
        "", "Força:4x,2x,3x,6x,8x",
        HUDOPT + ";Formato:Completo,Curto", HUDOPT + ";Cor pelo ping:Não,Sim", HUDOPT, "Cor:Amarelo,Laranja,Branco,Ciano;Mostrar número:Não,Sim",
        HUDOPT + ";Zera depois de:3s,5s,10s", "Cor:Branco,Cinza,Vermelho,Verde,Ciano,Azul,Amarelo,Rosa,Arco-íris;Formato:Cruz,Ponto,Cruz com ponto;Tamanho:4,3,6,8;Abertura:0,2,4",
        "Altura:Baixo,Muito baixo,Pouco", "", "Avisar em:10%,20%,30%", "Velocidade:Normal,Lenta,Rápida",
        "Câmera:Atrás,Frente;Modo:Segurar,Alternar", HUDOPT + ";Máximo:4,8,2", "Posição:Topo,Embaixo", CORES,
        "Mostrar:25%,10%,50%,0%", "Tamanho:70%,50%,85%", HUDOPT, "Cor:Ciano,Branco,Vermelho,Verde,Azul,Amarelo,Rosa,Cinza",
        "Mostrar:Só minérios,Minérios e baús", "Ferramenta:Automática,Picareta,Machado,Pá,Item na mão;Parar com pouca durabilidade:Sim,Não",
        "Todos os mobs:Não,Sim;Players:Não,Sim;Mobs hostis:Sim,Não;Mobs passivos:Não,Sim;Funcionar em servidores:Não,Sim",
        "Funcionar em servidores:Não,Sim", "", "", ""};
    static {
        // vida do alvo e waypoints usam as opções de HUD
        SPEC[DAMAGE] = HUDOPT + ";Mostrar:Nome e vida,Só vida";
        SPEC[WAYPOINTS] = HUDOPT + ";Máximo:4,8,2;Marcador no mundo:Sim,Não;Salvar onde morrer:Sim,Não";
        SPEC[SMALL] = "Tamanho:70%,50%,85%";
        SPEC[GLINT] = "Cor:Ciano,Branco,Vermelho,Verde,Azul,Amarelo,Rosa,Cinza";
        SPEC[AUTOMINE] = "Ferramenta:Automática,Picareta,Machado,Pá,Item na mão;Parar com pouca durabilidade:Sim,Não;Atraso entre blocos:0 ms,100 ms,250 ms,500 ms,1 s"
            + ";Minerar:Qualquer bloco,Só minérios,Só os blocos marcados;Desligar depois de:Nunca,5 min,15 min,30 min,60 min;Andar para frente:Não,Sim;Parar com inventário cheio:Não,Sim"
            + ";Durabilidade mínima:10,30,50,100";
        SPEC[TRIGGER] = "Todos os mobs:Não,Sim;Players:Não,Sim;Mobs hostis:Sim,Não;Mobs passivos:Não,Sim;Funcionar em servidores:Não,Sim"
            + ";Atraso do golpe:0 ms,50 ms,100 ms,200 ms,300 ms,500 ms,1 s;Carga do golpe:100%,90%,80%;Alcance máximo:3.0,2.8,2.5,2.0"
            + ";Só com arma na mão:Não,Sim;Atacar usando item:Não,Sim;Só golpe crítico:Não,Sim";
        SPEC[SHIELDBREAK] = "Funcionar em servidores:Não,Sim;Atraso antes do golpe:0 ms,50 ms,100 ms,200 ms,300 ms,500 ms"
            + ";Atraso para voltar:100 ms,50 ms,200 ms,400 ms,600 ms;Voltar ao item anterior:Sim,Não;Recarga:1 s,500 ms,250 ms,2 s;Sem precisar clicar:Não,Sim";
        SPEC[FASTUSE] = "Fast XP:Sim,Não;Velocidade do XP:Máxima,Rápida,Média;Botão Trade All:Sim,Não;Velocidade das trocas:Máxima,Rápida,Normal,Lenta;Acelerar outros itens:Não,Sim";
        SPEC[AUTOCLICK] = "CPS:1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,20;Só com arma na mão:Não,Sim;Modo:Normal,Legit (respeita cooldown)";
        SPEC[LUNGE] = "Atraso para voltar:50 ms,100 ms,150 ms,250 ms,500 ms;Voltar ao item anterior:Sim,Não;Intervalo entre usos:0 ms,250 ms,500 ms,1 s";
        SPEC[AUTOMINE] = "Ferramenta:Automática,Picareta,Machado,Pá,Item na mão;Parar com pouca durabilidade:Sim,Não;Atraso entre blocos:0 ms,100 ms,250 ms,500 ms,1 s"
            + ";Minerar:Qualquer bloco,Só minérios,Só os blocos marcados;Desligar depois de:Nunca,5 min,15 min,30 min,60 min;Andar para frente:Não,Sim;Parar com inventário cheio:Não,Sim"
            + ";Durabilidade mínima:10,30,50,100;Modo:Normal,Legit (delay aleatório)";
        SPEC[TRIGGER] = "Todos os mobs:Não,Sim;Players:Não,Sim;Mobs hostis:Sim,Não;Mobs passivos:Não,Sim;Funcionar em servidores:Não,Sim"
            + ";Atraso do golpe:0 ms,50 ms,100 ms,200 ms,300 ms,500 ms,1 s;Carga do golpe:100%,90%,80%;Alcance máximo:3.0,2.8,2.5,2.0"
            + ";Só com arma na mão:Não,Sim;Atacar usando item:Não,Sim;Só golpe crítico:Não,Sim;Modo:Normal,Legit (rotação suave)";
    }

    public static String[] labels(int id) { return SPEC[id].isEmpty() ? new String[0] : SPEC[id].split(";"); }
    public static String[] choices(int id, int k) {
        String[] lbl = labels(id);
        if (k < 0 || k >= lbl.length) return new String[0];
        String o = lbl[k];
        return o.substring(o.indexOf(':') + 1).split(",");
    }
    public int v(int id, int k) {
        if (id < 0 || id >= opt.length || k < 0 || k >= opt[id].length) return 0;
        return opt[id][k];
    }
    public String s(int id, int k) {
        String[] ch = choices(id, k);
        if (ch.length == 0) return "";
        return ch[opt[id][k] % ch.length];
    }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("lostclient.json");

    static Config load() {
        try {
            Config c = new Gson().fromJson(Files.readString(FILE), Config.class);
            if (c != null) return fix(c);
        } catch (Exception ignored) { }
        return new Config();
    }

    // mantém o que já estava salvo e completa os módulos novos
    private static Config fix(Config c) {
                // mantém o que já estava salvo e completa os módulos novos
                Config d = new Config();
        System.arraycopy(c.on, 0, d.on, 0, Math.min(c.on.length, d.on.length));
        System.arraycopy(c.pos, 0, d.pos, 0, Math.min(c.pos.length, d.pos.length));
        System.arraycopy(c.scale, 0, d.scale, 0, Math.min(c.scale.length, d.scale.length));
        if (c.opt != null) {
            for (int i = 0; i < Math.min(c.opt.length, d.opt.length); i++) {
                System.arraycopy(c.opt[i], 0, d.opt[i], 0, Math.min(c.opt[i].length, d.opt[i].length));
            }
        }
        if (c.hot != null) {
            System.arraycopy(c.hot, 0, d.hot, 0, Math.min(c.hot.length, d.hot.length));
        }
        if (c.waypoints != null) d.waypoints = c.waypoints;
        if (c.blocks != null) d.blocks = c.blocks;
        if (c.cos != null) System.arraycopy(c.cos, 0, d.cos, 0, Math.min(c.cos.length, d.cos.length));
        if (c.cosColor != null) System.arraycopy(c.cosColor, 0, d.cosColor, 0, Math.min(c.cosColor.length, d.cosColor.length));
        d.opacity = c.opacity; d.accent = c.accent; d.bgImage = c.bgImage;
        d.animation = c.animation; d.tips = c.tips; d.notify = c.notify; d.click = c.click;
        d.snap = c.snap; d.grid = c.grid; d.hudScale = c.hudScale;
        Style[] st = styles();
        if (c.style != null) {
            for (int i = 0; i < Math.min(c.style.length, st.length); i++) {
                if (c.style[i] != null) st[i] = c.style[i];
            }
        }
        d.style = st;
        return d;
    }

    static int[][] defaults() {
        int[][] p = new int[HUD_COUNT][];
        for (int i = 0; i < HUD_COUNT; i++) p[i] = DEF[i].clone();
        return p;
    }

    static float[] ones() {
        float[] s = new float[HUD_COUNT];
        java.util.Arrays.fill(s, 1f);
        return s;
    }

    void save() {
        try { Files.writeString(FILE, new Gson().toJson(this)); }
        catch (Exception e) { System.err.println("LostClient: " + e); }
    }
}
