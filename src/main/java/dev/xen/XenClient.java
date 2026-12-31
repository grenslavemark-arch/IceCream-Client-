package dev.xen;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public class XenClient implements ClientModInitializer {
    static boolean showHud = true;
    static boolean autoSprint = true;

    static boolean armorHud = true;
    public static boolean esp = false;
    static boolean why = false;
    static boolean fullbright = false;
    private static boolean addedNightVision = false;

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(id("general"));
        KeyMapping hudKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.xenclient.hud", InputConstants.KEY_H, category));
        KeyMapping sprintKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.xenclient.sprint", InputConstants.KEY_V, category));

        KeyMapping menuKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.xenclient.menu", InputConstants.KEY_RSHIFT, category));

        KeyMapping freecamKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.xenclient.freecam", InputConstants.KEY_G, category));
        KeyMapping brightKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.xenclient.fullbright", InputConstants.KEY_B, category));

        ResourceLoader.registerBuiltinPack(id("cs_knife"),
                FabricLoader.getInstance().getModContainer("xenclient").orElseThrow(),
                Component.literal("CS Knife"), PackActivationType.NORMAL);

        KeyMapping espKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.xenclient.esp", InputConstants.KEY_J, category));
        InventoryButtons.register();
        DeathRoasts.register();

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (hudKey.consumeClick()) showHud = !showHud;
            while (sprintKey.consumeClick()) autoSprint = !autoSprint;

            while (menuKey.consumeClick()) mc.gui.setScreen(new XenMenuScreen(menuKey));

            while (freecamKey.consumeClick()) Freecam.toggle();
            while (brightKey.consumeClick()) fullbright = !fullbright;
            while (espKey.consumeClick()) esp = !esp;
            Freecam.tick(mc);

            var player = mc.player;
            if (player != null) {
                if (fullbright && !player.hasEffect(MobEffects.NIGHT_VISION)) {
                    player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false, false));
                    addedNightVision = true;
                } else if (!fullbright && addedNightVision) {
                    player.removeEffect(MobEffects.NIGHT_VISION);
                    addedNightVision = false;
                }
            }
            if (autoSprint && !Freecam.active() && player != null && mc.options.keyUp.isDown()
                    && !player.isCrouching() && !player.isUsingItem()
                    && !player.horizontalCollision
                    && player.getFoodData().getFoodLevel() > 6) {
                player.setSprinting(true);
            }
        });

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, id("hud"), XenClient::drawHud);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath("xenclient", path);
    }

    private static void drawHud(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (armorHud) drawArmor(graphics, mc);
        if (!showHud) return;

        String[] lines = {
                "Xen Client",
                "FPS: " + mc.getFps(),
                String.format("XYZ: %.1f / %.1f / %.1f",
                        mc.player.getX(), mc.player.getY(), mc.player.getZ()),
                "Facing: " + mc.player.getDirection().getName(),
                "Auto Sprint: " + (autoSprint ? "ON" : "OFF")
        };

        for (int i = 0; i < lines.length; i++) {
            int color = i == 0 ? 0xFFB366FF : 0xFFFFFFFF;
            graphics.text(mc.font, lines[i], 4, 4 + i * 10, color);
        }
    }

    private static void drawArmor(GuiGraphicsExtractor graphics, Minecraft mc) {
        EquipmentSlot[] slots = {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        };
        int x = graphics.guiWidth() - 56;
        int y = graphics.guiHeight() - 90;

        for (EquipmentSlot slot : slots) {
            ItemStack stack = mc.player.getItemBySlot(slot);
            if (stack.isEmpty()) continue;

            graphics.item(stack, x, y);
            graphics.itemDecorations(mc.font, stack, x, y);

            if (stack.isDamageableItem()) {
                int left = stack.getMaxDamage() - stack.getDamageValue();
                int color = left * 4 < stack.getMaxDamage() ? 0xFFFF5555 : 0xFFFFFFFF;
                graphics.text(mc.font, String.valueOf(left), x + 20, y + 4, color);
            }
            y += 18;
        }
    }
}
