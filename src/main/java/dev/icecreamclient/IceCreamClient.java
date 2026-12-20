package dev.icecreamclient;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class IceCreamClient implements ClientModInitializer {

    public record Hit(BlockPos pos, int value) {}

    // Module toggles
    public static boolean baseFinder = false;
    public static boolean lightFinder = false;

    // Latest results (replaced wholesale each scan)
    public static volatile List<Hit> baseHits = List.of();
    public static volatile List<Hit> lightHits = List.of();
    public static volatile boolean lightUnavailable = false;

    public static boolean forceScan = false;

    // Tunables
    private static final int BASE_SCORE_THRESHOLD = 6; // weighted storage/utility blocks per chunk
    private static final int LIGHT_MIN_PER_CHUNK = 2;  // min dark-area light sources per chunk
    private static final int SCAN_INTERVAL_TICKS = 40;

    private static KeyMapping menuKey;
    private static int timer = 0;

    @Override
    public void onInitializeClient() {
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.icecreamclient.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_0, KeyMapping.Category.MISC));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.consumeClick()) {
                if (mc.screen instanceof ClientScreen) mc.setScreen(null);
                else if (mc.screen == null) mc.setScreen(new ClientScreen());
            }
            tick(mc);
        });
    }

    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            baseHits = List.of();
            lightHits = List.of();
            return;
        }
        if (!baseFinder) baseHits = List.of();
        if (!lightFinder) lightHits = List.of();
        if (!baseFinder && !lightFinder) return;

        if (!forceScan && ++timer % SCAN_INTERVAL_TICKS != 0) return;
        forceScan = false;
        scan(mc);
    }

    private static void scan(Minecraft mc) {
        ClientLevel level = mc.level;
        int pcx = mc.player.blockPosition().getX() >> 4;
        int pcz = mc.player.blockPosition().getZ() >> 4;
        int r = Math.min(mc.options.renderDistance().get(), 16);
        boolean skyLight = level.dimensionType().hasSkyLight();
        lightUnavailable = lightFinder && !skyLight;

        List<Hit> bases = new ArrayList<>();
        List<Hit> lights = new ArrayList<>();

        for (int cx = pcx - r; cx <= pcx + r; cx++) {
            for (int cz = pcz - r; cz <= pcz + r; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                if (baseFinder) scanBase(chunk, bases);
                if (lightFinder && skyLight) scanLights(level, chunk, cx, cz, lights);
            }
        }
        if (baseFinder) baseHits = bases;
        if (lightFinder) lightHits = lights;
    }

    // ---- Base finder: weight player-type block entities per chunk ----
    private static void scanBase(LevelChunk chunk, List<Hit> out) {
        int score = 0;
        BlockPos rep = null;
        for (BlockEntity be : chunk.getBlockEntities().values()) {
            int w = weight(be);
            if (w > 0) {
                score += w;
                if (rep == null) rep = be.getBlockPos();
            }
        }
        if (rep != null && score >= BASE_SCORE_THRESHOLD) out.add(new Hit(rep, score));
    }

    private static int weight(BlockEntity be) {
        if (be instanceof BeaconBlockEntity) return 6;
        if (be instanceof ShulkerBoxBlockEntity) return 3;
        if (be instanceof EnderChestBlockEntity) return 2;
        if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity
                || be instanceof AbstractFurnaceBlockEntity || be instanceof HopperBlockEntity
                || be instanceof DispenserBlockEntity) return 1;
        return 0;
    }

    // ---- Artificial light finder: light blocks with zero sky light ----
    private static void scanLights(ClientLevel level, LevelChunk chunk, int cx, int cz, List<Hit> out) {
        LevelChunkSection[] sections = chunk.getSections();
        int minY = chunk.getMinY();
        int count = 0;
        BlockPos rep = null;
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection sec = sections[i];
            if (sec == null || sec.hasOnlyAir() || !sec.maybeHas(IceCreamClient::isLightBlock)) continue;
            int baseY = minY + i * 16;
            for (int x = 0; x < 16; x++)
                for (int y = 0; y < 16; y++)
                    for (int z = 0; z < 16; z++) {
                        if (!isLightBlock(sec.getBlockState(x, y, z))) continue;
                        BlockPos p = new BlockPos(cx * 16 + x, baseY + y, cz * 16 + z);
                        if (level.getBrightness(LightLayer.SKY, p) == 0) {
                            count++;
                            if (rep == null) rep = p;
                        }
                    }
        }
        if (rep != null && count >= LIGHT_MIN_PER_CHUNK) out.add(new Hit(rep, count));
    }

    private static boolean isLightBlock(BlockState s) {
        return s.is(Blocks.TORCH) || s.is(Blocks.WALL_TORCH)
                || s.is(Blocks.SOUL_TORCH) || s.is(Blocks.SOUL_WALL_TORCH)
                || s.is(Blocks.REDSTONE_TORCH) || s.is(Blocks.REDSTONE_WALL_TORCH)
                || s.is(Blocks.LANTERN) || s.is(Blocks.SOUL_LANTERN)
                || s.is(Blocks.GLOWSTONE) || s.is(Blocks.SEA_LANTERN)
                || s.is(Blocks.SHROOMLIGHT) || s.is(Blocks.REDSTONE_LAMP)
                || s.is(Blocks.CAMPFIRE) || s.is(Blocks.SOUL_CAMPFIRE);
    }
}
