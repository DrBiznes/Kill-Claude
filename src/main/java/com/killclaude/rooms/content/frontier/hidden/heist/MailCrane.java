package com.killclaude.rooms.content.frontier.hidden.heist;

import com.killclaude.enemy.boss.MailSack;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Onb;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The mail crane on The Heist's tender, the quiet car before The Mail Hook: the boss's one idea, met where nothing hurts
 * (james, playtest b6: "we didn't see the mail sacks or know what we were picking up or the hook mechanic at all").
 *
 * <p>A sack hangs on a post. Walk up to it and it is over your head. A small crane beside a white square comes down every four
 * seconds on whatever stands there. With a sack, it takes the sack, and the door to the mail van opens. Without one it closes on
 * you, lets go and says so. The crane is made of pictures of blocks, and it goes on working after the door is open.
 */
public final class MailCrane {
    private MailCrane() {}

    static final int POST_X = 3, POST_Z = 141, AT_Z = 146, EVERY = 80, WARNS = 30, STEP = 2;
    static final double TAKES = 1.9, REACH = 1.7;
    private static final String TAG = "kc_show_mail_crane", DOOR = "crane";
    /** Sacks the crane has taken since the game started: a robot asks. */
    public static int taken;
    private static final Map<LiveSite, Crane> CRANES = new java.util.WeakHashMap<>();

    private static final class Crane {
        final Map<UUID, Entity> worn = new HashMap<>();
        Entity hangs, claw, inClaw;
        int sackIn;
        boolean built, over;
    }

    static void build(Site site, Sculpt s, int floor) {
        // The square the crane comes down on, its mast at the car's edge, and the post the sack hangs on.
        s.box(-1, floor - 1, AT_Z - 1, 1, floor - 1, AT_Z + 1, Blocks.WHITE_CONCRETE);
        s.set(0, floor - 1, AT_Z, Blocks.SEA_LANTERN);
        s.box(POST_X, floor, POST_Z, POST_X, floor + 1, POST_Z, Blocks.DARK_OAK_FENCE);
        s.text(0, floor + 3, AT_Z - 3, "killclaude.text.heist.crane");
        site.door(DOOR, -2, floor, 152, 2, floor + 3, 152, Onb.DOOR, true);
        site.onSetup.add(live -> {
            Crane crane = new Crane();
            CRANES.put(live, crane);
            if (live.facts().has("crane", "fed")) live.openDoor(DOOR);
            live.after(STEP, () -> tick(live, crane, floor, 0));
        });
    }

    /** The boss is here: nobody carries a lesson's sack into the fight, and the crane stops. */
    static void end(LiveSite live) {
        Crane crane = CRANES.get(live);
        if (crane == null) return;
        crane.over = true;
        clear(live, crane);
    }

    private static void clear(LiveSite live, Crane crane) {
        crane.worn.values().forEach(Entity::discard);
        crane.worn.clear();
        live.hide("mail_crane");
        live.hide("mail_crane_sack");
        crane.hangs = crane.claw = crane.inClaw = null;
        crane.built = false;
    }

