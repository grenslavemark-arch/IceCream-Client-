package dev.xen;

import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

public class DeathRoasts {
    private static final String[] ROASTS = {
        "%s can't seem to find the ground.",
        "%s can't seem to find their armour.",
        "%s can't seem to find the dodge button.",
        "%s can't seem to find the health bar.",
        "%s can't seem to find a safe place to stand.",
        "%s forgot how to stay alive. Why?",
        "%s has the survival instincts of a wet biscuit.",
        "%s pressed the wrong button. All of them.",
        "%s really thought that would work.",
        "%s is speedrunning the respawn screen.",
        "%s was outsmarted by the game. On easy.",
        "%s donated their items to the floor.",
        "%s, the tutorial misses you.",
        "%s found a creative way to lose.",
        "Somewhere, a villager is laughing at %s.",
        "%s brought confidence. Should have brought armour.",
        "%s has left the chat (and their loot)."
    };

    private static final String[] SKELETON_ROASTS = {
        "%s lost a fight to someone with no muscles.",
        "%s got out-aimed by a pile of bones.",
        "%s is now a certified pincushion.",
        "%s forgot that shields exist."
    };

    private static boolean bySkeleton(Object[] args) {
        return args.length > 1 && args[1] instanceof Component killer
                && killer.getContents() instanceof TranslatableContents kind
                && (kind.getKey().equals("entity.minecraft.skeleton")
                    || kind.getKey().equals("entity.minecraft.stray")
                    || kind.getKey().equals("entity.minecraft.bogged"));
    }

    private static final String[] ZOMBIE_ROASTS = {
        "%s fell asleep watching The Last of Us.",
        "%s got caught by something that walks at half speed.",
        "%s lost an argument with someone who only says \"uurgh\".",
        "%s had brains after all. Past tense.",
        "%s forgot that zombies can be outwalked."
    };

    private static boolean byZombie(Object[] args) {
        return args.length > 1 && args[1] instanceof Component killer
                && killer.getContents() instanceof TranslatableContents kind
                && (kind.getKey().equals("entity.minecraft.zombie")
                    || kind.getKey().equals("entity.minecraft.zombie_villager")
                    || kind.getKey().equals("entity.minecraft.husk")
                    || kind.getKey().equals("entity.minecraft.drowned"));
    }

    private static final String[] SPIDER_ROASTS = {
        "%s apparently has arachnophobia.",
        "%s lost to something that could be beaten with a slipper.",
        "%s got tangled up in their own bad decisions.",
        "%s was outnumbered by legs, not by skill. Well, also skill."
    };

    private static boolean bySpider(Object[] args) {
        return args.length > 1 && args[1] instanceof Component killer
                && killer.getContents() instanceof TranslatableContents kind
                && (kind.getKey().equals("entity.minecraft.spider")
                    || kind.getKey().equals("entity.minecraft.cave_spider"));
    }

    private static final String[] GHAST_ROASTS = {
        "%s died because of- well, that's reasonable.",
        "%s got blown up by a crying balloon. Honestly, fair.",
        "%s could have hit it back. Easier said than done.",
        "%s was going to be roasted anyway."
    };

    private static boolean byGhast(Object[] args) {
        return args.length > 1 && args[1] instanceof Component killer
                && killer.getContents() instanceof TranslatableContents kind
                && kind.getKey().equals("entity.minecraft.ghast");
    }

    private static final String[] VOID_ROASTS = {
        "%s did what they could. That wasn't a lot.",
        "%s went looking for the bottom. There isn't one.",
        "%s and their items are gone. Like, gone gone.",
        "%s trusted a floor that did not exist."
    };

    private static final String[] DROWN_ROASTS = {
        "%s drank too much water.",
        "%s forgot that the air is at the top.",
        "%s tried to become a fish. Application denied.",
        "%s took staying hydrated way too seriously."
    };

    private static final String[] CRUSH_ROASTS = {
        "%s got crushed by their fans.",
        "%s really needed some personal space.",
        "%s tried to share a block with something solid.",
        "%s is now part of the wall."
    };

    private static final String[] FREEZE_ROASTS = {
        "%s forgot their jacket.",
        "%s thought powder snow was a shortcut.",
        "%s is now a limited edition ice pop.",
        "%s could have worn leather boots. Just saying."
    };

    private static final String[] KINETIC_ROASTS = {
        "%s made an entrance. And a crater. BANG!",
        "%s found the wall at full speed. BANG!",
        "%s forgot that elytra don't come with brakes.",
        "%s tested physics. Physics won."
    };

    private static final String[] FIRE_ROASTS = {
        "%s was too dehydrated.",
        "%s tried to swim in the spicy water.",
        "%s is well done. The only time today.",
        "%s forgot to stop, drop and roll."
    };

