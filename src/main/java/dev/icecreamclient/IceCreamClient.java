package dev.icecreamclient;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.levelgen.Heightmap;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class IceCreamClient implements ClientModInitializer {

    public static final String MOD_ID = "icecreamclient";

    /** A suspected base: representative position, score, and the bounding box of its key blocks. */
    public record Hit(BlockPos pos, int value, BlockPos min, BlockPos max, boolean underground) {}

    /** One storage block to highlight, with its color (0..1). */
    public record StorageBox(BlockPos pos, float r, float g, float b) {}

    // Module toggles
    public static boolean baseFinder = false;
    public static boolean lightFinder = false;
    public static boolean storageEsp = false;
    public static boolean spawnerEsp = false;
    public static boolean playerEsp = false;
    public static boolean fullbright = false;
    public static boolean autoSprint = false;
    public static boolean freecam = false;
    public static boolean xray = false;

    // Latest results (replaced wholesale each scan)
    public static volatile List<Hit> baseHits = List.of();
    public static volatile List<Hit> lightHits = List.of();
    public static volatile List<StorageBox> storageBoxes = List.of();
    public static volatile boolean lightUnavailable = false;

    public static boolean forceScan = false;

    // Tunables
    private static final int BASE_SCORE_THRESHOLD = 6; // weighted storage/utility blocks per chunk
    private static final int UNDERGROUND_DEPTH = 6;   // blocks below the surface to count as underground
    private static final int LIGHT_MIN_PER_CHUNK = 2;  // min dark-area light sources per chunk
    private static final int MAX_STORAGE_BOXES = 1500;
    private static final int SCAN_INTERVAL_TICKS = 40;

    private static KeyMapping menuKey;
    private static int timer = 0;
    private static boolean fbApplied = false;
    private static boolean sprintForced = false;
    private static RemotePlayer camEntity = null;
    private static boolean lastSeeThrough = false;

    private static final double FREECAM_SPEED = 0.6;       // blocks per tick
    private static final double FREECAM_FAST_SPEED = 2.0;  // while holding Left Ctrl

    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.icecreamclient.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_0, category));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.consumeClick()) {
                if (mc.screen instanceof ClientScreen) mc.setScreen(null);
                else if (mc.screen == null) mc.setScreen(new ClientScreen());
            }
            tick(mc);
        });

        ClientTickEvents.START_CLIENT_TICK.register(IceCreamClient::freecamTick);

        new Esp().register();
    }

    private static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            baseHits = List.of();
            lightHits = List.of();
            storageBoxes = List.of();
            fbApplied = false;
            sprintForced = false;
            return;
        }
        applyUtilities(mc);
        if (!baseFinder) baseHits = List.of();
        if (!lightFinder) lightHits = List.of();
        if (!storageEsp && !spawnerEsp) storageBoxes = List.of();
        if (!baseFinder && !lightFinder && !storageEsp && !spawnerEsp) return;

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
        List<StorageBox> storage = new ArrayList<>();

        for (int cx = pcx - r; cx <= pcx + r; cx++) {
            for (int cz = pcz - r; cz <= pcz + r; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) continue;
                if (baseFinder) scanBase(level, chunk, bases);
                if (lightFinder && skyLight) scanLights(level, chunk, cx, cz, lights);
                if (storageEsp || spawnerEsp) scanStorage(chunk, storage);
            }
        }
        if (baseFinder) baseHits = bases;
        if (lightFinder) lightHits = lights;
        if (storageEsp || spawnerEsp) storageBoxes = storage;
    }

    // ---- See-through: hide every block except chests, ender chests, shulker boxes, obsidian, water ----
    public static boolean seeThrough() {
        return xray || freecam;
    }

    /** Called from the block-state mixin; true means this block should not be drawn. */
    public static boolean hidesBlock(BlockState s) {
        if (!seeThrough()) return false;
        if (s.isAir()) return false;
        Block b = s.getBlock();
        if (b instanceof ChestBlock || b instanceof EnderChestBlock || b instanceof ShulkerBoxBlock) return false;
        if (s.is(Blocks.OBSIDIAN) || s.is(Blocks.WATER)) return false;
        return true;
    }

    // ---- Freecam: detach the camera onto a client-side entity; the real player stays put ----
    private static boolean keyDown(long window, int key) {
        return GLFW.glfwGetKey(window, key) == GLFW.GLFW_PRESS;
    }

    private static void freecamTick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            camEntity = null;
            freecam = false;
            lastSeeThrough = seeThrough();
            return;
        }

        // Start / stop freecam
        if (freecam && camEntity == null) {
            RemotePlayer e = new RemotePlayer(mc.level, mc.player.getGameProfile());
            Vec3 eye = mc.player.getEyePosition();
            e.setPos(eye.x, eye.y - e.getEyeHeight(), eye.z);
            e.setYRot(mc.player.getYRot());
            e.setXRot(mc.player.getXRot());
            e.xo = e.getX(); e.yo = e.getY(); e.zo = e.getZ();
            e.yRotO = e.getYRot(); e.xRotO = e.getXRot();
            camEntity = e;
            mc.setCameraEntity(e);
        } else if (!freecam && camEntity != null) {
            mc.setCameraEntity(mc.player);
            camEntity = null;
        }

        // Rebuild the world meshes when see-through changes
        boolean st = seeThrough();
        if (st != lastSeeThrough) {
            lastSeeThrough = st;
            mc.levelRenderer.allChanged();
        }

        if (camEntity == null) return;

        // Keep the real player still: release movement/attack keys before the player ticks
        KeyMapping[] blocked = {
                mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight,
                mc.options.keyJump, mc.options.keyShift, mc.options.keySprint,
                mc.options.keyAttack, mc.options.keyUse
        };

        long window = GLFW.glfwGetCurrentContext();
        Vec3 move = Vec3.ZERO;
        boolean fast = false;
        if (mc.screen == null && window != 0L) {
            Vec3 look = camEntity.getLookAngle();
            double yaw = Math.toRadians(camEntity.getYRot());
            Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
            if (keyDown(window, GLFW.GLFW_KEY_W)) move = move.add(look);
            if (keyDown(window, GLFW.GLFW_KEY_S)) move = move.subtract(look);
            if (keyDown(window, GLFW.GLFW_KEY_D)) move = move.add(right);
            if (keyDown(window, GLFW.GLFW_KEY_A)) move = move.subtract(right);
            if (keyDown(window, GLFW.GLFW_KEY_SPACE)) move = move.add(0, 1, 0);
            if (keyDown(window, GLFW.GLFW_KEY_LEFT_SHIFT)) move = move.add(0, -1, 0);
            fast = keyDown(window, GLFW.GLFW_KEY_LEFT_CONTROL);
        }
        for (KeyMapping k : blocked) k.setDown(false);

        // Camera entity follows the player's mouse look, and moves with WASD/Space/Shift
        camEntity.xo = camEntity.getX(); camEntity.yo = camEntity.getY(); camEntity.zo = camEntity.getZ();
        camEntity.yRotO = camEntity.getYRot(); camEntity.xRotO = camEntity.getXRot();
        camEntity.setYRot(mc.player.getYRot());
        camEntity.setXRot(mc.player.getXRot());
        if (move.lengthSqr() > 0) {
            move = move.normalize().scale(fast ? FREECAM_FAST_SPEED : FREECAM_SPEED);
            camEntity.setPos(camEntity.getX() + move.x, camEntity.getY() + move.y, camEntity.getZ() + move.z);
        }
    }

    // ---- Fullbright (client-side night vision) and Auto Sprint ----
    private static void applyUtilities(Minecraft mc) {
        if (fullbright) {
            MobEffectInstance cur = mc.player.getEffect(MobEffects.NIGHT_VISION);
            if (cur == null || cur.getDuration() < 400) {
                mc.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0, false, false));
            }
            fbApplied = true;
        } else if (fbApplied) {
            mc.player.removeEffect(MobEffects.NIGHT_VISION);
            fbApplied = false;
        }

        if (autoSprint) {
            if (mc.options.keyUp.isDown()) {
                mc.options.keySprint.setDown(true);
                sprintForced = true;
            } else if (sprintForced) {
                mc.options.keySprint.setDown(false);
                sprintForced = false;
            }
        } else if (sprintForced) {
            mc.options.keySprint.setDown(false);
            sprintForced = false;
        }
    }

    // ---- Base finder: weight player-type block entities per chunk ----
    private static void scanBase(ClientLevel level, LevelChunk chunk, List<Hit> out) {
        int score = 0;
        BlockPos rep = null;
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockEntity be : chunk.getBlockEntities().values()) {
            int w = weight(be);
            if (w > 0) {
                score += w;
                BlockPos p = be.getBlockPos();
                if (rep == null) rep = p;
                minX = Math.min(minX, p.getX()); minY = Math.min(minY, p.getY()); minZ = Math.min(minZ, p.getZ());
                maxX = Math.max(maxX, p.getX()); maxY = Math.max(maxY, p.getY()); maxZ = Math.max(maxZ, p.getZ());
            }
        }
        if (rep != null && score >= BASE_SCORE_THRESHOLD) {
            boolean underground = false;
            if (level.dimensionType().hasSkyLight()) {
                int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, (minX + maxX) / 2, (minZ + maxZ) / 2);
                underground = surface - maxY >= UNDERGROUND_DEPTH;
            }
            out.add(new Hit(rep, score, new BlockPos(minX, minY, minZ), new BlockPos(maxX, maxY, maxZ), underground));
        }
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

    // ---- Storage search: chests, trapped chests, ender chests, barrels, shulker boxes ----
    private static void scanStorage(LevelChunk chunk, List<StorageBox> out) {
        for (BlockEntity be : chunk.getBlockEntities().values()) {
            if (out.size() >= MAX_STORAGE_BOXES) return;
            float[] c = null;
            if (spawnerEsp && be instanceof SpawnerBlockEntity) c = new float[]{0.2f, 1.0f, 0.3f};
            else if (storageEsp) c = storageColor(be);
            if (c != null) out.add(new StorageBox(be.getBlockPos(), c[0], c[1], c[2]));
        }
    }

    private static float[] storageColor(BlockEntity be) {
        if (be instanceof TrappedChestBlockEntity) return new float[]{1.0f, 0.25f, 0.25f}; // before ChestBlockEntity
        if (be instanceof ChestBlockEntity)        return new float[]{1.0f, 0.67f, 0.0f};
        if (be instanceof EnderChestBlockEntity)   return new float[]{0.67f, 0.25f, 1.0f};
        if (be instanceof BarrelBlockEntity)       return new float[]{0.55f, 0.35f, 0.16f};
        if (be instanceof ShulkerBoxBlockEntity)   return new float[]{1.0f, 0.47f, 0.8f};
        return null;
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
        if (rep != null && count >= LIGHT_MIN_PER_CHUNK) out.add(new Hit(rep, count, rep, rep, false));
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
