package dev.xen;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.*;

public class InventoryButtons {
    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> container)) return;
            AbstractContainerMenu menu = container.getMenu();
            if (!(menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu
                    || menu instanceof HopperMenu || menu instanceof DispenserMenu)) return;

            int x = (width + 176) / 2 + 4;
            int y = height / 2 - 40;
            Screens.getWidgets(screen).add(Button.builder(Component.literal("Steal"),
                    b -> moveAll(menu, false)).bounds(x, y, 50, 20).build());
            Screens.getWidgets(screen).add(Button.builder(Component.literal("Dump"),
                    b -> moveAll(menu, true)).bounds(x, y + 24, 50, 20).build());
        });
    }

    private static void moveAll(AbstractContainerMenu menu, boolean fromPlayer) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null) return;

        for (Slot slot : menu.slots) {
            boolean isPlayerSlot = slot.container == mc.player.getInventory();
            if (isPlayerSlot == fromPlayer && slot.hasItem()) {
                mc.gameMode.handleContainerInput(
                        menu.containerId, slot.index, 0, ContainerInput.QUICK_MOVE, mc.player);
            }
        }
    }
}
