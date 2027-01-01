package lost;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public class WaypointScreen extends Screen {
    private TextFieldWidget field;
    private Config.Waypoint selected;
    private int scroll;

    WaypointScreen() { super(Text.literal("Waypoints")); }

    private int w() { return Math.min(360, width - 16); }
    private int left() { return (width - w()) / 2; }
    private int rows() { return Math.max(1, (height - 90) / 22); }

    private List<Config.Waypoint> list() {
        List<Config.Waypoint> l = new ArrayList<>();
        for (Config.Waypoint p : LostClient.cfg.waypoints) if (Waypoints.sameWorld(client, p)) l.add(p);
        return l;
    }

    @Override
    protected void init() {
        field = new TextFieldWidget(textRenderer, left() + 8, 30, w() - 130, 18, Text.literal("Nome"));
        field.setMaxLength(32);
        field.setPlaceholder(Text.literal("Nome do selecionado"));
        if (selected != null) field.setText(Waypoints.name(selected));
        field.setChangedListener(t -> { if (selected != null) selected.name = t; });
        addDrawableChild(field);
    }

    private void button(DrawContext ctx, int x, int y, int bw, String label, int color) {
        ctx.fill(x, y, x + bw, y + 18, 0xA03F3F3F);
        ctx.drawTextWithShadow(textRenderer, label, x + (bw - textRenderer.getWidth(label)) / 2, y + 5, color);
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) { }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        int x = left(), w = w();
        ctx.fill(x, 4, x + w, height - 4, 0x90000000);
        ctx.drawTextWithShadow(textRenderer, "< Waypoints deste mundo", x + 8, 12, 0xFFFFFFFF);
        button(ctx, x + w - 116, 30, 108, "+ Criar aqui", 0xFF55FF55);
        List<Config.Waypoint> l = list();
        for (int i = scroll; i < l.size() && i < scroll + rows(); i++) {
            Config.Waypoint p = l.get(i);
            int y = 56 + (i - scroll) * 22;
            ctx.fill(x + 8, y, x + w - 8, y + 20, p == selected ? 0xC0696969 : 0x703F3F3F);
            ctx.fill(x + 8, y, x + 11, y + 20, Hud.color(p.color));
            String info = Waypoints.name(p) + "  " + p.x + " " + p.y + " " + p.z
                + (Waypoints.here(client, p) ? "  " + Waypoints.distance(client, p) + "m" : "  (outra dimensão)");
            ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(info, w - 130), x + 16, y + 6, p.hidden ? 0xFF8C8C8C : 0xFFFFFFFF);
            button(ctx, x + w - 108, y + 1, 30, "Cor", Hud.color(p.color));
            button(ctx, x + w - 75, y + 1, 40, p.hidden ? "Ver" : "Ocultar", 0xFFAEAEAE);
            button(ctx, x + w - 32, y + 1, 22, "X", 0xFFFF5555);
        }
        if (l.isEmpty()) ctx.drawTextWithShadow(textRenderer, "Nenhum waypoint ainda.", x + 8, 62, 0xFFAEAEAE);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int x = left(), w = w();
        if (my >= 8 && my < 24 && mx >= x && mx < x + 160) { client.setScreen(new ModuleListScreen()); return true; }
        if (my >= 30 && my < 48 && mx >= x + w - 116 && mx < x + w - 8) {
            selected = Waypoints.add(client, "Waypoint " + (LostClient.cfg.waypoints.size() + 1), 4);
            field.setText(selected.name);
            return true;
        }
        List<Config.Waypoint> l = list();
        for (int i = scroll; i < l.size() && i < scroll + rows(); i++) {
            int y = 56 + (i - scroll) * 22;
            if (my < y || my >= y + 20 || mx < x + 8 || mx >= x + w - 8) continue;
            Config.Waypoint p = l.get(i);
            if (mx >= x + w - 32) {
                LostClient.cfg.waypoints.remove(p);
                if (selected == p) { selected = null; field.setText(""); }
            } else if (mx >= x + w - 75) p.hidden = !p.hidden;
            else if (mx >= x + w - 108) p.color = (p.color + 1) % 9;
            else { selected = p; field.setText(Waypoints.name(p)); }
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(Math.max(0, list().size() - rows()), scroll - (int) Math.signum(vertical)));
        return true;
    }

    @Override
    public void removed() { LostClient.cfg.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
