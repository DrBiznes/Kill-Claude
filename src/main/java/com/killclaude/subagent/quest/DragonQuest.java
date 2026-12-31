package com.killclaude.subagent.quest;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.subagent.SubagentKind;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * docs/SUBAGENTS.md §4: carry a flame from the cocoa hut's stove to four beacons. The wind comes from the north in gusts: in the open a
 * gust has the flame out in a few seconds, and behind a wall or under a roof it grows again. The flame rides beside whoever has it, it
 * shrinks and leans when the wind has it, and a line over the hotbar says which it is.
 */
final class DragonQuest implements Quest {
    /** A lull and then a gust, in ticks. The wind is announced this long before it comes. */
    private static final int LULL = 110, GUST = 60, WARNS = 25;
    private static final double FULL = 100, IN_GUST = 2, IN_LULL = 0.15, GROWS = 1;
    /** How far upwind a wall keeps the wind off, and how far overhead a roof does. */
    private static final double LEE = 7, ROOF = 6;
    /** How near a fire has to be walked up to, and the ticks after the flame went out before it can be had again. */
    private static final double NEAR = 2.4;
    private static final int PAUSE = 40;
    private static final String FLAME = "kc_dragon_flame";

    @Override
    public SubagentKind kind() {
        return SubagentKind.DRAGON;
    }

    @Override
    public String world() {
        return "cold_storage";
    }

    @Override
    public boolean ready() {
        return true;
    }

    @Override
    public Set<Block> clicks() {
        return Set.of(Blocks.CAMPFIRE);
    }

    @Override
    public QuestRun start(QuestContext context) {
        return new Played(context);
    }

    private static final class Played implements QuestRun {
        private final QuestContext context;
        private final LiveSite live;
        private final Site.Quest spot;
        /** Which of the marks burn: the stove always, and the beacons once lit. */
        private final boolean[] burns;
        private @Nullable UUID carrier;
        private @Nullable Entity flame;
        private double strength;
        private int clock, outAt = -PAUSE;
        /** Whether it has been taken at all, and whether it ever went out. */
        private boolean taken, wentOut, over;

        Played(QuestContext context) {
            this.context = context;
            this.live = context.live();
            this.spot = context.spot();
            this.burns = new boolean[spot.marks().size()];
            burns[0] = true;
        }

        @Override
        public void put() {
            for (int i = 0; i < spot.marks().size(); i++) {
                int number = i;
                live.set(spot.marks().get(i), fire(burns[i]));
                live.onClick(spot.marks().get(i), player -> touched(player, number));
            }
        }

        private static BlockState fire(boolean lit) {
            // Its smoke stands high over the roofs: what is lit can be counted from anywhere.
            return Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, lit).setValue(CampfireBlock.SIGNAL_FIRE, lit);
        }

        private Vec3 at(int mark) {
            return live.site.world(Vec3.atBottomCenterOf(spot.marks().get(mark)));
        }

        /** A click on a fire: take the flame from one that burns, or light one that does not. */
        private void touched(ServerPlayer player, int number) {
            if (over || player.isSpectator()) return;
            if (player.getUUID().equals(carrier)) {
                if (!burns[number]) light(player, number);
            } else if (carrier != null) {
                player.displayClientMessage(Component.translatable("killclaude.quest.dragon.taken"), true);
            } else if (burns[number]) {
                take(player);
            } else {
                player.displayClientMessage(Component.translatable("killclaude.quest.dragon.cold"), true);
            }
        }

        private void take(ServerPlayer player) {
            carrier = player.getUUID();
            strength = FULL;
            clock = 0;
            taken = true;
            sound(player.position(), SoundEvents.FLINTANDSTEEL_USE, 1, 1);
            sound(player.position(), SoundEvents.FIRECHARGE_USE, 0.6f, 1.3f);
            flame(player, false);
        }

