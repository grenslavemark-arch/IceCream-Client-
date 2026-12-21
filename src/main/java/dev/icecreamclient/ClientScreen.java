package dev.icecreamclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.Comparator;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class ClientScreen extends Screen {

    private static final int PANEL_W = 320;
    private static final int PANEL_H = 310;

    private int left, top;

    public ClientScreen() {
        super(Component.literal("Ice-Cream Client"));
    }

    @Override
    protected void init() {
        left = (this.width - PANEL_W) / 2;
        top = (this.height - PANEL_H) / 2;

        // Two columns of toggles
        toggle("Base Finder", 0, 0, () -> IceCreamClient.baseFinder, v -> IceCreamClient.baseFinder = v);
        toggle("Light Finder", 1, 0, () -> IceCreamClient.lightFinder, v -> IceCreamClient.lightFinder = v);
        toggle("Storage ESP", 0, 1, () -> IceCreamClient.storageEsp, v -> IceCreamClient.storageEsp = v);
        toggle("Spawner ESP", 1, 1, () -> IceCreamClient.spawnerEsp, v -> IceCreamClient.spawnerEsp = v);
        toggle("Player ESP", 0, 2, () -> IceCreamClient.playerEsp, v -> IceCreamClient.playerEsp = v);
        toggle("Fullbright", 1, 2, () -> IceCreamClient.fullbright, v -> IceCreamClient.fullbright = v);
        toggle("Auto Sprint", 0, 3, () -> IceCreamClient.autoSprint, v -> IceCreamClient.autoSprint = v);
        toggle("Freecam", 1, 3, () -> IceCreamClient.freecam, v -> IceCreamClient.freecam = v);
        toggle("See-Through", 0, 4, () -> IceCreamClient.xray, v -> IceCreamClient.xray = v);
    }

    private void toggle(String name, int col, int row, BooleanSupplier get, Consumer<Boolean> set) {
        int w = (PANEL_W - 30) / 2;
        int x = left + 10 + col * (w + 10);
        int y = top + 28 + row * 24;
        Button b = Button.builder(label(name, get.getAsBoolean()), btn -> {
            set.accept(!get.getAsBoolean());
            IceCreamClient.forceScan = true;
            btn.setMessage(label(name, get.getAsBoolean()));
        }).bounds(x, y, w, 20).build();
        addRenderableWidget(b);
    }

    // Tiny pixel-art ice cream cone (9x14 px): cherry, pink scoop, cream rim, waffle cone
    private static final String[] ICE_CREAM = {
            "....R....",
            "...PPP...",
            "..PPPPP..",
            ".PPPPPPP.",
            ".PPPPPPP.",
            "CCCCCCCCC",
            ".TDTDTDT.",
            ".DTDTDTD.",
            "..TDTDT..",
            "..DTDTD..",
            "...TDT...",
            "...DTD...",
            "....T....",
            "....D...."
    };

    private static void drawIceCream(GuiGraphics g, int x, int y) {
        for (int row = 0; row < ICE_CREAM.length; row++) {
            String line = ICE_CREAM[row];
            for (int col = 0; col < line.length(); col++) {
                int color;
                switch (line.charAt(col)) {
                    case 'R': color = 0xFFE53935; break; // cherry
                    case 'P': color = 0xFFFF8FC8; break; // pink scoop
                    case 'C': color = 0xFFFFF1F7; break; // cream rim
                    case 'T': color = 0xFFD9A25A; break; // cone
                    case 'D': color = 0xFFB97F3A; break; // cone (waffle shade)
                    default: continue;
                }
                g.fill(x + col, y + row, x + col + 1, y + row + 1, color);
            }
        }
    }

    private static Component label(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "ON" : "OFF"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // No vanilla blur/dim: keep the world visible behind the semi-transparent panel.
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float delta) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // Panel: semi-transparent blue with a brighter border and header strip
        g.fill(left - 1, top - 1, left + PANEL_W + 1, top + PANEL_H + 1, 0xCC4DA3FF);
        g.fill(left, top, left + PANEL_W, top + PANEL_H, 0xB30A2A5E);
        g.fill(left, top, left + PANEL_W, top + 20, 0xCC1E5BD6);
        drawIceCream(g, left + 8, top + 3);
        g.drawString(this.font, "Ice-Cream Client", left + 22, top + 6, 0xFFFFFFFF);

        Minecraft mc = Minecraft.getInstance();
        BlockPos me = mc.player != null ? mc.player.blockPosition() : BlockPos.ZERO;
        String xyz = me.getX() + " " + me.getY() + " " + me.getZ();
        g.drawString(this.font, xyz, left + PANEL_W - 8 - this.font.width(xyz), top + 6, 0xFFCFE4FF);

        int y = top + 152;

        if (IceCreamClient.baseFinder) {
            g.drawString(this.font, "Possible bases (pink = underground)", left + 10, y, 0xFF9CCBFF);
            y += 11;
            y = drawHits(g, IceCreamClient.baseHits, me, y, "score");
        }
        if (IceCreamClient.lightFinder) {
            y += 4;
            g.drawString(this.font, "Lights in dark areas", left + 10, y, 0xFF9CCBFF);
            y += 11;
            if (IceCreamClient.lightUnavailable) {
                g.drawString(this.font, "Not available in this dimension", left + 10, y, 0xFFFFFFFF);
            } else {
                drawHits(g, IceCreamClient.lightHits, me, y, "lights");
            }
        }

        super.render(g, mouseX, mouseY, delta); // draws the buttons on top
    }

    private int drawHits(GuiGraphics g, List<IceCreamClient.Hit> hits, BlockPos me, int y, String unit) {
        if (hits.isEmpty()) {
            g.drawString(this.font, "none found yet", left + 10, y, 0xFFB8C7DD);
            return y + 11;
        }
        List<IceCreamClient.Hit> sorted = hits.stream()
                .sorted(Comparator.comparingDouble(h -> h.pos().distSqr(me)))
                .limit(5).toList();
        for (IceCreamClient.Hit h : sorted) {
            BlockPos p = h.pos();
            int dist = (int) Math.sqrt(p.distSqr(me));
            String line = p.getX() + " " + p.getY() + " " + p.getZ() + "  (" + dist + "m, " + unit + " " + h.value() + ")"
                    + (h.underground() ? " UG" : "");
            g.drawString(this.font, line, left + 10, y, 0xFFFFFFFF);
            y += 11;
        }
        return y;
    }
}
