package com.killclaude.world.hub;

import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubStorage;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.CatVariant;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The way into the great hall from the playground, and the cats on its chests. What hangs in it is each player's own game's business
 * (meta/unlock/client).
 */
public final class StorageHall {
    private StorageHall() {}

    private static final Set<UUID> EXPECTED = new HashSet<>();

    /** One of ours, so that none is put there twice. Cats are saved with the world, as any animal is. */
    private static final String CAT = "killclaude.hall_cat";

    /**
     * A cat on every third chest (docs/HUB.md §6a), asleep or nearly. Called once a second while somebody is in the hub. Nothing in the
     * hub can be opened anyway, so the chest under it stays shut.
     */
    static void cats(ServerLevel level) {
        for (int i = 0; i < HubStorage.CATS.size(); i++) {
            Vec3 at = HubLayout.LAND.world(HubStorage.CATS.get(i));
            if (!level.isPositionEntityTicking(BlockPos.containing(at))) continue;
            List<Cat> there = level.getEntitiesOfClass(Cat.class, new AABB(at, at).inflate(1.5), cat -> cat.getTags().contains(CAT));
            there.stream().skip(1).forEach(Cat::discard);
            if (!there.isEmpty()) continue;
            Cat cat = EntityType.CAT.create(level);
            if (cat == null) return;
            cat.addTag(CAT);
            cat.setNoAi(true);
            cat.setNoGravity(true);
            cat.setInvulnerable(true);
            cat.setSilent(i % 2 == 1);
            cat.setPersistenceRequired();
            cat.setInSittingPose(true);
            level.registryAccess().registryOrThrow(Registries.CAT_VARIANT).getHolder(i % 2 == 0 ? CatVariant.RED : CatVariant.TABBY).ifPresent(cat::setVariant);
            cat.moveTo(at.x, at.y, at.z, i % 2 == 0 ? 20 : 200, 0);
            cat.yBodyRot = cat.yHeadRot = cat.getYRot();
            level.addFreshEntity(cat);
        }
    }

    static void init(IEventBus bus) {
        bus.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player && HubLayout.of(player.level()) == HubLayout.LAND && EXPECTED.remove(player.getUUID())) go(player);
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> EXPECTED.remove(event.getEntity().getUUID()));
        bus.addListener((ServerStoppedEvent event) -> EXPECTED.clear());
    }

    /** From anywhere, to just inside its door. The land may have to be built first. */
    public static void visit(ServerPlayer player) {
        EXPECTED.add(player.getUUID());
        LandWalk.enter(player, true);
    }

    private static void go(ServerPlayer player) {
        Vec3 at = HubLayout.LAND.world(HubStorage.ARRIVE);
        player.teleportTo(player.serverLevel(), at.x, at.y, at.z, Set.of(), HubStorage.ARRIVE_YAW, 0);
    }
}
