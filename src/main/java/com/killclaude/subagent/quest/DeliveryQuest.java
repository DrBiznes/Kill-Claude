package com.killclaude.subagent.quest;

import com.killclaude.rooms.content.frontier.FrontierHorse;
import com.killclaude.subagent.SubagentKind;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * docs/SUBAGENTS.md §4: a parcel from the general store to the gang's camp, on horseback, through two marked rock arches in either
 * order, before it goes cold. Marks: the parcel, the middle of each arch on the ground, and where it is handed over.
 */
public final class DeliveryQuest implements Quest {
    /** How long it stays warm, in ticks. A gallop along the whole way is about 30 s of it. */
    public static final int COLD = 20 * 60;
    /** How near the middle of an arch counts as under it, and how near the drop counts as there. */
    private static final double UNDER = 4.5, CAMP = 6;

    @Override
    public SubagentKind kind() {
        return SubagentKind.DELIVERY;
    }

    @Override
    public String world() {
        return "frontier";
    }

    @Override
    public boolean ready() {
        return true;
    }

    @Override
    public Set<Block> clicks() {
        return Set.of(Blocks.DRIED_KELP_BLOCK);
    }

    @Override
    public QuestRun start(QuestContext context) {
        return new Ride(context);
    }

    private static final class Ride implements QuestRun {
        private final QuestContext context;
        private @Nullable UUID carrier;
        private int left;
        /** Which of the two arches the parcel has been under. */
        private final boolean[] under = new boolean[2];
        private boolean over;

        Ride(QuestContext context) {
            this.context = context;
        }

        private BlockPos mark(int i) {
            return context.spot().marks().get(i);
        }

        private Vec3 at(int i) {
            return Vec3.atBottomCenterOf(context.live().site.world(mark(i)));
        }

        @Override
        public void put() {
            context.live().set(mark(0), Blocks.DRIED_KELP_BLOCK.defaultBlockState());
            context.live().onClick(mark(0), this::take);
        }

        private void take(ServerPlayer player) {
            if (over || carrier != null || player.isSpectator()) return;
            carrier = player.getUUID();
            left = COLD;
            under[0] = under[1] = false;
            context.live().set(mark(0), Blocks.AIR.defaultBlockState());
            context.live().sound(mark(0), SoundEvents.BUNDLE_REMOVE_ONE, 1, 0.8f);
            player.sendSystemMessage(Component.translatable("killclaude.quest.delivery.took"));
        }

        @Override
        public void tick(List<ServerPlayer> here) {
            if (over || carrier == null) return;
            ServerPlayer player = here.stream().filter(one -> one.getUUID().equals(carrier)).findFirst().orElse(null);
            if (player == null) {
                back(null);
                return;
            }
            if (--left <= 0) {
                back(player);
                return;
            }
            boolean riding = player.getVehicle() instanceof FrontierHorse;
            for (int i = 0; i < 2; i++) {
                if (!riding || under[i] || !near(player, at(1 + i), UNDER)) continue;
                under[i] = true;
                player.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1, under[1 - i] ? 1.5f : 1.1f);
            }
            int arches = (under[0] ? 1 : 0) + (under[1] ? 1 : 0);
            if (arches == 2 && riding && near(player, at(3), CAMP)) {
                over = true;
                context.done(player, left >= COLD / 3);
                return;
            }
            if (left % 20 == 0 || left == COLD - 1) {
                player.displayClientMessage(Component.translatable(riding ? "killclaude.quest.delivery.timer" : "killclaude.quest.delivery.saddle", (left + 19) / 20, arches), true);
            }
            if (left % 10 != 0) return;
            // A pillar over wherever it still has to go, seen from far off.
            for (int i = 0; i < 2; i++) if (!under[i]) pillar(player, at(1 + i));
            if (arches == 2) pillar(player, at(3));
        }

        private void pillar(ServerPlayer player, Vec3 foot) {
            context.live().level.sendParticles(player, ParticleTypes.END_ROD, true, foot.x, foot.y + 14, foot.z, 30, 0.1, 6, 0.1, 0.005);
        }

        private static boolean near(ServerPlayer player, Vec3 spot, double reach) {
            return Math.hypot(player.getX() - spot.x, player.getZ() - spot.z) <= reach && Math.abs(player.getY() - spot.y) < 6;
        }

        /** Cold, or dropped by somebody who has gone: it is at the store again. */
        private void back(@Nullable ServerPlayer player) {
            carrier = null;
            context.live().set(mark(0), Blocks.DRIED_KELP_BLOCK.defaultBlockState());
            if (player == null) return;
            player.displayClientMessage(Component.translatable("killclaude.quest.delivery.cold"), true);
            player.playNotifySound(SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.6f, 1.4f);
        }

        @Override
        public void close() {
            over = true;
        }
    }
}