        private void light(ServerPlayer player, int number) {
            burns[number] = true;
            live.set(spot.marks().get(number), fire(true));
            Vec3 at = at(number).add(0, 0.6, 0);
            live.level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 40, 0.25, 0.3, 0.25, 0.04);
            live.level.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 8, 0.2, 0.2, 0.2, 0);
            sound(at, SoundEvents.FIRECHARGE_USE, 1.2f, 0.9f);
            strength = FULL;
            int lit = 0;
            for (int i = 1; i < burns.length; i++) if (burns[i]) lit++;
            if (lit < burns.length - 1) {
                context.say(Component.translatable("killclaude.quest.dragon.lit", lit, burns.length - 1));
                player.displayClientMessage(Component.translatable("killclaude.quest.dragon.lit", lit, burns.length - 1), true);
                return;
            }
            over = true;
            drop();
            context.done(player, !wentOut);
        }

        @Override
        public void tick(List<ServerPlayer> here) {
            if (over) return;
            clock++;
            ServerPlayer player = null;
            for (ServerPlayer one : here) if (one.getUUID().equals(carrier)) player = one;
            if (carrier == null) {
                if (taken && clock - outAt >= PAUSE) again(here);
                return;
            }
            if (player == null || !player.isAlive()) {
                // Gone into a branch, out of the run, or down.
                out(null);
                return;
            }
            if (player.isInWater()) {
                out(player);
                return;
            }
            int phase = clock % (LULL + GUST);
            boolean gust = phase >= LULL;
            boolean sheltered = sheltered(player);
            if (phase == LULL - WARNS) sound(player.position().add(0, 1, -6), SoundEvents.ELYTRA_FLYING, 0.5f, 1.4f);
            if (phase == LULL) sound(player.position().add(0, 1, -5), SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 1.2f, 0.7f);
            strength = sheltered ? Math.min(FULL, strength + GROWS) : strength - (gust ? IN_GUST : IN_LULL);
            for (int i = 1; i < spot.marks().size(); i++) {
                if (!burns[i] && near(player, i)) {
                    light(player, i);
                    if (over) return;
                }
            }
            if (strength <= 0) {
                out(player);
                return;
            }
            flame(player, gust && !sheltered);
            wind(player, gust, sheltered);
            if (clock % 4 == 0) bar(player, gust, sheltered, phase);
        }

        private boolean near(ServerPlayer player, int mark) {
            Vec3 at = at(mark);
            return Math.hypot(player.getX() - at.x, player.getZ() - at.z) < NEAR && Math.abs(player.getY() - at.y) < 3;
        }

        /** Out once: whoever walks up to a fire that burns has it again. */
        private void again(List<ServerPlayer> here) {
            for (ServerPlayer one : here) {
                for (int i = 0; i < spot.marks().size(); i++) {
                    if (burns[i] && near(one, i)) {
                        take(one);
                        return;
                    }
                }
            }
        }

        /** A wall upwind at chest height, or a roof overhead. */
        private boolean sheltered(ServerPlayer player) {
            Vec3 chest = player.position().add(0, 1.2, 0);
            return hits(player, chest, chest.add(0, 0, -LEE)) || hits(player, chest.add(0, 0.6, 0), chest.add(0, ROOF, 0));
        }

        private boolean hits(ServerPlayer player, Vec3 from, Vec3 to) {
            return live.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.BLOCK;
        }

        /** Beside the right hand and a little ahead, so that it is in sight from behind and through one's own eyes. */
        private static Vec3 beside(ServerPlayer player) {
            Vec3 ahead = Vec3.directionFromRotation(0, player.getYRot());
            Vec3 right = new Vec3(-ahead.z, 0, ahead.x);
            return player.position().add(ahead.scale(0.8)).add(right.scale(0.55)).add(0, 1.15, 0);
        }

        private void flame(ServerPlayer player, boolean blown) {
            Vec3 at = beside(player);
            float size = (float) (0.2 + 0.35 * strength / FULL);
            if (flame == null || flame.isRemoved()) flame = live.spawnDisplay(picture(), FLAME, at.subtract(Vec3.atLowerCornerOf(live.site.origin)));
            if (flame == null) return;
            flame.teleportTo(at.x, at.y, at.z);
            if (clock % 3 == 0) shape(flame, size, blown);
            int sparks = 1 + (int) (strength / 34);
            live.level.sendParticles(ParticleTypes.SMALL_FLAME, at.x, at.y, at.z, sparks, size * 0.2, size * 0.2, size * 0.2, 0.004);
            // Torn off and carried downwind.
            if (blown) {
                for (int i = 0; i < 3; i++) live.level.sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.1 * i, at.z, 0, 0, 0.1, 1, 0.22);
                live.level.sendParticles(ParticleTypes.SMOKE, at.x, at.y + 0.2, at.z, 0, 0, 0.2, 1, 0.2);
                if (clock % 6 == 0) sound(at, SoundEvents.FIRE_EXTINGUISH, 0.25f, 1.6f);
            } else if (clock % 30 == 0) sound(at, SoundEvents.FIRE_AMBIENT, 0.8f, 1.2f);
        }

        private CompoundTag picture() {
            CompoundTag tag = new CompoundTag();
            tag.putString("id", "minecraft:block_display");
            tag.put("block_state", NbtUtils.writeBlockState(Blocks.FIRE.defaultBlockState()));
            CompoundTag light = new CompoundTag();
            light.putInt("sky", 15);
            light.putInt("block", 15);
            tag.put("brightness", light);
            tag.putInt("teleport_duration", 2);
            return tag;
        }

        /** Its size, and leaning south when the wind has it. */
        private static void shape(Entity flame, float size, boolean blown) {
            CompoundTag tag = flame.saveWithoutId(new CompoundTag());
            CompoundTag shape = new CompoundTag();
            float lean = blown ? 0.5f : 0;
            shape.put("translation", LiveSite.floats(-size / 2, -size / 3, -size / 2));
            shape.put("scale", LiveSite.floats(size, size * (blown ? 0.7f : 1), size));
            shape.put("left_rotation", LiveSite.floats((float) Math.sin(lean), 0, 0, (float) Math.cos(lean)));
            shape.put("right_rotation", LiveSite.floats(0, 0, 0, 1));
            tag.put("transformation", shape);
            flame.load(tag);
        }

        /** Snow that drives from the north past whoever carries it, thick in a gust. Behind a wall it goes over their head. */
        private void wind(ServerPlayer player, boolean gust, boolean sheltered) {
            var random = player.getRandom();
            for (int i = 0; i < (gust ? 8 : 1); i++) {
                double x = player.getX() + random.nextDouble() * 12 - 6, z = player.getZ() - 3 - random.nextDouble() * 6;
                double y = player.getY() + (sheltered ? 3.5 : 0.3) + random.nextDouble() * 2.5;
                live.level.sendParticles(player, ParticleTypes.SNOWFLAKE, false, x, y, z, 0, 0, 0, 1, gust ? 0.7 : 0.15);
            }
        }

        private void bar(ServerPlayer player, boolean gust, boolean sheltered, int phase) {
            int full = (int) Math.ceil(strength / 10);
            String how = sheltered ? "sheltered" : gust ? "wind" : phase >= LULL - WARNS ? "coming" : "lull";
            ChatFormatting color = sheltered ? ChatFormatting.GREEN : gust ? ChatFormatting.RED : phase >= LULL - WARNS ? ChatFormatting.YELLOW : ChatFormatting.GOLD;
            player.displayClientMessage(Component.translatable("killclaude.quest.dragon.bar." + how, "▮".repeat(full) + "▯".repeat(10 - full)).withStyle(color), true);
        }

        private void out(@Nullable ServerPlayer player) {
            wentOut = true;
            outAt = clock;
            if (player != null) {
                Vec3 at = beside(player);
                live.level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 12, 0.1, 0.1, 0.1, 0.02);
                sound(at, SoundEvents.FIRE_EXTINGUISH, 1, 0.9f);
                player.displayClientMessage(Component.translatable("killclaude.quest.dragon.out").withStyle(ChatFormatting.RED), true);
            }
            context.say(Component.translatable("killclaude.quest.dragon.gone"));
            drop();
        }

        private void drop() {
            carrier = null;
            if (flame != null) flame.discard();
            flame = null;
        }

        private void sound(Vec3 at, net.minecraft.sounds.SoundEvent sound, float volume, float pitch) {
            live.level.playSound(null, BlockPos.containing(at), sound, SoundSource.BLOCKS, volume, pitch);
        }

        @Override
        public void close() {
            over = true;
            drop();
            List<BlockPos> marks = new ArrayList<>(spot.marks());
            marks.forEach(mark -> live.onClick(mark, null));
        }
    }
}