    private static boolean byFire(String key) {
        return key.startsWith("death.attack.lava")
                || key.startsWith("death.attack.inFire")
                || key.startsWith("death.attack.onFire")
                || key.startsWith("death.attack.hotFloor")
                || key.startsWith("death.attack.campfire");
    }

    private static final String[] BOOM_ROASTS = {
        "%s stood a little too close to the loud block.",
        "%s heard a hiss and decided to investigate.",
        "%s is now available in several pieces.",
        "%s lit the fuse and forgot the running part."
    };

    private static String roast(String name) {
        return String.format(ROASTS[ThreadLocalRandom.current().nextInt(ROASTS.length)], name);
    }

    static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!XenClient.why || !(screen instanceof DeathScreen) || client.player == null) return;

            Component line = Component.literal(roast(client.player.getName().getString()))
                    .withColor(0xB366FF);
            int textWidth = client.font.width(line);
            Screens.getWidgets(screen).add(new StringWidget(
                    (width - textWidth) / 2, height / 4 + 124, textWidth, 20, line, client.font));
        });

        ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> {
            if (!XenClient.why || overlay
                    || !(message.getContents() instanceof TranslatableContents text)
                    || !text.getKey().startsWith("death.")
                    || text.getArgs().length == 0) return message;

            Object victim = text.getArgs()[0];
            String name = victim instanceof Component component
                    ? component.getString() : String.valueOf(victim);
            if (text.getKey().startsWith("death.attack.genericKill")
                    || (text.getArgs().length > 1 && text.getArgs()[1] instanceof Component source
                        && source.getString().equals(name))) {
                return Component.literal(name + " was on Twitter for too long.");
            }
            if (bySkeleton(text.getArgs())) {
                int pick = ThreadLocalRandom.current().nextInt(SKELETON_ROASTS.length);
                return Component.literal(String.format(SKELETON_ROASTS[pick], name));
            }
            if (byZombie(text.getArgs())) {
                int pick = ThreadLocalRandom.current().nextInt(ZOMBIE_ROASTS.length);
                return Component.literal(String.format(ZOMBIE_ROASTS[pick], name));
            }
            if (bySpider(text.getArgs())) {
                int pick = ThreadLocalRandom.current().nextInt(SPIDER_ROASTS.length);
                return Component.literal(String.format(SPIDER_ROASTS[pick], name));
            }
            if (byGhast(text.getArgs())) {
                int pick = ThreadLocalRandom.current().nextInt(GHAST_ROASTS.length);
                return Component.literal(String.format(GHAST_ROASTS[pick], name));
            }
            if (text.getKey().startsWith("death.attack.outOfWorld")) {
                int pick = ThreadLocalRandom.current().nextInt(VOID_ROASTS.length);
                return Component.literal(String.format(VOID_ROASTS[pick], name));
            }
            if (text.getKey().startsWith("death.attack.drown")) {
                int pick = ThreadLocalRandom.current().nextInt(DROWN_ROASTS.length);
                return Component.literal(String.format(DROWN_ROASTS[pick], name));
            }
            if (text.getKey().startsWith("death.attack.inWall")
                    || text.getKey().startsWith("death.attack.cramming")) {
                int pick = ThreadLocalRandom.current().nextInt(CRUSH_ROASTS.length);
                return Component.literal(String.format(CRUSH_ROASTS[pick], name));
            }
            if (text.getKey().startsWith("death.attack.freeze")) {
                int pick = ThreadLocalRandom.current().nextInt(FREEZE_ROASTS.length);
                return Component.literal(String.format(FREEZE_ROASTS[pick], name));
            }
            if (text.getKey().startsWith("death.attack.flyIntoWall")) {
                int pick = ThreadLocalRandom.current().nextInt(KINETIC_ROASTS.length);
                return Component.literal(String.format(KINETIC_ROASTS[pick], name));
            }
            if (byFire(text.getKey())) {
                int pick = ThreadLocalRandom.current().nextInt(FIRE_ROASTS.length);
                return Component.literal(String.format(FIRE_ROASTS[pick], name));
            }
            if (text.getArgs().length > 1 && text.getArgs()[1] instanceof Component killer
                    && killer.getContents() instanceof TranslatableContents kind
                    && kind.getKey().equals("entity.minecraft.creeper")) {
                return Component.literal(name + " died before the suicide bomber did.");
            }
            if (text.getArgs().length > 1 && text.getArgs()[1] instanceof Component killer
                    && killer.getContents() instanceof TranslatableContents kind
                    && kind.getKey().equals("entity.minecraft.shulker")) {
                return Component.literal(name + " got high off that blue razz.");
            }
            if (text.getKey().startsWith("death.attack.explosion")) {
                int pick = ThreadLocalRandom.current().nextInt(BOOM_ROASTS.length);
                return Component.literal(String.format(BOOM_ROASTS[pick], name));
            }
            return Component.literal(roast(name));
        });
    }
}
