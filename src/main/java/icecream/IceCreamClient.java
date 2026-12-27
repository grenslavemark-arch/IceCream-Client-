package icecream;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.resources.Identifier;

public class IceCreamClient implements ClientModInitializer {
    static final boolean[] enabled = {true, true, true, true, true, false};

    @Override
    public void onInitializeClient() {
        KeyMapping menu = KeyBindingHelper.registerKeyBinding(new KeyMapping("Open IceCream menu",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));
        KeyMapping setHome = KeyBindingHelper.registerKeyBinding(new KeyMapping("Save my base here",
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, KeyMapping.Category.MISC));
        loadHome();
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatar) helper.register(new HatLayer(avatar));
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (setHome.consumeClick()) {
                if (client.player != null) saveHome(client);
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menu.consumeClick()) {
                if (client.screen == null) client.setScreen(new MenuScreen());
            }
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("icecream-client", "hud"), (graphics, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            if (enabled[0]) graphics.drawString(mc.font, "IceCream Client", 6, 6, accent(0xFF), true);
            if (enabled[1]) graphics.drawString(mc.font, "FPS: " + mc.getFps(), 6, 18, 0xFFFFFFFF, true);
            String pos = "XYZ: " + mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ();
            if (enabled[2]) graphics.drawString(mc.font, pos, 6, 30, 0xFFFFFFFF, true);
            if (enabled[3]) {
                EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
                        EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
                int y = 58;
                for (EquipmentSlot slot : slots) {
                    ItemStack item = mc.player.getItemBySlot(slot);
                    if (!item.isDamageableItem()) continue;
                    int left = item.getMaxDamage() - item.getDamageValue();
                    int color = left * 5 < item.getMaxDamage() ? 0xFFFF5555 : 0xFFFFFFFF;
                    graphics.renderItem(item, 6, y);
                    graphics.drawString(mc.font, String.valueOf(left), 26, y + 4, color, true);
                    y += 18;
                }
            }
            if (enabled[4] && home != null && home[3].equals(mc.level.dimension().identifier().toString())) {
                double dx = Integer.parseInt(home[0]) - mc.player.getX();
                double dz = Integer.parseInt(home[2]) - mc.player.getZ();
                float turn = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYRot());
                String way = Math.abs(turn) < 45 ? "ahead" : Math.abs(turn) > 135 ? "behind" : turn > 0 ? "right" : "left";
                graphics.drawString(mc.font, "Base: " + (int) Math.hypot(dx, dz) + " blocks, " + way, 6, 46, 0xFFFFC4E1, true);
            }
        });
    }

    static final String[] COLOR_NAMES = {"Pink", "Mint", "Blueberry", "Grape", "Mango", "Cherry"};
    private static final int[] COLORS = {0xFF6FB3, 0x3FCF9A, 0x4F8DFF, 0xA66CFF, 0xFFA63D, 0xF0455A};
    static int color = 0;

    static int accent(int alpha) { return (alpha << 24) | COLORS[color]; }

    private static String[] home;

    private static Path homeFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("icecream-home.txt");
    }

    private static void loadHome() {
        try {
            String[] parts = Files.readString(homeFile()).split(",");
            if (parts.length == 4) home = parts;
        } catch (IOException ignored) {
            // nothing saved yet
        }
    }

    private static void saveHome(Minecraft mc) {
        home = new String[] {"" + mc.player.getBlockX(), "" + mc.player.getBlockY(), "" + mc.player.getBlockZ(),
                mc.level.dimension().identifier().toString()};
        try {
            Files.writeString(homeFile(), String.join(",", home));
            mc.player.displayClientMessage(Component.literal("Base saved"), true);
        } catch (IOException e) {
            mc.player.displayClientMessage(Component.literal("Could not save base"), true);
        }
    }
}
