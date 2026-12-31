package com.killclaude.subagent.quest;

import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.subagent.SubagentKind;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * docs/SUBAGENTS.md §4: climb the whaler's rigging and raise a rod on each of its three masts. Whoever falls is set back on the last
 * boards they stood on, unhurt, and only the flourish is gone. Whoever raises a rod floats down.
 */
final class StormQuest implements Quest {
    /** A drop of more than this out of the rigging is a fall, and how far above the deck the rigging begins. */
    private static final double FALL = 4, RIGGING = 3;
    private static final int FLOATS = 240;

    @Override
    public SubagentKind kind() {
        return SubagentKind.STORM;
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
        return Set.of(Blocks.WAXED_CHISELED_COPPER);
    }

    @Override
    public QuestRun start(QuestContext context) {
        return new Played(context);
    }

    /** The last boards somebody stood on, and how high they have been since something held them. */
    private static final class Climber {
        @Nullable Vec3 boards;
        double peak;
    }

    private static final class Played implements QuestRun {
        private final QuestContext context;
        private final LiveSite live;
        private final Site.Quest spot;
        private final boolean[] raised;
        private final Map<UUID, Climber> climbers = new HashMap<>();
        private int clock;
        private boolean fell, over;

        Played(QuestContext context) {
            this.context = context;
            this.live = context.live();
            this.spot = context.spot();
            this.raised = new boolean[spot.marks().size()];
        }

        @Override
        public void put() {
            for (int i = 0; i < spot.marks().size(); i++) {
                int number = i;
                live.onClick(spot.marks().get(i), player -> raise(player, number));
            }
        }

        private void raise(ServerPlayer player, int number) {
            if (over || player.isSpectator()) return;
            if (raised[number]) {
                player.displayClientMessage(Component.translatable("killclaude.quest.storm.up"), true);
                return;
            }
            raised[number] = true;
            BlockPos rod = spot.marks().get(number).above();
            live.set(rod, Blocks.LIGHTNING_ROD.defaultBlockState());
            strike(rod);
            // Down the easy way. It is no fall.
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, FLOATS, 0, false, false));
            int up = 0;
            for (boolean one : raised) if (one) up++;
            if (up < raised.length) {
                context.say(Component.translatable("killclaude.quest.storm.raised", up, raised.length));
                player.displayClientMessage(Component.translatable("killclaude.quest.storm.raised", up, raised.length), true);
                return;
            }
            over = true;
            context.done(player, !fell);
        }

        /** Lightning that hurts nothing and sets nothing alight. */
        private void strike(BlockPos rod) {
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(live.level);
            if (bolt == null) return;
            bolt.moveTo(Vec3.atBottomCenterOf(live.site.world(rod.above())));
            bolt.setVisualOnly(true);
            bolt.addTag(Site.RUN_TAG);
            live.level.addFreshEntity(bolt);
        }

        @Override
        public void tick(List<ServerPlayer> here) {
            if (over) return;
            clock++;
            for (ServerPlayer player : here) if (!player.isSpectator()) climb(player);
            if (clock % 10 == 0) weather(here);
        }

        private boolean aboard(ServerPlayer player) {
            Vec3 at = player.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
            return at.x > -66 && at.x < 50 && at.z > -86 && at.z < -34 && at.y > spot.home().getY() - 10;
        }

        private void climb(ServerPlayer player) {
            Climber one = climbers.computeIfAbsent(player.getUUID(), id -> new Climber());
            if (!aboard(player) || player.hasEffect(MobEffects.SLOW_FALLING) || player.getAbilities().flying) {
                one.peak = player.getY();
                return;
            }
            double deck = live.site.origin.getY() + spot.home().getY();
            if (one.boards != null && one.peak > deck + RIGGING && one.peak - player.getY() > FALL && !player.onClimbable()) {
                fell = true;
                one.peak = one.boards.y;
                context.run().teleport(player, one.boards, player.getYRot());
                player.displayClientMessage(Component.translatable("killclaude.quest.storm.fell"), true);
                live.level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6f, 0.8f);
                return;
            }
            if (player.onGround()) {
                one.boards = player.position();
                one.peak = player.getY();
            } else if (player.onClimbable()) {
                one.peak = player.getY();
            } else {
                one.peak = Math.max(one.peak, player.getY());
            }
        }

        /** Snow on the wind about the masts, thunder far off, and sparks on the sockets that still want their rod. */
        private void weather(List<ServerPlayer> here) {
            if (here.stream().noneMatch(this::aboard)) return;
            for (int i = 0; i < raised.length; i++) {
                if (raised[i]) continue;
                Vec3 at = live.site.world(Vec3.atBottomCenterOf(spot.marks().get(i).above()));
                live.level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 0.3, at.z, 8, 0.3, 0.6, 0.3, 0.05);
            }
            for (ServerPlayer player : here) {
                if (!aboard(player)) continue;
                live.level.sendParticles(player, ParticleTypes.SNOWFLAKE, false, player.getX(), player.getY() + 2, player.getZ() - 5, 24, 6, 3, 1, 0.05);
                if (clock % 160 == 0) player.playNotifySound(SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 0.35f, 0.7f);
            }
        }

        @Override
        public void close() {
            over = true;
            spot.marks().forEach(mark -> live.onClick(mark, null));
            climbers.clear();
        }
    }
}
