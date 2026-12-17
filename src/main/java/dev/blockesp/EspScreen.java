package dev.blockesp;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class EspScreen extends Screen {
    private static final int ACCENT = 0xFF33D6FF;
    private static final int PANEL = 0xF012151C;
    private static final int BUTTON = 0xFF222835;
    private static final int HOVER = 0xFF323B4E;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GRAY = 0xFF8B95A7;
    private static final int ROW = 20;
    private static final int[] COLORS = {0x33E6FF, 0x33FF77, 0xFFE14D, 0xFFC233, 0xFF7A33, 0xFF3D6E, 0xB24DFF, 0x4D7CFF, 0xFFFFFF};

    private record Hit(int x, int y, int w, int h, Runnable action) {}

    private final List<Hit> buttons = new ArrayList<>();
    private String query = "";
    private int scroll = 0;
    private int mouseX;
    private int mouseY;

    public EspScreen() {
        super(Component.literal("Block ESP"));
    }

    private int panelW() {
        return Math.min(360, width - 16);
    }

    @Override
    protected void init() {
        int w = panelW();
        EditBox search = new EditBox(font, (width - w) / 2 + 8, 76, w - 16, 18, Component.literal("Szukaj"));
        search.setHint(Component.literal("Szukaj bloku, np. diament / diamond"));
        search.setValue(query);
        search.setResponder(text -> {
            query = text;
            scroll = 0;
        });
        addRenderableWidget(search);
    }

    private void button(GuiGraphicsExtractor g, int x, int y, int w, String label, boolean active, Runnable action) {
        boolean hover = mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + 16;
        g.fill(x, y, x + w, y + 16, hover ? HOVER : BUTTON);
        if (active) g.fill(x, y + 14, x + w, y + 16, ACCENT);
        g.centeredText(font, label, x + w / 2, y + 4, active ? ACCENT : WHITE);
        buttons.add(new Hit(x, y, w, 16, action));
    }

    private void changed() {
        Config.save();
        Scanner.reset();
    }

    private List<String> listed() {
        Config c = Config.get();
        if (query.isBlank()) return new ArrayList<>(c.blocks.keySet());
        String q = query.toLowerCase(Locale.ROOT).trim();
        List<String> out = new ArrayList<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            String id = BuiltInRegistries.BLOCK.getKey(block).toString();
            if (id.contains(q) || block.getName().getString().toLowerCase(Locale.ROOT).contains(q)) out.add(id);
        }
        return out;
    }

    private String nameOf(String id) {
        for (Block block : BuiltInRegistries.BLOCK) {
            if (BuiltInRegistries.BLOCK.getKey(block).toString().equals(id)) return block.getName().getString();
        }
        return id;
    }

    private void add(String id) {
        Config c = Config.get();
        c.blocks.putIfAbsent(id, new Config.Entry(true, COLORS[c.blocks.size() % COLORS.length]));
        c.blocks.get(id).on = true;
        changed();
    }

    private void addLookedAt() {
        if (minecraft.level != null && minecraft.hitResult instanceof BlockHitResult hit
                && hit.getType() == HitResult.Type.BLOCK) {
            Block block = minecraft.level.getBlockState(hit.getBlockPos()).getBlock();
            add(BuiltInRegistries.BLOCK.getKey(block).toString());
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float a) {
        mouseX = mx;
        mouseY = my;
        buttons.clear();
        Config c = Config.get();
        int w = panelW();
        int x = (width - w) / 2;

        g.fill(x, 8, x + w, height - 8, PANEL);
        g.fill(x, 8, x + w, 10, ACCENT);
        g.text(font, "BLOCK ESP", x + 8, 18, ACCENT);
        button(g, x + w - 68, 14, 60, c.enabled ? "WŁĄCZONE" : "WYŁ.", c.enabled, () -> {
            c.enabled = !c.enabled;
            changed();
        });

        int q = (w - 16) / 3;
        button(g, x + 8, 36, q - 2, "Wypełnienie", c.fill, () -> { c.fill = !c.fill; changed(); });
        button(g, x + 8 + q, 36, q - 2, "Tracery", c.tracers, () -> { c.tracers = !c.tracers; changed(); });
        button(g, x + 8 + 2 * q, 36, q - 2, "Pulsowanie", c.pulse, () -> { c.pulse = !c.pulse; changed(); });

        button(g, x + 8, 56, 18, "-", false, () -> { c.range = Math.max(16, c.range - 16); changed(); });
        g.centeredText(font, "Zasięg " + c.range, x + 68, 60, WHITE);
        button(g, x + 110, 56, 18, "+", false, () -> { c.range = Math.min(192, c.range + 16); changed(); });
        button(g, x + 134, 56, 70, "Linia: " + c.lineWidth, false, () -> { c.lineWidth = c.lineWidth % 5 + 1; changed(); });
        button(g, x + w - 148, 56, 140, "+ blok, na który patrzę", false, this::addLookedAt);

        List<String> ids = listed();
        int top = 100;
        int visible = Math.max(1, (height - 30 - top) / ROW);
        scroll = Math.max(0, Math.min(scroll, ids.size() - visible));
        for (int i = scroll; i < Math.min(ids.size(), scroll + visible); i++) {
            String id = ids.get(i);
            Config.Entry e = c.blocks.get(id);
            int y = top + (i - scroll) * ROW;
            if (e != null) {
                g.fill(x + 8, y + 2, x + 20, y + 14, 0xFF000000 | e.color);
                buttons.add(new Hit(x + 8, y + 2, 12, 12, () -> {
                    int index = 0;
                    for (int k = 0; k < COLORS.length; k++) {
                        if (COLORS[k] == e.color) index = k + 1;
                    }
                    e.color = COLORS[index % COLORS.length];
                    changed();
                }));
            }
            g.text(font, font.plainSubstrByWidth(nameOf(id), w - 110), x + 26, y + 4, e != null && e.on ? WHITE : GRAY);
            if (e == null) {
                button(g, x + w - 68, y, 60, "Dodaj", false, () -> add(id));
            } else {
                button(g, x + w - 68, y, 40, e.on ? "WŁ." : "WYŁ.", e.on, () -> { e.on = !e.on; changed(); });
                button(g, x + w - 24, y, 16, "x", false, () -> { c.blocks.remove(id); changed(); });
            }
        }
        g.text(font, "Kwadrat koloru = zmiana koloru. Znaleziono: " + Scanner.hits().size(), x + 8, height - 20, GRAY);

        super.extractRenderState(g, mx, my, a);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        if (event.button() != 0) return false;
        for (Hit hit : buttons) {
            if (mouseX >= hit.x && mouseX < hit.x + hit.w && mouseY >= hit.y && mouseY < hit.y + hit.h) {
                hit.action.run();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        scroll -= (int) Math.signum(vertical) * 2;
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
