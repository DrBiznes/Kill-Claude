package com.killclaude.rooms.content.onboarding.hidden.line_of_sight;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.items.ItemModule;
import com.killclaude.items.tool.Tool;
import com.killclaude.physics.KinematicMover;
import com.killclaude.rooms.content.onboarding.hidden.moving_parts.MovingParts;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.Site.SupplyKind;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Looks;
import com.killclaude.rooms.style.Onb;
import com.killclaude.rooms.style.Props;
import com.killclaude.rooms.style.Space;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Line of Sight, the idea wing (FIRST_PLAYABLE §3): find the Hookshot, cross one gap with it, swing from
 * anchor to anchor, hook a platform that moves, then free the Stargazer on a floor that falls away and leave by the ceiling. It
 * looks like an observatory cut into a cliff (STORY §5e): the lesson was looking up.
 */
public final class LineOfSight {
    private LineOfSight() {}

    public static Site build() {
        Site site = new Site("line_of_sight", new BlockPos(1024, 112, 1152), 0x51647L);
        site.mapInside = true;
        Sculpt s = site.sculpt;
        s.look = Looks.OBSERVATORY;
        Halls.lobby(site, s, 0, 0, 1, Direction.SOUTH, "killclaude.sign.line_of_sight");
        site.hints(site.id)
                .step("hook", live -> !live.facts().has("progress", "hook"))
                // It opens the door to the boss. Whoever starts at the boss for practice is past it.
                .step("moving", live -> !live.isCleared("moving") && !live.isCleared("exam") && !live.fighting("exam"))
                .step("boss", live -> !live.isCleared("exam"))
                .step("wool", live -> true);
        gap(site, s);
        swing(site, s);
        moving(site, s);
        exam(site, s);
        Halls.corridor(s, 0, 9, 0, 19, 1);
        Halls.corridor(s, 0, 57, 0, 69, 1);
        Halls.corridor(s, 0, 117, 0, 129, 9);
        Halls.corridor(s, 0, 177, 0, 192, 9);
        Halls.corridor(s, 0, 232, 0, 247, 23);
        s.depth = 0.7f;
        Halls.woolRoom(site, s, "line_of_sight", 0, 256, 23, Direction.NORTH);
        Halls.gate(site, s, "hook_out", 0, 1, 14, Direction.SOUTH, true);
        // Shut until the fight on the landing before it is won: nobody swings past that into the boss.
        Halls.gate(site, s, "exam_in", 0, 9, 184, Direction.SOUTH, true);
        Halls.gate(site, s, "exam_out", 0, 23, 240, Direction.SOUTH, true);
        for (int[] m : new int[][] {{1, 18, 0}, {1, 58, 1}, {1, 68, 0}, {9, 118, 1}, {9, 128, 0}, {9, 178, 1}}) Halls.mouth(s, 0, m[0], m[1], m[2] == 0 ? Direction.SOUTH : Direction.NORTH);
        pedestal(site, s);
        site.camera("lobby", -6, 5, -4, 2, 2, 8).camera("gap", -3, 6, 20, 1, 3, 50).camera("swing", 11, 8, 72, -3, 9, 100).camera("moving", -13, 14, 131, 3, 11, 158)
                .camera("exam", -15, 17, 199, 5, 12, 222).camera("exam_up", 3, 11, 193, 0, 25, 224).camera("door", 0, 3, 64, 0, 5, 100).camera("wool", 6, 27, 248, -2, 24, 258);
        return site;
    }

