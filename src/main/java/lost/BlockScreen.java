package lost;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

// escolha dos blocos que o Auto Mine pode quebrar
public class BlockScreen extends Screen {
    private final Screen parent;
    private final List<Block> shown = new ArrayList<>();
    private TextFieldWidget search;
    private int scroll;

    BlockScreen(Screen parent) { super(Text.literal("Blocos")); this.parent = parent; }

    private int cols() { return Math.max(6, Math.min(18, (width - 30) / 20)); }
    private int rows() { return Math.max(2, (height - 70) / 20); }
    private int left() { return (width - cols() * 20) / 2; }
    private static String id(Block b) { return Registries.BLOCK.getId(b).toString(); }

    private void filter(String q) {
        shown.clear();
        scroll = 0;
        String s = q.toLowerCase();
        for (Block b : Registries.BLOCK)
            if (b.asItem() != Items.AIR && (id(b).contains(s) || b.getName().getString().toLowerCase().contains(s))) shown.add(b);
    }

    @Override
    protected void init() {
        search = new TextFieldWidget(textRenderer, left(), 22, 150, 16, Text.literal("Buscar"));
        search.setPlaceholder(Text.literal("Buscar bloco..."));
        search.setChangedListener(this::filter);
        addDrawableChild(search);
        filter("");
        int y = height - 24;
        addDrawableChild(ButtonWidget.builder(Text.literal("Voltar"), b -> close()).dimensions(left(), y, 60, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Limpar"), b -> LostClient.cfg.blocks.clear()).dimensions(left() + 64, y, 60, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Marcar os visíveis"), b -> {
            for (Block bl : shown) if (!LostClient.cfg.blocks.contains(id(bl))) LostClient.cfg.blocks.add(id(bl));
        }).dimensions(left() + 128, y, 100, 20).build());
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) { }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        ctx.fill(left() - 8, 2, left() + cols() * 20 + 8, height - 2, 0xC0000000);
        ctx.drawTextWithShadow(textRenderer, "Blocos do Auto Mine — " + LostClient.cfg.blocks.size() + " marcados", left(), 8, 0xFFFFFFFF);
        Block hover = null;
        for (int i = scroll * cols(); i < shown.size() && i < (scroll + rows()) * cols(); i++) {
            int n = i - scroll * cols(), x = left() + n % cols() * 20, y = 42 + n / cols() * 20;
            Block b = shown.get(i);
            boolean over = mx >= x && mx < x + 20 && my >= y && my < y + 20;
            ctx.fill(x + 1, y + 1, x + 19, y + 19, LostClient.cfg.blocks.contains(id(b)) ? 0xFFAEAEAE : over ? 0xFF696969 : 0x803F3F3F);
            ctx.drawItem(b.asItem().getDefaultStack(), x + 2, y + 2);
            if (over) hover = b;
        }
        super.render(ctx, mx, my, delta);
        if (hover != null) ctx.drawTooltip(textRenderer, hover.getName(), mx, my);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        int cx = (int) click.x() - left(), cy = (int) click.y() - 42;
        if (cx >= 0 && cx < cols() * 20 && cy >= 0 && cy < rows() * 20) {
            int i = (scroll + cy / 20) * cols() + cx / 20;
            if (i < shown.size()) {
                String id = id(shown.get(i));
                if (!LostClient.cfg.blocks.remove(id)) LostClient.cfg.blocks.add(id);
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        int max = Math.max(0, (shown.size() + cols() - 1) / cols() - rows());
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(vertical) * 2));
        return true;
    }

    @Override
    public void close() { LostClient.cfg.save(); client.setScreen(parent); }

    @Override
    public boolean shouldPause() { return false; }
}
