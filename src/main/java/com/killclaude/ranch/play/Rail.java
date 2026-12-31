package com.killclaude.ranch.play;

import com.killclaude.KillClaude;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.RanchLook;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.RanchRailway;
import com.killclaude.rooms.content.hub.RanchSites;
import com.killclaude.world.hub.Hub;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The little railway's cars, which people can sit in. */
public final class Rail {
    private Rail() {}

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<RailCarEntity>> CAR = ENTITIES.register("ranch_rail_car",
            () -> EntityType.Builder.<RailCarEntity>of(RailCarEntity::new, MobCategory.MISC).sized(1, 1.2f).clientTrackingRange(16).updateInterval(Integer.MAX_VALUE)
                    .noSave().noSummon().fireImmune().build("ranch_rail_car"));

    /** The cars there are, in each version of the hub. */
    private static final Map<ServerLevel, List<RailCarEntity>> CARS = new HashMap<>();

    static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        RanchLook.listen(Building.RAILWAY, (level, spot, from, to, bought) -> {
            lay(level, to);
            keep(level, to);
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            if (event.getServer().getTickCount() % 20 == 0) keep(event.getServer());
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> CARS.clear());
    }

    /** Whether a player sits in that seat of the train, on either side: the pets take the others. */
    public static boolean taken(Level level, int seat) {
        AABB ranch = HubLayout.LAND.world(AABB.of(RanchSites.of(Building.RAILWAY).box())).inflate(2);
        for (RailCarEntity car : level.getEntitiesOfClass(RailCarEntity.class, ranch)) if (car.taken(seat)) return true;
        return false;
    }

    /**
     * Gives every rail its shape again. The game bends a rail to its neighbours as it is put down, and in the stairs of the slanted sides it
     * guesses wrong. The walls of the tunnels beside them it unjoins, so those go back too.
     */
    public static void lay(ServerLevel level, int railway) {
        RailLine line = RailLine.of(railway);
        if (line == null) return;
        List<BlockPos> cells = line.cells();
        for (int i = 0; i < cells.size(); i++) level.setBlock(HubLayout.LAND.world(cells.get(i)), RanchRailway.rail(cells, i), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (railway >= 3) RanchRailway.tunnelWalls().forEach((at, state) -> level.setBlock(HubLayout.LAND.world(at), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
    }

    static boolean owns(RailCarEntity car) {
        List<RailCarEntity> cars = CARS.get((ServerLevel) car.level());
        return cars != null && cars.contains(car);
    }

    private static void keep(MinecraftServer server) {
        for (boolean after : new boolean[] {false, true}) {
            ServerLevel level = server.getLevel(HubLayout.LAND.dimension(after));
            if (level != null && Hub.ready(after)) keep(level, RanchLook.level(level, Building.RAILWAY));
        }
    }

    /**
     * Exactly the cars that belong to that level of the railway, wherever the chunks tick. Public for tests.
     *
     * @return the cars there are now
     */
    public static List<RailCarEntity> keep(ServerLevel level, int railway) {
        List<RailCarEntity> cars = CARS.computeIfAbsent(level, k -> new ArrayList<>());
        RailLine line = RailLine.of(railway);
        cars.removeIf(car -> {
            if (car.isRemoved()) return true;
            if (line != null && car.railway() == railway && car.number() < line.cars()) return false;
            car.leave();
            return true;
        });
        if (line == null) return cars;
        for (int number = 0; number < line.cars(); number++) {
            int n = number;
            if (cars.stream().anyMatch(car -> car.number() == n)) continue;
            Vec3 at = HubLayout.LAND.world(line.car(number, level.getGameTime()).feet());
            if (!level.isPositionEntityTicking(BlockPos.containing(at))) continue;
            RailCarEntity car = new RailCarEntity(CAR.get(), level);
            car.start(railway, number);
            cars.add(car);
            level.addFreshEntity(car);
        }
        // A car that has run into a chunk which doesn't tick is moved from here, or it would stay there.
        for (RailCarEntity car : cars) if (!level.isPositionEntityTicking(car.blockPosition())) car.start(railway, car.number());
        return cars;
    }
}