    /** The Hookshot on a stand before the first door. Taking it gives everyone one, and opens the door. */
    private static void pedestal(Site site, Sculpt s) {
        s.fill(Sdf.cylinder(-3.5, 6.5, 1.8, 0, 0), s.look.dark);
        s.set(-4, 0, 6, s.look.light);
        s.set(-4, 1, 6, s.look.stand);
        s.set(-4, 2, 6, Sculpt.facing(Blocks.POLISHED_BLACKSTONE_BUTTON, Direction.NORTH).setValue(
                net.minecraft.world.level.block.state.properties.BlockStateProperties.ATTACH_FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        site.labels.put("hook", new Vec3(-3.5, 4.1, 6.5));
        site.onSetup.add(live -> {
            if (live.facts().has("progress", "hook")) {
                live.openDoor("hook_out");
                return;
            }
            live.label("hook", Component.translatable("item.killclaude.hookshot"), 0xFFFFFF);
            live.show("hook", new ItemStack(ItemModule.HOOKSHOT.get()), new Vec3(-3.5, 3.1, 6.5));
        });
        site.interacts.add(new Site.Interact("hook", new BlockPos(-4, 2, 6), (live, player) -> take(live)));
        site.lendTool(Tool.HOOKSHOT, "hook");
    }

    private static void take(LiveSite live) {
        if (!live.facts().mark("progress", "hook")) return;
        live.hide("hook");
        live.openDoor("hook_out");
        live.sound(new BlockPos(-4, 2, 6), SoundEvents.CHAIN_PLACE, 1.4f, 0.7f);
        live.run.say(Component.translatable("killclaude.run.say.hookshot", Component.keybind("key.use")));
    }

    private static void gap(Site site, Sculpt s) {
        s.depth = 0.12f;
        Sdf hall = Sdf.slabRound(-13, -24, 18, 13, 20, 58, 2);
        Space.build(s, hall, Space.barrel(-13, 13, 12, 8.5, true), 1, Space.Bays.STRAIGHT);
        Props.cloud(s, hall, -24);
        Halls.platform(s, hall, Sdf.box(-20, 0, 16, 20, 0, 28), 1);
        Halls.platform(s, hall, Sdf.box(-20, 0, 46, 20, 0, 60), 1);
        // Three lower than both sides: you can jump down to it, but only the Hookshot gets you on.
        Halls.platform(s, hall, Sdf.slabRound(7, -3, 34, 20, -3, 40, 2), -2);
        Halls.anchor(s, 0, 7, 49);
        Halls.anchor(s, 0, 7, 25);
        Halls.anchor(s, 10, 6, 37);
        site.hook("gap", Site.mid(0, 1, 28), new BlockPos(0, 1, 47), new BlockPos(0, 7, 49));
        site.hook("gap_back", Site.mid(0, 1, 46), new BlockPos(0, 1, 27), new BlockPos(0, 7, 25));
        site.hook("gap_side", Site.mid(3, 1, 27), new BlockPos(10, -2, 36), new BlockPos(10, 6, 37));
        site.hook("gap_side_on", Site.mid(8, -2, 38), new BlockPos(0, 1, 47), new BlockPos(0, 7, 49));
        site.supply("gap", 12, -2, 37, Direction.WEST, SupplyKind.MONEY);
        s.text(4, 1, 24, "killclaude.sign.hook_gap", 4, "key.use");
        Props.telescope(s, -9, 1, 22, Direction.SOUTH);
        Props.renovation(s, -12, 1, 57, Direction.NORTH, "killclaude.sign.order_sight");
        Props.telescope(s, 9, 1, 54, Direction.EAST);
        Props.bench(s, 8, 1, 20, Direction.SOUTH, 3);
        site.pits.add(box(-20, -30, 14, 20, -4, 62));
    }

    private static void swing(Site site, Sculpt s) {
        s.depth = 0.3f;
        Sdf hall = Sdf.slabRound(-16, -24, 68, 16, 29, 118, 2);
        Space.build(s, hall, Space.barrel(-16, 16, 20, 9.5, true), 1, Space.Bays.STRAIGHT);
        Props.cloud(s, hall, -24);
        Halls.platform(s, hall, Sdf.box(-20, 0, 66, 20, 0, 77), 1);
        Halls.platform(s, hall, Sdf.box(-20, 8, 106, 20, 8, 120), 9);
        Halls.platform(s, hall, Sdf.slabRound(-20, 4, 92, -7, 4, 102, 2), 5);
        Halls.anchor(s, -4, 11, 87);
        Halls.anchor(s, 7, 14, 97);
        Halls.anchor(s, 0, 16, 109);
        Halls.anchor(s, -11, 11, 95);
        site.hook("swing", Site.mid(0, 1, 77), new BlockPos(0, 9, 108), new BlockPos(-4, 11, 87), new BlockPos(7, 14, 97), new BlockPos(0, 16, 109));
        site.hook("island", Site.mid(-5, 1, 76), new BlockPos(-10, 5, 94), new BlockPos(-11, 11, 95));
        site.hook("island_on", Site.mid(-8, 5, 97), new BlockPos(0, 9, 108), new BlockPos(0, 16, 109));
        site.supply("swing", -14, 5, 96, Direction.EAST, SupplyKind.MONEY);
        s.text(4, 1, 73, "killclaude.sign.hook_swing", 4);
        MovingParts.column(s, 12, 86, -24, -3);
        MovingParts.column(s, -13, 104, -24, 7);
        Props.telescope(s, -10, 1, 72, Direction.SOUTH);
        Props.armillary(s, 10.5, 13.5, 114.5, 3);
        s.fill(Sdf.cone(10.5, 114.5, 1.6, 0.8, 9, 10), Mix.of(Blocks.STRIPPED_DARK_OAK_WOOD));
        site.pits.add(box(-22, -30, 64, 22, -3, 122));
        Onb.drips(s, -14, 1, 70, 14, 24, 116, 0.015);
    }

    private static void moving(Site site, Sculpt s) {
        s.depth = 0.48f;
        Sdf hall = Sdf.slabRound(-19, -18, 128, 19, 31, 178, 2);
        Space.build(s, hall, Space.barrel(-19, 19, 21, 10.5, true), 9, Space.Bays.STRAIGHT);
        Props.cloud(s, hall, -18);
        Halls.platform(s, hall, Sdf.box(-24, 8, 126, 24, 8, 137), 9);
        Halls.platform(s, hall, Sdf.box(-24, 8, 163, 24, 8, 180), 9);
        // A deck with a mast: the anchor on it goes where the deck goes. Wide, because who lets go early meets the mast
        // and slides off to its side.
        int x0 = -12, z0 = 148;
        for (int x = x0 - 1; x <= x0 + 5; x++) for (int z = z0; z <= z0 + 4; z++) {
            s.set(x, 8, z, x == x0 - 1 || x == x0 + 5 || z == z0 || z == z0 + 4 ? s.look.deckRim.at(x, 8, z, s.seed, s.depth) : s.look.deck.at(x, 8, z, s.seed, s.depth));
        }
        for (int y = 9; y <= 13; y++) s.set(x0 + 2, y, z0 + 2, y == 12 ? s.look.light : s.look.shaft);
        s.set(x0 + 2, 14, z0 + 2, Halls.anchorBlock());
        site.body(new Site.Body("mast", new BlockPos(x0 - 1, 8, z0), new BlockPos(x0 + 5, 14, z0 + 4), 100,
                KinematicMover.shuttle(new Vec3(0.2, 0, 0), new Vec3(19.8, 0, 0), 2.6, 2.8), null, null));
        Halls.anchor(s, 0, 16, 167);
        site.hook("mast", Site.mid(-4, 9, 137), new BlockPos(-10, 9, 148), new BlockPos(-10, 14, 150));
        site.hook("mast_on", Site.mid(-8, 9, 152), new BlockPos(0, 9, 166), new BlockPos(0, 16, 167));
        site.supply("moving", 15, 9, 170, Direction.WEST, SupplyKind.MONEY);
        site.fights.add(new Site.Fight("moving", box(-17, 9, 164, 17, 13, 176), List.of(), List.of("exam_in"), List.of(ground(-11, 9, 172), ground(10, 9, 174), air(-9, 17, 152), air(10, 18, 156)), 9, 2,
                false, null, null));
        Props.telescope(s, 12, 9, 132, Direction.EAST);
        Onb.planter(s, -16, 9, 131, -13, 134);
        site.pits.add(box(-24, -24, 124, 24, 4, 182));
    }

    private static void exam(Site site, Sculpt s) {
        s.depth = 0.65f;
        Sdf hall = Sdf.cylinder(0.5, 212.5, 22, -14, 38);
        Space.build(s, hall, Space.dome(0.5, 212.5, 22, 28, 10.5), 9, Space.Bays.round(0.5, 212.5, 16));
        Props.cloud(s, hall, -14);
        Halls.platform(s, hall, Sdf.box(-24, 8, 188, 24, 8, 197), 9);
        Halls.platform(s, hall, Sdf.box(-24, 22, 226, 24, 22, 238), 23);
        StargazerArena.build(site, s);
        site.supply("exam", 9, 23, 230, Direction.WEST);
        s.chat(4, 9, 190, "killclaude.sign.hook_exam");
        site.pits.add(box(-24, -20, 186, 24, 3, 238));
    }
}
