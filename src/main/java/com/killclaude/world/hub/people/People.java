package com.killclaude.world.hub.people;

import com.killclaude.KillClaude;
import com.killclaude.net.KcNetwork;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubPeople;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.world.hub.Hub;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Wiring, and putting everybody in their place on the hub's new land. Server thread only. */
public final class People {
    private People() {}

    /** Lines that anybody who gossips may say. */
    static final String GOSSIP = "gossip";

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<ResidentEntity>> RESIDENT = ENTITIES.register("resident",
            () -> EntityType.Builder.of(ResidentEntity::new, MobCategory.MISC).sized(0.6f, 1.8f).eyeHeight(1.62f).fireImmune().noSave()
                    .clientTrackingRange(8).build("killclaude:resident"));

    private static final String CHICKEN = "killclaude.museum_chicken";

    /**
     * Who has more than talk for a click: their id, and what the click does. It answers false if there is nothing to do just now, and
     * then they chat. The feature that owns the desk puts itself in here.
     */
    public static final Map<String, java.util.function.Predicate<ServerPlayer>> DESKS = new HashMap<>();
    /** Who at a desk still says hello and tells the news before opening it, and chats with whoever sneaks. */
    public static final java.util.Set<String> TALK_FIRST = new java.util.HashSet<>();

    /** From the playground: who is on the way to which spot of the land. */
    private static final Map<UUID, String> GOING = new HashMap<>();

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        Post.init(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(RESIDENT.get(), Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.32).build()));
        modBus.addListener((RegisterPayloadHandlersEvent event) -> LetterPayloads.register(event.registrar(KcNetwork.VERSION)));
        modBus.addListener((RegisterPayloadHandlersEvent event) -> Quiet.register(event.registrar(KcNetwork.VERSION)));
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        bus.addListener((ServerStoppedEvent event) -> {
            GOING.clear();
            Campfire.forget();
            ResidentEntity.forget();
            Postmaster.forget();
            Quiet.forget();
        });
        bus.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) -> Quiet.left(event.getEntity()));
        Postmaster.init(bus);
    }

    private static void tick(MinecraftServer server) {
        int now = server.getTickCount();
        if (now % 5 != 0) return;
        for (boolean after : new boolean[] {false, true}) {
            ServerLevel level = server.getLevel(HubLayout.LAND.dimension(after));
            if (level == null || level.players().isEmpty()) continue;
            Site site = Levels.get(HubLayout.LAND.id(after)).getNow(null);
            if (site == null) continue;
            arrive(level, site);
            Map<String, ResidentEntity> here = new HashMap<>();
            for (ResidentEntity r : level.getEntities(RESIDENT.get(), ResidentEntity::isAlive)) if (here.putIfAbsent(r.role(), r) != null) r.discard();
            if (now % 20 == 0) {
                fill(level, site, after, here);
                Postmaster.stock(level);
                if (after) chicken(level, site);
            }
            Campfire.tick(level, after, here, now);
        }
    }

    /** Whoever should be here and is not. Nobody is saved with the world. */
    private static void fill(ServerLevel level, Site site, boolean after, Map<String, ResidentEntity> here) {
        for (Resident who : Resident.ALL) {
            Vec3 label = site.labels.get(who.label());
            if (label == null || !who.home(after) || here.containsKey(who.id())) continue;
            Vec3 at = site.world(label);
            // Into a chunk that isn't running they would be gone again at once.
            if (!level.isPositionEntityTicking(BlockPos.containing(at))) continue;
            ResidentEntity resident = RESIDENT.get().create(level);
            if (resident == null) return;
            resident.settle(who, after, at);
            level.addFreshEntity(resident);
            here.put(who.id(), resident);
        }
    }

    /** After the win the curator meets one: small, alive, and beside its own skeleton. */
    private static void chicken(ServerLevel level, Site site) {
        Vec3 label = site.labels.get("curator");
        if (label == null) return;
        Vec3 at = site.world(label).add(-1.5, 0, -1.5);
        if (!level.isPositionEntityTicking(BlockPos.containing(at))) return;
        List<Chicken> here = level.getEntitiesOfClass(Chicken.class, AABB.ofSize(at, 48, 16, 48), c -> c.isAlive() && c.getTags().contains(CHICKEN));
        for (int i = 1; i < here.size(); i++) here.get(i).discard();
        Chicken one = here.isEmpty() ? EntityType.CHICKEN.create(level) : here.getFirst();
        if (one == null) return;
        // It lays no eggs, and it isn't let out.
        one.eggTime = 20 * 60 * 10;
        if (here.isEmpty() || one.position().distanceTo(at) > 5) one.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360, 0);
        if (!here.isEmpty()) return;
        one.addTag(CHICKEN);
        one.setInvulnerable(true);
        one.setPersistenceRequired();
        level.addFreshEntity(one);
    }

    /** Somebody of this id near a place, or null. */
    public static ResidentEntity find(ServerLevel level, String id, Vec3 near) {
        return level.getEntitiesOfClass(ResidentEntity.class, AABB.ofSize(near, 24, 16, 24), r -> r.isAlive() && r.role().equals(id)).stream().findFirst().orElse(null);
    }

    // ---- For the playground ---------------------------------------------------------------------

    /** @param spot one of {@link HubPeople#SPOTS} */
    static void visit(ServerPlayer player, String spot, boolean after) {
        GOING.put(player.getUUID(), spot);
        Hub.toLand(player, after);
    }

    private static void arrive(ServerLevel level, Site site) {
        for (ServerPlayer player : level.players().toArray(ServerPlayer[]::new)) {
            String to = GOING.remove(player.getUUID());
            HubPeople.Spot spot = to == null ? null : HubPeople.SPOTS.get(to);
            if (spot == null) continue;
            Vec3 at = site.world(spot.at());
            player.teleportTo(level, at.x, at.y, at.z, java.util.Set.of(), spot.yaw(), 5);
        }
    }
}
