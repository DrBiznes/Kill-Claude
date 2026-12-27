package com.killclaude.rooms.content.sandbox;

import static com.killclaude.rooms.level.Site.box;

import com.killclaude.items.ItemModule;
import com.killclaude.items.tool.Tool;
import com.killclaude.items.tool.ToolServer;
import com.killclaude.rooms.hook.HookParts;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** What both Hookshot branches share: the tool on its stand by the first door, text in the air, and weights to hang up. */
final class HookBranch {
    private HookBranch() {}

    /** The Hookshot by the way in, for whoever has none. Taking it opens the door {@code hook_out}. */
    static void pedestal(Site site, Sculpt s) {
        s.fill(Sdf.cylinder(-3.5, 6.5, 1.8, 0, 0), s.look.dark);
        s.set(-4, 0, 6, s.look.light);
        s.set(-4, 1, 6, s.look.stand);
        s.set(-4, 2, 6, Sculpt.facing(Blocks.POLISHED_BLACKSTONE_BUTTON, Direction.NORTH).setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        site.onSetup.add(live -> {
            if (live.facts().has("progress", "hook")) {
                live.openDoor("hook_out");
                return;
            }
            live.label("hook", Component.translatable("item.killclaude.hookshot"), 0xFFFFFF, new Vec3(-3.5, 4.1, 6.5));
            live.show("hook", new ItemStack(ItemModule.HOOKSHOT.get()), new Vec3(-3.5, 3.1, 6.5));
        });
        site.interacts.add(new Site.Interact("hook", new BlockPos(-4, 2, 6), (live, player) -> take(live)));
        // Someone who joined late, or lost it.
        site.sensors.add(new Site.Sensor("hook_again", box(-6, 1, 20, 6, 5, 27), true, 1e9, HookBranch::take, null));
    }

    private static void take(LiveSite live) {
        for (ServerPlayer player : live.run.party()) ToolServer.grant(player, Tool.HOOKSHOT);
        if (!live.facts().mark("progress", "hook")) return;
        live.hide("hook");
        live.openDoor("hook_out");
        live.sound(new BlockPos(-4, 2, 6), SoundEvents.CHAIN_PLACE, 1.4f, 0.7f);
    }

    static void ready(ServerPlayer player) {
        ToolServer.grant(player, Tool.HOOKSHOT);
    }

    /** Text in the air (ROOM_KIT §4c). Its key is {@code killclaude.text.<site>.<id>}. */
    static void words(Site site, String id, double x, double y, double z) {
        site.sculpt.text((int) Math.floor(x), (int) Math.round(y - 1.75), (int) Math.floor(z), "killclaude.text." + site.id + "." + id);
    }

    /** By the way in: what somebody asked for, and what Claude made of it. */
    static void asked(Site site) {
        site.sculpt.chat(3, 1, 7, "killclaude.text." + site.id + ".lobby");
    }

    /** Fills a platform's inside down to the bottom, so that nobody gets under it. */
    static void solid(Sculpt s, Sdf hall, int x0, int z0, int x1, int z1, int bottom, int top) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if (hall.at(x + 0.5, top + 2.5, z + 0.5) <= 0) s.box(x, bottom, z, x, top, z, s.look.pier);
            }
        }
    }

    /** An anchor with a lump of red sand on top of it, on a chain. It crumbles {@code hold} ticks after somebody has hold of it. */
    static void crumbling(Site site, Sculpt s, int x, int y, int z, int hold, BiConsumer<LiveSite, Vec3> landed) {
        s.set(x, y, z, HookParts.crumbling(false));
        hang(site, s, x, y, z, 1, Blocks.CUT_RED_SANDSTONE.defaultBlockState(), hold, landed);
    }

    /** A sack that only comes down when the level drops it. */
    static void sack(Site site, Sculpt s, int x, int y, int z) {
        s.set(x, y, z, Blocks.WHITE_TERRACOTTA);
        hang(site, s, x, y, z, 1, Blocks.WHITE_TERRACOTTA.defaultBlockState(), 0, null);
    }

    private static void hang(Site site, Sculpt s, int x, int y, int z, int half, BlockState look, int hold, BiConsumer<LiveSite, Vec3> landed) {
        List<BlockPos> with = new ArrayList<>();
        for (int dx = -half; dx <= half; dx++) {
            for (int dz = -half; dz <= half; dz++) {
                for (int up = 1; up <= 2; up++) {
                    // Rounded off at the top.
                    if (up == 2 && dx != 0 && dz != 0) continue;
                    with.add(new BlockPos(x + dx, y + up, z + dz));
                    s.set(x + dx, y + up, z + dz, look);
                }
            }
        }
        for (int up = y + 3; up < y + 40 && s.v.isOpen(x, up, z); up++) s.set(x, up, z, Blocks.CHAIN);
        site.weights.add(new Site.Weight(new BlockPos(x, y, z), with, hold, hold > 0 ? 90 : 130, landed));
    }

    /** A dark round mark on the floor where something will land. */
    static void mark(Sculpt s, int x, int feet, int z) {
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 2.3, feet - 1, feet - 1).cut(Sdf.cylinder(x + 0.5, z + 0.5, 1.4, feet - 1, feet - 1)), s.look.dark);
    }

    static void mouths(Sculpt s, int[][] at) {
        for (int[] m : at) Halls.mouth(s, 0, m[0], m[1], m[2] == 0 ? Direction.SOUTH : Direction.NORTH);
    }
}
