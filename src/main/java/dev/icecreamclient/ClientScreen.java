package dev.icecreamclient;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

import java.util.Comparator;
import java.util.List;

public class ClientScreen extends Screen {

    private static final int PANEL_W = 320;
    private static final int PANEL_H = 285;

    private int left, top;

    public ClientScreen() {
        super(Component.literal("Icecream Client"));
    }

    @Override
    protected void init() {
        left = (this.width - PANEL_W) / 2;
        top = (this.height - PANEL_H) / 2;

        Button base = Button.builder(label("Base Finder", IceCreamClient.baseFinder), b -> {
            IceCreamClient.baseFinder = !IceCreamClient.baseFinder;
            IceCreamClient.forceScan = true;
            b.setMessage(label("Base Finder", IceCreamClient.baseFinder));
        }).bounds(left + 10, top + 28, PANEL_W - 20, 20).build();

        Button light = Button.builder(label("Artificial Light Finder", IceCreamClient.lightFinder), b -> {
            IceCreamClient.lightFinder = !IceCreamClient.lightFinder;
            IceCreamClient.forceScan = true;
            b.setMessage(label("Artificial Light Finder", IceCreamClient.lightFinder));
        }).bounds(left + 10, top + 52, PANEL_W - 20, 20).build();

        Button storage = Button.builder(label("Storage ESP (chests/ender/shulkers)", IceCreamClient.storageEsp), b -> {
            IceCreamClient.storageEsp = !IceCreamClient.storageEsp;
            IceCreamClient.forceScan = true;
            b.setMessage(label("Storage ESP (chests/ender/shulkers)", IceCreamClient.storageEsp));
        }).bounds(left + 10, top + 76, PANEL_W - 20, 20).build();

        addRenderableWidget(base);
        addRenderableWidget(light);
        addRenderableWidget(storage);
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
        g.drawString(this.font, "Icecream Client", left + 8, top + 6, 0xFFFFFFFF);

        int y = top + 106;
        Minecraft mc = Minecraft.getInstance();
        BlockPos me = mc.player != null ? mc.player.blockPosition() : BlockPos.ZERO;

        if (IceCreamClient.baseFinder) {
            g.drawString(this.font, "Possible bases (nearest first)", left + 10, y, 0xFF9CCBFF);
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
            String line = p.getX() + " " + p.getY() + " " + p.getZ() + "  (" + dist + "m, " + unit + " " + h.value() + ")";
            g.drawString(this.font, line, left + 10, y, 0xFFFFFFFF);
            y += 11;
        }
        return y;
    }
}
