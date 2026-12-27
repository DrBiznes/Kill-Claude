package com.killclaude.rooms.content.sandbox;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.CastleKingEntity;
import com.killclaude.layout.FinalBoss;
import com.killclaude.rooms.finale.FinaleFloor;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The King of the Castle on the floor of a layer's last fight (docs/BOSSES.md §30). It needs 18 clear blocks round the middle, and 8 up. */
public final class CastleArena {
    private CastleArena() {}

    public static final FinalBoss KING = new FinalBoss(KcIds.id("castle_king"), false, (boss, floor, branches) -> ((CastleKingEntity) boss).setYard(yard(floor)));

    private static CastleKingEntity.Yard yard(FinaleFloor floor) {
        return new CastleKingEntity.Yard() {
            @Override
            public Vec3 middle() {
                return floor.centre();
            }

            @Override
            public @Nullable Vec3 keeperGoes() {
                return floor.keeperGoes();
            }

            @Override
            public void set(int x, int y, int z, @Nullable BlockState state) {
                floor.set(x, y, z, state);
            }

            @Override
            public void lift(ServerPlayer player, double y) {
                floor.live().run.teleport(player, new Vec3(player.getX(), y, player.getZ()), player.getYRot());
            }

            @Override
            public void done() {
                floor.say(Component.translatable("killclaude.boss.castle_king.free"));
            }
        };
    }
}