    private static void tick(LiveSite live, Crane crane, int floor, int ticks) {
        if (crane.over) return;
        live.after(STEP, () -> tick(live, crane, floor, ticks + STEP));
        Vec3 origin = Vec3.atLowerCornerOf(live.site.origin), square = new Vec3(0.5, floor, AT_Z + 0.5), post = new Vec3(POST_X + 0.5, floor, POST_Z + 0.5);
        var near = live.playersHere().stream().filter(player -> !player.isSpectator() && Math.abs(player.getZ() - origin.z - AT_Z) < 40).toList();
        if (near.isEmpty()) {
            if (crane.built) clear(live, crane);
            return;
        }
        if (!crane.built) {
            crane.built = true;
            part(live, Blocks.IRON_BLOCK, new Vec3(-2.5, floor, AT_Z + 0.5), 0.5f, 6, 0.5f);
            part(live, Blocks.IRON_BLOCK, new Vec3(-1, floor + 5.5, AT_Z + 0.5), 3.5f, 0.4f, 0.4f);
            crane.claw = part(live, Blocks.LIGHT_GRAY_CONCRETE, square.add(0, 3.6, 0), 1.6f, 0.5f, 1.6f);
            live.label("mail_crane", Component.translatable("killclaude.text.heist.crane.claw"), 0xD8D8D8, square.add(0, 6.3, 0));
        }
        // The sack on its post, back three seconds after somebody took it.
        if (crane.hangs == null && --crane.sackIn <= 0) {
            crane.hangs = MailSack.hang(live.level, live.site.world(post.add(-0.8, 2.1, 0)), "idle", "kc_show_mail_crane_sack");
            live.label("mail_crane_sack", Component.translatable("killclaude.boss.mail_hook.sack"), MailSack.GOLD, post.add(0, 3.6, 0));
        }
        crane.worn.keySet().removeIf(id -> {
            boolean gone = near.stream().noneMatch(player -> player.getUUID().equals(id));
            if (gone) crane.worn.get(id).discard();
            return gone;
        });
        for (ServerPlayer player : near) {
            if (crane.hangs == null || crane.worn.containsKey(player.getUUID()) || player.position().subtract(origin).subtract(post).horizontalDistance() > TAKES) continue;
            live.hide("mail_crane_sack");
            crane.hangs = null;
            crane.sackIn = 60 / STEP;
            Entity sack = MailSack.over(player);
            if (sack != null) crane.worn.put(player.getUUID(), sack);
            player.displayClientMessage(Component.translatable("killclaude.text.heist.crane.carry"), true);
            live.sound(BlockPos.containing(post), SoundEvents.BUNDLE_INSERT, 1.5f, 1f);
            break;
        }
        // The crane: a ring of light on the square, down, shut, up again.
        int phase = ticks % EVERY;
        Vec3 at = live.site.world(square);
        if (phase < WARNS && phase % 4 == 0) for (int i = 0; i < 16; i++) {
            double turn = Math.PI * 2 * i / 16;
            live.level.sendParticles(ParticleTypes.END_ROD, at.x + Math.cos(turn) * 1.5, at.y + 0.1, at.z + Math.sin(turn) * 1.5, 1, 0, 0, 0, 0);
        }
        if (phase == 0) live.sound(BlockPos.containing(square), SoundEvents.CHAIN_PLACE, 1.5f, 0.6f);
        if (phase == WARNS) move(crane.claw, at.add(0, 2.1, 0));
        if (phase == WARNS + 8) shut(live, crane, near, origin, square);
        if (phase == WARNS + 20) {
            move(crane.claw, at.add(0, 3.6, 0));
            move(crane.inClaw, at.add(0, 3.7 - MailSack.LOOP, 0));
        }
        if (phase == EVERY - STEP && crane.inClaw != null) {
            crane.inClaw.discard();
            crane.inClaw = null;
        }
    }

    private static void shut(LiveSite live, Crane crane, java.util.List<ServerPlayer> near, Vec3 origin, Vec3 square) {
        live.sound(BlockPos.containing(square), SoundEvents.CHAIN_HIT, 1.5f, 0.7f);
        ServerPlayer caught = near.stream().filter(player -> player.position().subtract(origin).subtract(square).horizontalDistance() <= REACH)
                .min(java.util.Comparator.comparing((ServerPlayer player) -> !crane.worn.containsKey(player.getUUID()))).orElse(null);
        if (caught == null) return;
        Entity sack = crane.worn.remove(caught.getUUID());
        if (sack == null) {
            caught.displayClientMessage(Component.translatable("killclaude.text.heist.crane.empty"), true);
            return;
        }
        sack.discard();
        taken++;
        crane.inClaw = MailSack.hang(live.level, live.site.world(square.add(0, 2.2, 0)), "held", TAG);
        live.sound(BlockPos.containing(square), SoundEvents.BUNDLE_INSERT, 2f, 0.6f);
        for (ServerPlayer player : near) player.displayClientMessage(Component.translatable("killclaude.text.heist.crane.fed"), true);
        if (live.facts().has("crane", "fed")) return;
        live.facts().mark("crane", "fed");
        live.openDoor(DOOR);
        live.run.say(Component.translatable("killclaude.text.heist.crane.why"));
    }

    private static void move(Entity part, Vec3 to) {
        if (part == null) return;
        part.setPos(to);
        part.hasImpulse = true;
    }

    private static Entity part(LiveSite live, Block block, Vec3 foot, float wide, float tall, float deep) {
        CompoundTag tag = new CompoundTag(), shape = new CompoundTag();
        tag.putString("id", "minecraft:block_display");
        tag.put("block_state", NbtUtils.writeBlockState(block.defaultBlockState()));
        shape.put("translation", LiveSite.floats(-wide / 2, 0, -deep / 2));
        shape.put("left_rotation", LiveSite.floats(0, 0, 0, 1));
        shape.put("right_rotation", LiveSite.floats(0, 0, 0, 1));
        shape.put("scale", LiveSite.floats(wide, tall, deep));
        tag.put("transformation", shape);
        tag.putInt("teleport_duration", 8);
        return live.spawnDisplay(tag, TAG, foot);
    }
}
