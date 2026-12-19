package ru.sonsofpervouralsk.client;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import ru.sonsofpervouralsk.Net;
import ru.sonsofpervouralsk.Role;

/** Окно выбора роли в древнерусском стиле. Кнопки - ванильные (для кликов), а рисуем поверх сами. */
public class RoleScreen extends Screen {
    private static final int PW = 300, PH = 290;
    private final int takenMask;
    private final int myRole;
    private final boolean locked;

    public RoleScreen(int takenMask, int myRole, boolean locked) {
        super(Component.literal("Выбор роли"));
        this.takenMask = takenMask;
        this.myRole = myRole;
        this.locked = locked;
    }

    private int px() {
        return (this.width - PW) / 2;
    }

    private int py() {
        return (this.height - PH) / 2;
    }

    private int cardY(int i) {
        return py() + 56 + i * 42;
    }

    @Override
    protected void init() {
        for (Role r : Role.values()) {
            Button b = Button.builder(Component.empty(), btn -> choose(r))
                    .bounds(px() + 14, cardY(r.id), PW - 28, 38).build();
            b.active = !locked && (takenMask & (1 << r.id)) == 0;
            this.addRenderableWidget(b);
        }
        Button leave = Button.builder(Component.empty(), btn -> leaveGame())
                .bounds(px() + 14, py() + 228, PW - 28, 26).build();
        leave.active = myRole >= 0;
        this.addRenderableWidget(leave);
        this.addRenderableWidget(Button.builder(Component.empty(), btn -> this.onClose())
                .bounds(px() + PW / 2 - 50, py() + PH - 24, 100, 16).build());
    }

    private void leaveGame() {
        ClientPlayNetworking.send(new Net.SelectRolePayload(-1));
        this.onClose();
    }

    private void choose(Role r) {
        ClientPlayNetworking.send(new Net.SelectRolePayload(r.id));
        this.onClose();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractRenderState(g, mx, my, delta);

        int px = px(), py = py();
        Ui.plank(g, px, py, PW, PH);
        Ui.townsRow(g, px + 14, py + 10, PW - 28, Ui.RED);
        Ui.centered(g, this.font, "ВЫБЕРИ СВОЮ ДОЛЮ", this.width / 2, py + 22, Ui.GOLD, true);
        String sub = locked ? "Роль выбрана. Менять поздно!" : "Бюст Ильича взирает на тебя...";
        Ui.centered(g, this.font, sub, this.width / 2, py + 36, Ui.PARCH, true);

        for (Role r : Role.values()) {
            int x = px + 14, y = cardY(r.id), w = PW - 28, h = 38;
            boolean taken = (takenMask & (1 << r.id)) != 0;
            boolean mine = myRole == r.id;
            boolean hover = !locked && !taken && mx >= x && mx < x + w && my >= y && my < y + h;

            int bg = taken ? 0xFF241A12 : hover ? Ui.WOOD_LIGHT : Ui.WOOD_MID;
            g.fill(x, y, x + w, y + h, bg);
            int edge = mine ? Ui.GOLD : (hover ? Ui.GOLD : Ui.GOLD_DARK);
            g.fill(x, y, x + w, y + 1, edge);
            g.fill(x, y + h - 1, x + w, y + h, edge);
            g.fill(x, y, x + 1, y + h, edge);
            g.fill(x + w - 1, y, x + w, y + h, edge);

            // Эмблема-печать с первой буквой.
            g.fill(x + 5, y + 5, x + 33, y + 33, taken ? 0xFF3A2A20 : Ui.RED_DARK);
            g.fill(x + 6, y + 6, x + 32, y + 32, taken ? 0xFF4A3A30 : Ui.RED);
            Ui.big(g, this.font, r.title.substring(0, 1), x + 19, y + 11, 2.0f, taken ? 0xFF8A7A6A : Ui.PARCH);

            String title = r.title + " - " + r.profession + (taken ? "  (занято)" : "") + (mine ? "  (твоя)" : "");
            g.text(this.font, title, x + 40, y + 5, taken ? 0xFF8A7A6A : Ui.GOLD, true);
            int ly = y + 17;
            for (String line : wrap(r.blurb, w - 48)) {
                g.text(this.font, line, x + 40, ly, taken ? 0xFF7A6A5A : Ui.PARCH, false);
                ly += 10;
            }
        }

        // Карточка "Выйти из игры"
        int lx = px + 14, ly = py + 228, lw = PW - 28, lh = 26;
        boolean canLeave = myRole >= 0;
        boolean leaveHover = canLeave && mx >= lx && mx < lx + lw && my >= ly && my < ly + lh;
        g.fill(lx, ly, lx + lw, ly + lh, !canLeave ? 0xFF241A12 : leaveHover ? Ui.RED : Ui.RED_DARK);
        int ledge = canLeave ? Ui.GOLD : Ui.GOLD_DARK;
        g.fill(lx, ly, lx + lw, ly + 1, ledge);
        g.fill(lx, ly + lh - 1, lx + lw, ly + lh, ledge);
        g.fill(lx, ly, lx + 1, ly + lh, ledge);
        g.fill(lx + lw - 1, ly, lx + lw, ly + lh, ledge);
        Ui.centered(g, this.font, "Выйти из игры", this.width / 2, ly + 4, canLeave ? Ui.PARCH : 0xFF6A5A4A, true);
        Ui.centered(g, this.font, "Сбросить роль и не участвовать", this.width / 2, ly + 15,
                canLeave ? 0xFFD8B8A0 : 0xFF5A4A3A, false);

        int bx = px + PW / 2 - 50, by = py + PH - 24;
        boolean closeHover = mx >= bx && mx < bx + 100 && my >= by && my < by + 16;
        g.fill(bx, by, bx + 100, by + 16, closeHover ? Ui.WOOD_LIGHT : Ui.WOOD_DARK);
        Ui.centered(g, this.font, "Закрыть", this.width / 2, by + 4, Ui.PARCH, true);
    }

    private List<String> wrap(String text, int maxWidth) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = cur.isEmpty() ? word : cur + " " + word;
            if (this.font.width(candidate) > maxWidth && !cur.isEmpty()) {
                out.add(cur.toString());
                cur = new StringBuilder(word);
            } else {
                cur = new StringBuilder(candidate);
            }
        }
        if (!cur.isEmpty()) out.add(cur.toString());
        return out;
    }
}
