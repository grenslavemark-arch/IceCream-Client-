package dev.xen;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

public class XenMenuScreen extends Screen {
    private final KeyMapping menuKey;

    public XenMenuScreen(KeyMapping menuKey) {
        super(Component.literal("\u2721 Xen Client").withColor(0xB366FF));
        this.menuKey = menuKey;
    }

    @Override
    protected void init() {
        int x = width / 2 - 75;
        int y = height / 2 - 118;

        addRenderableWidget(new StringWidget((width - font.width(title)) / 2, y, font.width(title), 20, title, font));

        addRenderableWidget(Button.builder(label("HUD", XenClient.showHud), button -> {
            XenClient.showHud = !XenClient.showHud;
            button.setMessage(label("HUD", XenClient.showHud));
        }).bounds(x, y + 24, 150, 20).build());

        addRenderableWidget(Button.builder(label("Auto Sprint", XenClient.autoSprint), button -> {
            XenClient.autoSprint = !XenClient.autoSprint;
            button.setMessage(label("Auto Sprint", XenClient.autoSprint));
        }).bounds(x, y + 48, 150, 20).build());

        addRenderableWidget(Button.builder(label("Freecam", Freecam.active()), button -> {
            Freecam.toggle();
            button.setMessage(label("Freecam", Freecam.active()));
        }).bounds(x, y + 72, 150, 20).build());

        addRenderableWidget(Button.builder(label("Fullbright", XenClient.fullbright), button -> {
            XenClient.fullbright = !XenClient.fullbright;
            button.setMessage(label("Fullbright", XenClient.fullbright));
        }).bounds(x, y + 96, 150, 20).build());

        addRenderableWidget(Button.builder(label("CS Knife", knifeId() != null
                && minecraft.getResourcePackRepository().getSelectedIds().contains(knifeId())), button -> {
            var repo = minecraft.getResourcePackRepository();
            String pack = knifeId();
            if (pack == null) return;
            if (repo.getSelectedIds().contains(pack)) repo.removePack(pack);
            else repo.addPack(pack);
            button.setMessage(label("CS Knife", repo.getSelectedIds().contains(pack)));
            minecraft.options.updateResourcePacks(repo);
        }).bounds(x, y + 120, 150, 20).build());

        addRenderableWidget(Button.builder(label("Armour HUD", XenClient.armorHud), button -> {
            XenClient.armorHud = !XenClient.armorHud;
            button.setMessage(label("Armour HUD", XenClient.armorHud));
        }).bounds(x, y + 144, 150, 20).build());

        addRenderableWidget(Button.builder(label("Player ESP", XenClient.esp), button -> {
            XenClient.esp = !XenClient.esp;
            button.setMessage(label("Player ESP", XenClient.esp));
        }).bounds(x, y + 168, 150, 20).build());

        addRenderableWidget(Button.builder(label("Why?", XenClient.why), button -> {
            XenClient.why = !XenClient.why;
            button.setMessage(label("Why?", XenClient.why));
        }).bounds(x, y + 192, 150, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Done"), button -> onClose())
                .bounds(x, y + 216, 150, 20).build());
    }

    private String knifeId() {
        return minecraft.getResourcePackRepository().getAvailableIds().stream()
                .filter(id -> id.contains("cs_knife")).findFirst().orElse(null);
    }

    private static Component label(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "ON" : "OFF"));
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // 0x99 = 60% opacity, 0x2A0A45 = dark purple
        graphics.fill(0, 0, width, height, 0x992A0A45);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (menuKey.matches(event)) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
