package ru.sonsofpervouralsk.client;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import ru.sonsofpervouralsk.ModItems;
import ru.sonsofpervouralsk.Net;

/** Барный шейкер Кранча: выбери 3 предмета еды/напитков из инвентаря и взболтай. */
public class ShakerScreen extends Screen {
    private static final int PW = 300, PH = 262, PER_PAGE = 7;

    private record Entry(int slot, String name, int count) {}

    private final List<Entry> entries = new ArrayList<>();
    private final int[] picks = {-1, -1, -1};
    private int page;

    public ShakerScreen() {
        super(Component.literal("Барный шейкер"));
    }

    private int px() {
        return (this.width - PW) / 2;
    }

    private int py() {
        return (this.height - PH) / 2;
    }

    private int rowY(int i) {
        return py() + 80 + i * 17;
    }

    @Override
    protected void init() {
        entries.clear();
        Inventory inv = this.minecraft.player.getInventory();
        for (int i = 0; i < 36; i++) {
            ItemStack st = inv.getItem(i);
            if (ModItems.isMixable(st)) {
                entries.add(new Entry(i, st.getHoverName().getString(), st.getCount()));
            }
        }
        build();
    }

    private int pickedCount(int slot) {
        int n = 0;
        for (int p : picks) if (p == slot) n++;
        return n;
    }

    private boolean complete() {
        return picks[0] >= 0 && picks[1] >= 0 && picks[2] >= 0;
    }

    private void build() {
        this.clearWidgets();
        int px = px();
        int first = page * PER_PAGE;
        for (int i = 0; i < PER_PAGE && first + i < entries.size(); i++) {
            Entry e = entries.get(first + i);
            this.addRenderableWidget(Button.builder(Component.empty(), b -> addPick(e))
                    .bounds(px + 14, rowY(i), PW - 28, 15).build());
        }
        Button prev = Button.builder(Component.empty(), b -> { page--; build(); })
                .bounds(px + 14, py() + 202, 40, 14).build();
        prev.active = page > 0;
        Button next = Button.builder(Component.empty(), b -> { page++; build(); })
                .bounds(px + PW - 54, py() + 202, 40, 14).build();
        next.active = (page + 1) * PER_PAGE < entries.size();
        this.addRenderableWidget(prev);
        this.addRenderableWidget(next);

        this.addRenderableWidget(Button.builder(Component.empty(), b -> {
            picks[0] = picks[1] = picks[2] = -1;
            build();
        }).bounds(px + 14, py() + PH - 30, 100, 18).build());

        Button go = Button.builder(Component.empty(), b -> shake())
                .bounds(px + PW - 114, py() + PH - 30, 100, 18).build();
        go.active = complete();
        this.addRenderableWidget(go);
    }

    private void addPick(Entry e) {
        if (complete() || pickedCount(e.slot()) >= e.count()) return;
        for (int i = 0; i < 3; i++) {
            if (picks[i] < 0) {
                picks[i] = e.slot();
                break;
            }
        }
        build();
    }

    private void shake() {
        if (!complete()) return;
        ClientPlayNetworking.send(new Net.ShakePayload(picks[0], picks[1], picks[2]));
        this.onClose();
    }

    private String nameOf(int slot) {
        for (Entry e : entries) if (e.slot() == slot) return e.name();
        return "?";
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractRenderState(g, mx, my, delta);
        int px = px(), py = py();
        Ui.plank(g, px, py, PW, PH);
        Ui.townsRow(g, px + 14, py + 10, PW - 28, Ui.RED);
        Ui.centered(g, this.font, "БАРНЫЙ ШЕЙКЕР КРАНЧА", this.width / 2, py + 22, Ui.GOLD, true);
        Ui.centered(g, this.font, "Выбери три предмета еды или напитка", this.width / 2, py + 34, Ui.PARCH, true);

        // три слота
        for (int i = 0; i < 3; i++) {
            int x = px + 14 + i * 91, y = py + 48, w = 86, h = 22;
            g.fill(x, y, x + w, y + h, 0xFF1A0E06);
            int edge = picks[i] >= 0 ? Ui.GOLD : Ui.GOLD_DARK;
            g.fill(x, y, x + w, y + 1, edge);
            g.fill(x, y + h - 1, x + w, y + h, edge);
            g.fill(x, y, x + 1, y + h, edge);
            g.fill(x + w - 1, y, x + w, y + h, edge);
            String label = picks[i] >= 0 ? trim(nameOf(picks[i]), w - 6) : "пусто";
            Ui.centered(g, this.font, label, x + w / 2, y + 7, picks[i] >= 0 ? Ui.PARCH : 0xFF6A5A4A, true);
        }

        // список
        int first = page * PER_PAGE;
        if (entries.isEmpty()) {
            Ui.centered(g, this.font, "В карманах пусто: нужна еда или напитки", this.width / 2, py + 120, Ui.PARCH, true);
        }
        for (int i = 0; i < PER_PAGE && first + i < entries.size(); i++) {
            Entry e = entries.get(first + i);
            int x = px + 14, y = rowY(i), w = PW - 28, h = 15;
            boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
            g.fill(x, y, x + w, y + h, hover ? Ui.WOOD_LIGHT : Ui.WOOD_MID);
            g.fill(x, y + h - 1, x + w, y + h, Ui.WOOD_DARK);
            g.text(this.font, trim(e.name(), w - 90) + "  x" + e.count(), x + 5, y + 4, Ui.PARCH, true);
            int picked = pickedCount(e.slot());
            if (picked > 0) {
                String s = "выбрано " + picked;
                g.text(this.font, s, x + w - 5 - this.font.width(s), y + 4, Ui.GOLD, true);
            }
        }

        int pages = Math.max(1, (entries.size() + PER_PAGE - 1) / PER_PAGE);
        Ui.centered(g, this.font, (page + 1) + " / " + pages, this.width / 2, py + 205, Ui.PARCH, true);
        drawBtn(g, px + 14, py + 202, 40, 14, "<<", page > 0, mx, my);
        drawBtn(g, px + PW - 54, py + 202, 40, 14, ">>", (page + 1) * PER_PAGE < entries.size(), mx, my);
        drawBtn(g, px + 14, py + PH - 30, 100, 18, "Сбросить", true, mx, my);
        drawBtn(g, px + PW - 114, py + PH - 30, 100, 18, "Взболтать!", complete(), mx, my);
    }

    private void drawBtn(GuiGraphicsExtractor g, int x, int y, int w, int h, String text, boolean enabled, int mx, int my) {
        boolean hover = enabled && mx >= x && mx < x + w && my >= y && my < y + h;
        g.fill(x, y, x + w, y + h, !enabled ? 0xFF241A12 : hover ? Ui.RED : Ui.RED_DARK);
        int edge = enabled ? Ui.GOLD : Ui.GOLD_DARK;
        g.fill(x, y, x + w, y + 1, edge);
        g.fill(x, y + h - 1, x + w, y + h, edge);
        g.fill(x, y, x + 1, y + h, edge);
        g.fill(x + w - 1, y, x + w, y + h, edge);
        Ui.centered(g, this.font, text, x + w / 2, y + (h - 8) / 2, enabled ? Ui.PARCH : 0xFF6A5A4A, true);
    }

    private String trim(String s, int maxWidth) {
        if (this.font.width(s) <= maxWidth) return s;
        while (s.length() > 1 && this.font.width(s + "..") > maxWidth) s = s.substring(0, s.length() - 1);
        return s + "..";
    }
}
