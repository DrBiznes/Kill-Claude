package com.killclaude.rooms.level;

import com.killclaude.KillClaude;
import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.director.Battle;
import com.killclaude.director.BossBattle;
import com.killclaude.director.Encounter;
import com.killclaude.director.LootRolls;
import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.rooms.lift.Lifts;
import com.killclaude.rooms.level.show.IdleWool;
import com.killclaude.rooms.level.show.PlaceShow;
import com.killclaude.rooms.level.show.Show;
import com.killclaude.layout.Wings;
import com.killclaude.run.Run;
import com.killclaude.run.save.Facts;
import com.killclaude.run.together.Gather;
import com.killclaude.run.RoomClear;
import com.killclaude.world.ArenaSpawner;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A {@link Site} during one run: its doors, fights, chests, bodies and everything it changed. Every
 * block change goes through {@link #set}, which remembers the place, so {@link #end} can put the
 * authored level back exactly. Server thread only.
 */
public final class LiveSite {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final double PIT_DAMAGE = 3;

    public final Site site;
    public final Run run;
    public final ServerLevel level;
    private final String owner;

    private final Set<BlockPos> touched = new HashSet<>();
    /** What has happened here so far, by authored id: "fight" won, "chest" opened, and whatever the level itself notes. */
    private final Facts.Place facts;
    private final Map<String, Encounter> battles = new HashMap<>();
    /** The fights those battles belong to, authored or not. */
    private final Map<String, Site.Fight> running = new HashMap<>();
    private final SiteLoot loot;
    private final Lifts lifts;
    private final Map<String, ServerBossEvent> bars = new HashMap<>();
    private final Map<BlockPos, Site.Chest> chests = new HashMap<>();
    private final Map<String, UUID> bodies = new HashMap<>();
    private final Map<String, KinematicMover.Path> pathOverrides = new HashMap<>();
    private final Set<String> pressed = new HashSet<>();
    private final Map<UUID, Vec3> safeGround = new HashMap<>();
    private final Map<UUID, Integer> trapped = new HashMap<>();
    private final Map<UUID, Integer> launchCooldown = new HashMap<>();
    private final Map<UUID, Integer> inPortal = new HashMap<>();
    /** Just arrived by portal: no portal takes them until they have stepped off every pad. */
    private final Set<UUID> arrived = new HashSet<>();
    private final Map<UUID, Ride> rides = new HashMap<>();
    private final List<Later> later = new ArrayList<>();
    private final Set<String> openGates = new HashSet<>();
    private @Nullable AABB catches;
    private final Map<BlockPos, java.util.function.Consumer<ServerPlayer>> clicks = new HashMap<>();
    /** What the level's own code needs for the moment: a boss that is alive, when a button was last pressed. Not in the save. */
    private final Map<String, Object> memory = new HashMap<>();
    /** Bodies that are gone for the rest of the run. */
    private final Set<String> dropped = new HashSet<>();
    /** Bodies about to be built, and for how many passes their chunks have been ticking. */
    private final Map<String, Integer> readyFor = new HashMap<>();
    /** Platforms off their path, and for how many passes. */
    private final Map<String, Integer> offPath = new HashMap<>();
    private final List<IdleWool> wools = new ArrayList<>();
    private final List<Show> shows = new ArrayList<>();
    private boolean awake;
    private int emptyFor;
    private int ticks;

    private record Ride(UUID seat, Site.Zip zip, int start) {}

    private record Later(int at, Runnable work) {}

    public LiveSite(Site site, Run run, ServerLevel level) {
        this.site = site;
        this.run = run;
        this.level = level;
        this.owner = "site/" + site.id;
        this.facts = run.facts().at(site.id);
        this.loot = new SiteLoot(this);
        this.lifts = new Lifts(level, site);
    }

    // ---- What authored code can do --------------------------------------------------------------

    /** Changes a block for the rest of the run. */
    public void set(BlockPos local, BlockState state) {
        BlockPos world = site.world(local);
        if (level.getBlockState(world) == state) return;
        touched.add(local.immutable());
        level.setBlock(world, state, FLAGS);
    }

    public void openDoor(String id) {
        Site.Door door = site.doors.get(id);
        if (door == null) throw new IllegalArgumentException(site.id + " has no door " + id);
        boolean any = false;
        for (BlockPos cell : door.cells()) {
            any |= !level.getBlockState(site.world(cell)).isAir();
            set(cell, Blocks.AIR.defaultBlockState());
        }
        if (any) doorFx(door, SoundEvents.IRON_DOOR_OPEN);
    }

    public void shutDoor(String id) {
        Site.Door door = site.doors.get(id);
        if (door == null) throw new IllegalArgumentException(site.id + " has no door " + id);
        for (BlockPos cell : door.cells()) set(cell, door.closed());
        doorFx(door, SoundEvents.IRON_DOOR_CLOSE);
        // Nobody may end up inside a shut door.
        for (ServerPlayer player : playersHere()) {
            for (BlockPos cell : door.cells()) {
                if (player.getBoundingBox().intersects(new AABB(site.world(cell)))) {
                    Vec3 safe = safeGround.get(player.getUUID());
                    if (safe != null) run.teleport(player, safe, player.getYRot());
                    break;
                }
            }
        }
    }

    private void doorFx(Site.Door door, SoundEvent sound) {
        sound(door.cells().get(door.cells().size() / 2), sound, 1.0f, 0.8f);
    }

    public void sound(BlockPos local, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, site.world(local), sound, SoundSource.BLOCKS, volume, pitch);
    }

    public void stage(String id) {
        Site.Stage stage = site.stages.get(id);
        if (stage == null) throw new IllegalArgumentException(site.id + " has no stage " + id);
        stage.blocks().forEach(this::set);
    }

    /** Undoes a stage: its blocks go back to what was authored. */
    public void unstage(String id) {
        site.stages.get(id).blocks().keySet().forEach(pos -> set(pos, site.authored(pos)));
    }

    public void after(int delay, Runnable work) {
        later.add(new Later(ticks + delay, work));
    }

    /** Puts a body on a new path, now and after any reset. */
    public void drive(String body, KinematicMover.Path path) {
        pathOverrides.put(body, path);
        UUID id = bodies.get(body);
        if (id != null) KinematicMover.start(level, id, path);
    }

    /** Takes the bodies whose id starts with the prefix out and builds them again where they were authored. */
    public void resetBodies(String prefix) {
        for (Site.Body body : site.bodies.values()) {
            if (body.id().startsWith(prefix) && bodies.containsKey(body.id())) {
                removeBody(body);
                buildBody(body);
            }
        }
    }

    /** Deletes a body for good this run (a floor that has done its job). */
    public void dropBody(String id) {
        PhysicsRegistry.remove(level, owner + "/" + id);
        bodies.remove(id);
        dropped.add(id);
    }

    /**
     * Builds a loose one-block body here in the world instead of where it was authored, taking it out of wherever it was.
     *
     * @return false if the spot is not free
     */
    public boolean putBody(String id, BlockPos at) {
        Site.Body body = site.bodies.get(id);
        return putBody(id, at, site.authored(body.from()), body.mass());
    }

    /** The same for a body the level doesn't know: it is gone when the run ends, or with {@link #dropBody}. */
    public boolean putBody(String id, BlockPos at, BlockState block, double mass) {
        if (!level.getBlockState(at).isAir()) return false;
        dropBody(id);
        dropped.remove(id);
        level.setBlock(at, block, FLAGS);
        UUID made = SableBridge.assemble(level, at, at, at, bodyName(id));
        if (made == null) {
            level.setBlock(at, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), FLAGS);
            return false;
        }
        SableBridge.setMass(level, made, mass);
        PhysicsRegistry.track(level, owner + "/" + id, made);
        bodies.put(id, made);
        return true;
    }

    /** What a click on this block does from now on; null for nothing any more. */
    public void onClick(BlockPos local, java.util.function.@Nullable Consumer<ServerPlayer> action) {
        if (action == null) clicks.remove(local);
        else clicks.put(local.immutable(), action);
    }

    public @Nullable UUID bodyId(String id) {
        return bodies.get(id);
    }

    /** What has happened here so far. Everything a run has to remember goes in, under an authored id (docs/dev/SAVING.md). */
    public Facts.Place facts() {
        return facts;
    }

    /** For the moment only: whatever is in here is gone when the run is left. */
    public Map<String, Object> memory() {
        return memory;
    }

    /** A wave fight outside the authored list: the final exam, a combat shrine. */
    public void fight(Site.Fight fight, Encounter battle, Component title) {
        battles.put(fight.id(), battle);
        running.put(fight.id(), fight);
        ServerBossEvent bar = new ServerBossEvent(title, BossEvent.BossBarColor.WHITE,
                battle.title() == null ? BossEvent.BossBarOverlay.PROGRESS : BossEvent.BossBarOverlay.NOTCHED_6);
        bars.put(fight.id(), bar);
        for (String lock : fight.locks()) shutDoor(lock);
    }

    /** Starts an authored fight without anyone walking into it: an ambush. */
    public void start(String fightId) {
        if (isCleared(fightId) || battles.containsKey(fightId)) return;
        for (Site.Fight fight : site.fights) if (fight.id().equals(fightId)) begin(fight, playersHere());
    }

    /** Counts an authored fight as won before it began. */
    public void skip(String fightId) {
        facts.mark("fight", fightId);
    }

    void begin(Site.Fight fight, List<ServerPlayer> here) {
        Site.Boss boss = site.bosses.get(fight.id());
        if (boss != null) {
            run.reviveAll();
            BossBattle battle = new BossBattle(this, boss, fight.spawns(), here.size(), run.seed() ^ fight.id().hashCode());
            fight(fight, battle, battle.title());
            here.forEach(p -> run.title(p, battle.title(), Component.translatable("killclaude.boss." + boss.entity().getPath() + ".sub")));
            return;
        }
        fight(fight, Battle.of(level, site, fight, Math.max(1, here.size()), run.difficulty(), run.seed() ^ fight.id().hashCode()),
                Component.translatable("killclaude.run.wave", 1, fight.waves()));
    }

    public SiteLoot loot() {
        return loot;
    }

    /** For the self-test's log. */
    public String describeFights() {
        StringBuilder out = new StringBuilder();
        battles.forEach((id, battle) -> out.append('[').append(id).append(": ").append(battle.describe()).append(']'));
        return out.toString();
    }

    public boolean isCleared(String fight) {
        return facts.has("fight", fight);
    }

    public boolean fighting() {
        return !battles.isEmpty();
    }

    public boolean fighting(String fightId) {
        return battles.containsKey(fightId);
    }

    /** Ends every fight somebody walked away from, unpaid, and starts no other: the finale has the map to itself. */
    public void callOff() {
        for (Site.Fight fight : List.copyOf(running.values())) {
            Encounter battle = battles.remove(fight.id());
            running.remove(fight.id());
            if (battle != null) battle.end();
            ServerBossEvent bar = bars.remove(fight.id());
            if (bar != null) bar.removeAllPlayers();
            for (String lock : fight.locks()) openDoor(lock);
        }
        site.fights.forEach(fight -> skip(fight.id()));
    }

    public List<ServerPlayer> playersHere() {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer player : run.party()) if (run.siteOf(player) == this) out.add(player);
        return out;
    }

    // ---- Life cycle -----------------------------------------------------------------------------

    /** Puts the run's own things in: chests that are there from the start, wool, labels, open gates. */
    public void setup(Set<String> offered) {
        for (Site.Chest chest : site.chests) {
            if (chest.after() == null && (chest.poi() == null || run.livePoi(chest.poi()))) placeChest(chest);
        }
        for (String slot : site.slots) {
            if (run.wingAt(slot) != null) {
                openGates.add(slot);
                if (site.doors.containsKey("gate_" + slot) && !site.buildings.containsKey(slot)) openDoor("gate_" + slot);
            }
        }
        for (var wool : site.wools.entrySet()) {
            if (!offered.contains(wool.getKey())) continue;
            Site.Stand stand = site.stands.get(wool.getKey());
            set(wool.getValue(), stand == null ? run.woolBlock(wool.getKey()) : RoomBlocks.WOOL_SPOT.get().defaultBlockState());
            if (stand != null) wools.add(new IdleWool(this, wool.getKey(), stand));
        }
        loot.setup();
        if (site.onSetup != null) site.onSetup.accept(this);
    }

    /** Plays from now on, next to whatever else is playing. */
    public void play(Show show) {
        shows.add(show);
    }

    /** Ends a wool's placing show and takes the names off the placed wools. Call it before the monument itself goes. */
    public void clearMonument() {
        for (Show show : List.copyOf(shows)) {
            // A wool on its way to a player still has to get there.
            if (!(show instanceof PlaceShow)) continue;
            show.end();
            shows.remove(show);
        }
        for (int i = 0; i < site.monument.size(); i++) hide("wool_" + i);
    }

    public void label(String id, Component text, int color) {
        Vec3 at = site.labels.get(id);
        if (at != null) label(id, text, color, at);
    }

    public void label(String id, Component text, int color, Vec3 at) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:text_display");
        tag.putString("text", Component.Serializer.toJson(text.copy().withStyle(s -> s.withColor(color).withBold(true)), level.registryAccess()));
        tag.putString("billboard", "center");
        tag.putString("alignment", "center");
        tag.putFloat("view_range", 3f);
        spawnDisplay(tag, "kc_label_" + id, at);
    }

    /** A floating, untouchable picture of an item, until {@link #hide}. */
    public void show(String id, net.minecraft.world.item.ItemStack stack, Vec3 local) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:item_display");
        tag.put("item", stack.save(level.registryAccess()));
        tag.putString("billboard", "vertical");
        // The way it looks in a slot: a gun shows its side and not its end.
        tag.putString("item_display", "gui");
        spawnDisplay(tag, "kc_show_" + id, local);
    }

    /** Takes away what {@link #label} and {@link #show} put up under this id. */
    public void hide(String id) {
        List<Entity> gone = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity != null && (entity.getTags().contains("kc_label_" + id) || entity.getTags().contains("kc_show_" + id))) gone.add(entity);
        }
        gone.forEach(Entity::discard);
    }

    /** @param tag with the entity's {@code id}; it goes with the run */
    public @Nullable Entity spawnDisplay(CompoundTag tag, String name, Vec3 local) {
        Entity entity = EntityType.loadEntityRecursive(tag, level, e -> e);
        if (entity == null) return null;
        Vec3 world = site.world(local);
        entity.moveTo(world.x, world.y, world.z);
        entity.addTag(Site.RUN_TAG);
        entity.addTag(name);
        level.addFreshEntity(entity);
        return entity;
    }

    private void placeChest(Site.Chest chest) {
        BlockState state = (chest.source() == LootRolls.Source.HIDDEN_CHEST ? Blocks.BARREL.defaultBlockState()
                : Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, chest.facing()));
        set(chest.pos(), state);
        chests.put(chest.pos(), chest);
    }

    /** Bodies exist only near players: Sable needs their chunks ticking, and a big level is wider than that. */
    /** Within this many blocks of a fight, you are in it. */
    private static final double FIGHT_RANGE = 80;
    private static final double WAKE = 64, SLEEP = 78;

    private void wake() {
        awake = true;
        // Whatever Sable still has here belongs to an earlier life of this level.
        int[] b = site.volume.bounds();
        SableBridge.removeInside(level, site.world(Site.box(b[0], b[1], b[2], b[3], b[4], b[5])));
        bodies.clear();
        bodiesNearby();
    }

    /**
     * When its chunks unload before we take a body away (a player drops out of the game), Sable puts it in storage, out of
     * our reach, and brings it back with the chunks, on top of the new one. So whatever carries this level's name and
     * isn't one of ours goes as soon as it shows up, and a body that went into storage counts as gone.
     */
    private void removeStrays() {
        SableBridge.removeStrays(level, bodyName(""), Set.copyOf(bodies.values()));
        for (Site.Body body : site.bodies.values()) {
            UUID id = bodies.get(body.id());
            if (id != null && SableBridge.position(level, id) == null) removeBody(body);
        }
    }

    /** A platform that has been off its path for three seconds is stuck on something: it starts over. */
    private boolean lost(Site.Body body) {
        UUID id = bodies.get(body.id());
        Vec3 at = SableBridge.position(level, id), want = KinematicMover.target(level, id);
        if (at == null || want == null || at.distanceTo(want) < 0.75) {
            offPath.remove(body.id());
            return false;
        }
        if (offPath.merge(body.id(), 1, Integer::sum) < 6) return false;
        offPath.remove(body.id());
        KillClaude.LOGGER.warn("[levels] {}: platform {} was stuck {} blocks off its path, putting it back", site.id, body.id(), at.distanceTo(want));
        return true;
    }

    private boolean chunksTick(Site.Body body) {
        BlockPos from = site.world(body.from()), to = site.world(body.to());
        for (int x = from.getX() >> 4; x <= to.getX() >> 4; x++) {
            for (int z = from.getZ() >> 4; z <= to.getZ() >> 4; z++) {
                if (!level.isPositionEntityTicking(new BlockPos(x << 4, from.getY(), z << 4))) return false;
            }
        }
        return true;
    }

    private String bodyName(String id) {
        return "kc_" + site.id + "_" + id;
    }

    /** After a teleport: takes away what is now out of reach before its chunks can unload with it. */
    public void someoneMoved() {
        if (awake) bodiesNearby();
    }

    private void bodiesNearby() {
        List<ServerPlayer> here = playersHere();
        for (Site.Body body : site.bodies.values()) {
            if (dropped.contains(body.id())) continue;
            Vec3 at = site.world(Vec3.atCenterOf(body.from()));
            double near = here.stream().mapToDouble(p -> Math.hypot(p.getX() - at.x, p.getZ() - at.z)).min().orElse(1e9);
            boolean built = bodies.containsKey(body.id());
            // Its chunks must have been up for a pass or two, so that an old copy has come out of storage and is gone.
            boolean up = !built && near < WAKE && chunksTick(body);
            if (up && readyFor.merge(body.id(), 1, Integer::sum) >= 3) buildBody(body);
            if (!up || bodies.containsKey(body.id())) readyFor.remove(body.id());
            if (up) continue;
            if (built && (near > SLEEP || lost(body))) removeBody(body);
        }
    }

    private void sleep() {
        awake = false;
        for (Site.Body body : site.bodies.values()) if (bodies.containsKey(body.id())) removeBody(body);
    }

    private void buildBody(Site.Body body) {
        BlockPos from = site.world(body.from()), to = site.world(body.to());
        String name = bodyName(body.id());
        BlockPos.betweenClosed(body.from(), body.to()).forEach(p -> touched.add(p.immutable()));
        UUID id;
        if (body.pivot() != null) {
            Vec3 axis = switch (body.axis()) {
                case X -> new Vec3(1, 0, 0);
                case Y -> new Vec3(0, 1, 0);
                case Z -> new Vec3(0, 0, 1);
            };
            id = SableBridge.assembleHinged(level, from, to, site.world(body.pivot()), axis, name);
        } else {
            id = SableBridge.assemble(level, from, to, from, name);
        }
        if (id == null) return;
        SableBridge.setMass(level, id, body.mass());
        KinematicMover.Path path = pathOverrides.getOrDefault(body.id(), body.path());
        if (path != null) KinematicMover.start(level, id, path);
        PhysicsRegistry.track(level, owner + "/" + body.id(), id);
        bodies.put(body.id(), id);
    }

    private void removeBody(Site.Body body) {
        PhysicsRegistry.remove(level, owner + "/" + body.id());
        bodies.remove(body.id());
        for (BlockPos p : BlockPos.betweenClosed(body.from(), body.to())) level.setBlock(site.world(p), site.authored(p), FLAGS);
    }

    /** Takes everything this run did out again. */
    public void end() {
        shows.forEach(Show::end);
        shows.clear();
        wools.forEach(IdleWool::hide);
        wools.clear();
        battles.values().forEach(Encounter::end);
        battles.clear();
        running.clear();
        bars.values().forEach(ServerBossEvent::removeAllPlayers);
        bars.clear();
        for (Ride ride : rides.values()) {
            Entity seat = level.getEntity(ride.seat());
            if (seat != null) seat.discard();
        }
        rides.clear();
        lifts.end();
        loot.end();
        PhysicsRegistry.remove(level, owner);
        for (BlockPos local : touched) {
            BlockPos world = site.world(local);
            // An emptied chest must not spill, and its data must not outlive it.
            if (level.getBlockEntity(world) instanceof Container container) container.clearContent();
            level.setBlock(world, site.authored(local), FLAGS);
        }
        touched.clear();
    }

    // ---- Ticking --------------------------------------------------------------------------------

    public void tick() {
        ticks++;
        List<ServerPlayer> here = playersHere();
        if (here.isEmpty()) {
            if (awake && ++emptyFor > 100) sleep();
        } else {
            emptyFor = 0;
            if (!awake && here.stream().anyMatch(p -> level.isPositionEntityTicking(p.blockPosition()))) wake();
        }
        for (Later l : List.copyOf(later)) {
            if (ticks < l.at()) continue;
            later.remove(l);
            l.work().run();
        }
        for (Show show : List.copyOf(shows)) if (show.tick()) shows.remove(show);
        for (IdleWool wool : wools) wool.tick(ticks);
        tickBattles(here);
        if (here.isEmpty()) return;
        for (ServerPlayer player : here) {
            if (player.isSpectator()) continue;
            tickGround(player);
            tickPads(player);
        }
        tickRides();
        lifts.tick();
        if (ticks % 20 == 0) loot.tick();
        tickPortals(here);
        tickBuildings();
        startFights(here);
        if (ticks % 5 == 0 && awake) tickSensors(here);
        if (awake) removeStrays();
        if (awake && ticks % 10 == 0) bodiesNearby();
        if (awake && ticks % 20 == 0) tickPitBodies();
    }

    private void tickBattles(List<ServerPlayer> here) {
        for (Site.Fight fight : List.copyOf(running.values())) {
            if (fight.id().equals(Run.EXAM)) continue;
            Encounter battle = battles.get(fight.id());
            if (battle == null) continue;
            List<ServerPlayer> fighters = here.stream().filter(p -> !p.isSpectator()).toList();
            if (!tickBattle(fight.id(), battle, fighters, here)) continue;
            finish(fight, here);
        }
        Encounter exam = battles.get(Run.EXAM);
        if (exam != null && tickBattle(Run.EXAM, exam, here.stream().filter(p -> !p.isSpectator()).toList(), here)) {
            battles.remove(Run.EXAM);
            running.remove(Run.EXAM);
            bars.remove(Run.EXAM).removeAllPlayers();
            run.examWon(this);
        }
    }

    private boolean tickBattle(String id, Encounter battle, List<ServerPlayer> fighters, List<ServerPlayer> here) {
        int before = battle.wave();
        int killed = battle.killed();
        boolean done = battle.tick(fighters, run.pacer().intensity());
        run.addKills(battle.killed() - killed);
        ServerBossEvent bar = bars.get(id);
        if (bar != null) {
            bar.setProgress(done ? 0 : battle.remaining());
            com.killclaude.run.HudFeed.fight(level.getServer(), new com.killclaude.net.HudPayload.Fight(bar.getId(), battle.title() != null,
                    battle.wave(), battle.waveCount(), battle.left(), battle.waveSize()));
            Set<ServerPlayer> near = new HashSet<>();
            for (ServerPlayer p : here) if (p.position().distanceToSqr(battle.centre()) < FIGHT_RANGE * FIGHT_RANGE) near.add(p);
            for (ServerPlayer p : List.copyOf(bar.getPlayers())) if (!near.contains(p)) bar.removePlayer(p);
            near.forEach(bar::addPlayer);
        }
        if (battle.wave() != before && battle.title() == null) {
            if (bar != null) {
                bar.setName(Component.translatable("killclaude.run.wave", battle.wave(), battle.waveCount()));
            }
        }
        return done;
    }

    /** A room that locks, or a boss: the whole party is in it or it doesn't begin. */
    private boolean gathers(Site.Fight fight) {
        return !fight.locks().isEmpty() || site.bosses.containsKey(fight.id());
    }

    private void startFights(List<ServerPlayer> here) {
        for (Site.Fight fight : site.fights) {
            if (!gathers(fight) && ticks % 5 != 0) continue;
            if (isCleared(fight.id()) || battles.containsKey(fight.id())) continue;
            if (fight.poi() != null && !run.livePoi(fight.poi())) continue;
            AABB trigger = site.world(fight.trigger());
            Predicate<ServerPlayer> inside = p -> run.siteOf(p) == this && trigger.contains(p.position().add(0, 0.1, 0));
            if (gathers(fight)) {
                ServerPlayer leader = run.countdowns().tick("fight/" + site.id + "/" + fight.id(), Gather.Kind.FIGHT, inside,
                        Component.translatable("killclaude.together.fight"), true);
                if (leader == null) continue;
                run.bring(this, leader, inside.negate());
                here = playersHere();
            } else if (here.stream().noneMatch(p -> !p.isSpectator() && inside.test(p))) {
                continue;
            }
            begin(fight, here);
        }
    }

    private void finish(Site.Fight fight, List<ServerPlayer> here) {
        battles.remove(fight.id());
        running.remove(fight.id());
        ServerBossEvent bar = bars.remove(fight.id());
        if (bar != null) bar.removeAllPlayers();
        facts.mark("fight", fight.id());
        for (String lock : fight.locks()) openDoor(lock);
        for (String door : fight.opens()) openDoor(door);
        for (Site.Chest chest : site.chests) if (fight.id().equals(chest.after()) && (chest.poi() == null || run.livePoi(chest.poi()))) appear(chest);
        if (fight.onClear() != null) fight.onClear().accept(this);
        run.roomCleared(this, here);
    }

    private void appear(Site.Chest chest) {
        placeChest(chest);
        Vec3 at = site.world(Vec3.atCenterOf(chest.pos()));
        level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 20, 0.4, 0.4, 0.4, 0.02);
        sound(chest.pos(), SoundEvents.NOTE_BLOCK_CHIME.value(), 1f, 1.2f);
    }

    /** Remembers the last solid authored ground, and brings back whoever falls into a pit or out of the level. */
    private void tickGround(ServerPlayer player) {
        BlockPos feet = player.blockPosition();
        if (player.onGround() && !player.isPassenger() && SableBridge.bodyUnder(player) == null) {
            BlockPos below = player.getOnPos();
            BlockPos local = below.subtract(site.origin);
            boolean solid = true;
            for (int dx = -1; dx <= 1 && solid; dx++) {
                for (int dz = -1; dz <= 1 && solid; dz++) {
                    BlockPos p = local.offset(dx, 0, dz);
                    // Only ground that is there in the authored level and right now.
                    solid = !site.volume.isOpen(p.getX(), p.getY(), p.getZ()) && !level.getBlockState(site.world(p)).isAir();
                }
            }
            boolean trap = site.traps.contains(feet.subtract(site.origin).asLong());
            if (solid && !trap) safeGround.put(player.getUUID(), player.position());
            // Two seconds on a ledge with no way out, and you are back where you came from. No harm done.
            if (trap && trapped.merge(player.getUUID(), 1, Integer::sum) > 40 && safeGround.containsKey(player.getUUID())) {
                trapped.remove(player.getUUID());
                run.teleport(player, safeGround.get(player.getUUID()), player.getYRot());
                return;
            }
            if (!trap) trapped.remove(player.getUUID());
        }
        Vec3 at = player.position().subtract(site.origin.getX(), site.origin.getY(), site.origin.getZ());
        boolean fell = at.y < site.volume.bounds()[1] - 6;
        for (AABB pit : site.pits) fell |= pit.contains(at.x, at.y + 0.1, at.z);
        Vec3 back = safeGround.get(player.getUUID());
        // Someone who fell off a high place; not someone who is still on the way up.
        fell |= catches != null && back != null && back.y > catches.maxY && catches.contains(player.position());
        if (!fell) return;
        if (back == null) back = run.entryOf(this);
        player.stopRiding();
        run.teleport(player, back, player.getYRot());
        Combat.api().damage(DamageEvent.of(null, player, KcIds.id("pit"), DamageEvent.Kind.STATUS, PIT_DAMAGE).noCrit().hitStop(0));
        level.playSound(null, BlockPos.containing(back), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6f, 0.8f);
    }

    /** While a fight in a high place lasts: brings back whoever falls into this box from above it. Null takes it away. World coordinates. */
    public void net(@Nullable AABB net) {
        this.catches = net;
    }

    /** Where a player who falls from now on is put back, until they stand on solid ground again. World coordinates. */
    public void safeAt(ServerPlayer player, Vec3 spot) {
        safeGround.put(player.getUUID(), spot);
    }

    public void forgetGround(ServerPlayer player, Vec3 now) {
        safeGround.put(player.getUUID(), now);
        arrived.add(player.getUUID());
        inPortal.remove(player.getUUID());
    }

    /** The fights someone at this spot is part of: the ones whose bar they see. */
    public Set<String> fightsAround(Vec3 at) {
        Set<String> out = new HashSet<>();
        battles.forEach((id, battle) -> {
            if (at.distanceToSqr(battle.centre()) < FIGHT_RANGE * FIGHT_RANGE) out.add(id);
        });
        return out;
    }

    /** The last solid ground this player stood on here. */
    public Vec3 lastGround(ServerPlayer player) {
        return safeGround.getOrDefault(player.getUUID(), player.position());
    }

    private void tickPads(ServerPlayer player) {
        int ready = launchCooldown.getOrDefault(player.getUUID(), 0);
        if (ticks < ready) return;
        for (Site.Launch launch : site.launches) {
            if (!site.world(launch.pad()).contains(player.position().add(0, 0.1, 0))) continue;
            player.setDeltaMovement(launch.velocity());
            player.hurtMarked = true;
            player.resetFallDistance();
            launchCooldown.put(player.getUUID(), ticks + 15);
            level.playSound(null, player.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1f, 0.8f);
            level.sendParticles(ParticleTypes.GUST, player.getX(), player.getY() + 0.3, player.getZ(), 1, 0, 0, 0, 0);
        }
    }

    // ---- Portals --------------------------------------------------------------------------------

    private void tickPortals(List<ServerPlayer> here) {
        Set<UUID> onAny = new HashSet<>();
        for (Site.Portal portal : site.portals) {
            // A gate that is not on offer this run is scenery.
            if (portal.to().startsWith("wing:") && !openGates.contains(portal.to().substring(5))) continue;
            AABB box = site.world(portal.volume());
            List<ServerPlayer> inside = here.stream().filter(p -> box.contains(p.position().add(0, 0.1, 0))).toList();
            inside.forEach(p -> onAny.add(p.getUUID()));
            boolean stays = fighting() && !portal.to().startsWith("wing:");
            if (portal.party()) {
                String place = "door/" + site.id + "/" + portal.id();
                if (stays) {
                    run.countdowns().forget(place);
                    continue;
                }
                Component where = portal.to().startsWith("wing:") ? Wings.get(run.wingAt(portal.to().substring(5))).title() : Component.translatable("killclaude.together.main");
                ServerPlayer leader = run.countdowns().tick(place, Gather.Kind.DOOR,
                        p -> run.siteOf(p) == this && !arrived.contains(p.getUUID()) && box.contains(p.position().add(0, 0.1, 0)), where, true);
                if (leader == null) continue;
                inPortal.clear();
                // Ghosts come along.
                run.travel(this, portal.to(), run.party());
                return;
            }
            List<ServerPlayer> waiting = inside.stream().filter(p -> !arrived.contains(p.getUUID())).toList();
            if (waiting.isEmpty() || stays) continue;
            for (ServerPlayer player : waiting) {
                if (inPortal.merge(player.getUUID(), 1, Integer::sum) < 10) continue;
                inPortal.remove(player.getUUID());
                run.travel(this, portal.to(), List.of(player));
            }
        }
        arrived.removeIf(id -> !onAny.contains(id));
        inPortal.keySet().removeIf(id -> !onAny.contains(id));
    }

    // ---- Branches on the map --------------------------------------------------------------------

    /** The door of a branch that stands here: in together, and out together once the host has walked out. */
    private void tickBuildings() {
        for (Site.Building building : site.buildings.values()) {
            String id = building.id(), in = "door/" + id + "/in", out = "door/" + id + "/out";
            if (!openGates.contains(id) || run.isDone(id)) continue;
            Predicate<ServerPlayer> atDoor = p -> run.siteOf(p) == this && site.world(building.door()).contains(p.position().add(0, 0.1, 0));
            if (run.building() == null) {
                if (run.countdowns().tick(in, Gather.Kind.DOOR, atDoor, Wings.get(id).title(), true) != null) {
                    run.enterBuilding(id);
                    return;
                }
                continue;
            }
            if (!id.equals(run.building())) continue;
            // Whoever fell out of it goes back in alone, and at once.
            for (ServerPlayer player : playersHere()) {
                if (!player.isSpectator() && atDoor.test(player)) run.arrive(this, "in_" + id, List.of(player));
            }
            boolean fight = battles.values().stream().anyMatch(battle -> building.inside().stream().anyMatch(box -> site.world(box).contains(battle.centre())));
            if (fight) {
                run.countdowns().forget(out);
                continue;
            }
            Predicate<ServerPlayer> left = p -> run.siteOf(p) == this && building.inside().stream().noneMatch(box -> site.world(box).contains(p.position().add(0, 0.1, 0)));
            if (run.countdowns().tick(out, Gather.Kind.DOOR, left, Component.translatable("killclaude.together.main"), false) != null) {
                run.leaveBuilding();
                return;
            }
        }
    }

    // ---- Zip lines ------------------------------------------------------------------------------

    private static final double ZIP_SPEED = 0.8;

    private void startZip(ServerPlayer player, Site.Zip zip) {
        if (player.isPassenger()) return;
        ArmorStand seat = EntityType.ARMOR_STAND.create(level);
        if (seat == null) return;
        Vec3 at = site.world(zip.from());
        seat.moveTo(at.x, at.y, at.z, player.getYRot(), 0);
        seat.setInvisible(true);
        seat.setNoGravity(true);
        seat.setInvulnerable(true);
        seat.addTag(Site.RUN_TAG);
        CompoundTag tag = new CompoundTag();
        seat.addAdditionalSaveData(tag);
        tag.putBoolean("Marker", true);
        seat.readAdditionalSaveData(tag);
        level.addFreshEntity(seat);
        player.startRiding(seat, true);
        rides.put(player.getUUID(), new Ride(seat.getUUID(), zip, ticks));
        level.playSound(null, player.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1f, 0.7f);
    }

    private void tickRides() {
        for (Iterator<Map.Entry<UUID, Ride>> it = rides.entrySet().iterator(); it.hasNext();) {
            var entry = it.next();
            Ride ride = entry.getValue();
            Entity seat = level.getEntity(ride.seat());
            ServerPlayer player = level.getServer().getPlayerList().getPlayer(entry.getKey());
            Vec3 from = site.world(ride.zip().from()), to = site.world(ride.zip().to());
            double t = Math.min(1, (ticks - ride.start()) * ZIP_SPEED / from.distanceTo(to));
            boolean off = seat == null || player == null || player.getVehicle() != seat;
            if (!off) {
                Vec3 at = from.lerp(to, t);
                seat.setPos(at.x, at.y, at.z);
                player.resetFallDistance();
                if (ticks % 8 == 0) level.playSound(null, player.blockPosition(), SoundEvents.CHAIN_STEP, SoundSource.PLAYERS, 0.5f, 1.4f);
            }
            if (!off && t < 1) continue;
            it.remove();
            if (player != null && !off) {
                player.stopRiding();
                run.teleport(player, to, player.getYRot());
            }
            if (seat != null) seat.discard();
        }
    }

    // ---- Sensors, pits for bodies ---------------------------------------------------------------

    private void tickSensors(List<ServerPlayer> here) {
        List<SableBridge.Body> loose = null;
        for (Site.Sensor sensor : site.sensors) {
            AABB box = site.world(sensor.box());
            boolean on = sensor.players() && here.stream().anyMatch(p -> !p.isSpectator() && p.getBoundingBox().intersects(box));
            if (!on && sensor.minMass() > 0) {
                if (loose == null) loose = SableBridge.bodies(level);
                for (SableBridge.Body body : loose) {
                    on |= body.mass() >= sensor.minMass() && !body.pinned() && body.box().intersects(box) && !KinematicMover.isPlatform(level, body.id());
                }
            }
            if (on && pressed.add(sensor.id())) {
                sensor.on().accept(this);
            } else if (!on && pressed.remove(sensor.id()) && sensor.off() != null) {
                sensor.off().accept(this);
            }
        }
    }

    /** A loose body that fell into a pit is built again where it started, so no puzzle can run out of crates. */
    private void tickPitBodies() {
        for (Site.Body body : site.bodies.values()) {
            UUID id = bodies.get(body.id());
            if (id == null || body.pivot() != null || body.path() != null) continue;
            Vec3 at = SableBridge.position(level, id);
            Vec3 local = at == null ? null : at.subtract(site.origin.getX(), site.origin.getY(), site.origin.getZ());
            boolean lost = local == null || local.y < site.volume.bounds()[1] - 4;
            for (AABB pit : site.pits) lost |= local != null && pit.contains(local);
            if (!lost) continue;
            removeBody(body);
            buildBody(body);
        }
    }

    // ---- Clicks ---------------------------------------------------------------------------------

    /** @return true if the click was ours and vanilla should do nothing with it */
    public boolean use(ServerPlayer player, BlockPos world) {
        BlockPos local = world.subtract(site.origin);
        Site.Chest chest = chests.get(local);
        if (chest != null) {
            fillChest(player, chest);
            return false;
        }
        if (loot.use(player, local)) return true;
        if (clicks.containsKey(local)) {
            clicks.get(local).accept(player);
            return true;
        }
        for (var wool : site.wools.entrySet()) {
            if (wool.getValue().equals(local)) return run.takeWool(this, wool.getKey(), player);
        }
        if (site.dial != null) {
            for (int i = 0; i < site.dial.sockets().size(); i++) if (site.dial.sockets().get(i).cells().contains(local)) return run.placeWool(this, i, player);
        }
        if (local.equals(site.bigChest)) return run.openBigChest(this, player);
        for (Site.Zip zip : site.zips) {
            if (zip.handle().equals(local)) {
                startZip(player, zip);
                return true;
            }
        }
        for (Site.Interact interact : site.interacts) {
            if (interact.pos().equals(local)) {
                interact.action().accept(this, player);
                // Buttons and levers still move.
                return false;
            }
        }
        return false;
    }

    private void fillChest(ServerPlayer player, Site.Chest chest) {
        if (facts.has("chest", chest.id()) || !(level.getBlockEntity(site.world(chest.pos())) instanceof Container container)) return;
        facts.mark("chest", chest.id());
        List<ItemStack> loot = LootRolls.roll(player, chest.source(), chest.tier(), run.seed() ^ (site.id + chest.id()).hashCode());
        int slot = 13 - loot.size() / 2;
        for (ItemStack stack : loot) container.setItem(slot++, stack);
        run.countChest(loot);
    }

    /** Spots of chests in play, for the locator. */
    public boolean gateOpen(String slot) {
        return openGates.contains(slot);
    }
}
