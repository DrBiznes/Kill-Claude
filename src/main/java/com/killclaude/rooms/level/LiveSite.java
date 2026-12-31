package com.killclaude.rooms.level;

import com.killclaude.director.Encounter;
import com.killclaude.physics.KinematicMover;
import com.killclaude.rooms.hook.Handles;
import com.killclaude.rooms.hook.Weights;
import com.killclaude.rooms.lift.Lifts;
import com.killclaude.rooms.level.show.IdleWool;
import com.killclaude.rooms.level.show.PlaceShow;
import com.killclaude.rooms.level.show.Show;
import com.killclaude.run.Run;
import com.killclaude.run.save.Facts;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A {@link Site} during one run, and what a level's own code may do with it. The work is in its parts: {@link LiveFights},
 * {@link LiveBodies} (physics), {@link LiveGround} (falling, launch pads), {@link LivePortals}, {@link ZipRides}, {@link SiteChests}, {@link SiteLoot}; {@link SiteSetup} puts
 * them in place. Every
 * block change goes through {@link #set}, which remembers the place, so {@link #end} can put the
 * authored level back exactly. Server thread only.
 */
public final class LiveSite {
    static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    public final Site site;
    public final Run run;
    public final ServerLevel level;

    private final Set<BlockPos> touched = new HashSet<>();
    /** What has happened here so far, by authored id: "fight" won, "chest" opened, and whatever the level itself notes. */
    private final Facts.Place facts;
    private final LiveFights fights;
    private final LiveBodies bodies;
    private final LiveGround ground;
    private final LivePortals portals;
    private final ZipRides zips;
    private final SiteLoot loot;
    private final Lifts lifts;
    private final Weights weights;
    private final Handles handles;
    private final SiteChests chests;
    private final List<Later> later = new ArrayList<>();
    private final Map<BlockPos, java.util.function.Consumer<ServerPlayer>> clicks = new HashMap<>();
    /** What the level's own code needs for the moment: a boss that is alive, when a button was last pressed. Not in the save. */
    private final Map<String, Object> memory = new HashMap<>();
    private final List<IdleWool> wools = new ArrayList<>();
    private final List<Show> shows = new ArrayList<>();
    private int ticks;
    /** While the level is being set up: doors open and blocks change without a sound. */
    private boolean quiet;

    private record Later(int at, Runnable work) {}

    public LiveSite(Site site, Run run, ServerLevel level) {
        this.site = site;
        this.run = run;
        this.level = level;
        this.facts = run.facts().at(site.id);
        this.fights = new LiveFights(this);
        this.bodies = new LiveBodies(this);
        this.ground = new LiveGround(this);
        this.portals = new LivePortals(this);
        this.zips = new ZipRides(this);
        this.chests = new SiteChests(this);
        this.loot = new SiteLoot(this);
        this.lifts = new Lifts(level, site);
        this.weights = new Weights(this);
        this.handles = new Handles(this);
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
                    Vec3 safe = ground.last(player);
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
        if (quiet) return;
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

    /** What a click on this block does from now on; null for nothing any more. */
    public void onClick(BlockPos local, java.util.function.@Nullable Consumer<ServerPlayer> action) {
        if (action == null) clicks.remove(local);
        else clicks.put(local.immutable(), action);
    }

    public @Nullable UUID bodyId(String id) {
        return bodies.id(id);
    }

    /** What has happened here so far. Everything a run has to remember goes in, under an authored id (docs/dev/SAVING.md). */
    public Facts.Place facts() {
        return facts;
    }

    /** For the moment only: whatever is in here is gone when the run is left. */
    public Map<String, Object> memory() {
        return memory;
    }

    /** Counts an authored fight as won before it began. */
    public void skip(String fightId) {
        facts.mark("fight", fightId);
    }

    public SiteLoot loot() {
        return loot;
    }

    public Weights weights() {
        return weights;
    }

    public Handles handles() {
        return handles;
    }

    public boolean isCleared(String fight) {
        return facts.has("fight", fight);
    }

    public boolean fighting() {
        return fights.any();
    }

    /** What the game would tell somebody who is stuck in a fight here, or null. In English, for the live director. */
    public @Nullable String advice() {
        String key = fights.advice();
        return key == null ? null : Component.translatable(key).getString();
    }

    public boolean fighting(String fightId) {
        return fights.isOn(fightId);
    }

    /** Whether a fight is going on in one of these boxes. Level coordinates. */
    public boolean fightingIn(List<AABB> boxes) {
        return fights.inside(boxes);
    }

    /** Whether a fight that is going on is close to this spot: its middle, or one of its enemies. World coordinates. */
    public boolean fightNear(Vec3 at, double range) {
        return fights.near(at, range);
    }

    /** A wave fight outside the authored list: the final exam, a combat shrine. */
    public void fight(Site.Fight fight, Encounter battle, Component title) {
        fights.fight(fight, battle, title);
    }

    /** Starts an authored fight without anyone walking into it: an ambush. */
    public void start(String fightId) {
        fights.start(fightId);
    }

    /** For the self-test's log. */
    public String describeFights() {
        return fights.describe();
    }

    void begin(Site.Fight fight, List<ServerPlayer> here) {
        fights.begin(fight, here);
    }

    /** Ends every fight somebody walked away from, unpaid, and starts no other: the finale has the map to itself. */
    public void callOff() {
        fights.callOff();
    }

    /** The same for what is in these boxes only. Level coordinates. */
    public void callOff(List<AABB> boxes) {
        fights.callOff(boxes);
    }

    /** Somebody stands at a way out that a fight keeps shut: tells them why, and marks who is left. Call it every tick they stand there. */
    public void tellShut(ServerPlayer player) {
        fights.tellShut(player);
    }

    /** The enemies left in a fight this player walked away from and that keeps them in this branch. */
    public List<Vec3> leftBehind(ServerPlayer player) {
        return fights.leftBehind(player);
    }

    /** The fights someone at this spot is part of: the ones whose bar they see. */
    public Set<String> fightsAround(Vec3 at) {
        return fights.around(at);
    }

    int ticks() {
        return ticks;
    }

    /** This block is put back at the end, whoever changed it. */
    public void touch(BlockPos local) {
        touched.add(local.immutable());
    }

    /** Puts a body on a new path, now and after any reset. */
    public void drive(String body, KinematicMover.Path path) {
        bodies.drive(body, path);
    }

    /** Takes the bodies whose id starts with the prefix out and builds them again where they were authored. */
    public void resetBodies(String prefix) {
        bodies.reset(prefix);
    }

    /** Deletes a body for good this run (a floor that has done its job). */
    public void dropBody(String id) {
        bodies.drop(id);
    }

    /**
     * Builds a loose one-block body here in the world instead of where it was authored, taking it out of wherever it was.
     *
     * @return false if the spot is not free
     */
    public boolean putBody(String id, BlockPos at) {
        return bodies.put(id, at);
    }

    /** The same for a body the level doesn't know: it is gone when the run ends, or with {@link #dropBody}. */
    public boolean putBody(String id, BlockPos at, BlockState block, double mass) {
        return bodies.put(id, at, block, mass);
    }

    public List<ServerPlayer> playersHere() {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer player : run.party()) if (run.siteOf(player) == this) out.add(player);
        return out;
    }

    // ---- Life cycle -----------------------------------------------------------------------------

    /** Puts the run's own things in: chests that are there from the start, wool, labels, open gates. */
    public void setup(Set<String> offered) {
        quiet = true;
        try {
            SiteSetup.run(this, offered);
        } finally {
            quiet = false;
        }
    }

    SiteChests chests() {
        return chests;
    }

    LivePortals portals() {
        return portals;
    }

    /** A wool that waits on its stand until somebody takes it. */
    void idle(IdleWool wool) {
        wools.add(wool);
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
        label(id, text, color, at, 1);
    }

    /** The same, so many times as big: for a place that is seen from far off, as a stage from its stalls. */
    public void label(String id, Component text, int color, Vec3 at, float size) {
        CompoundTag tag = new CompoundTag();
        if (size != 1) tag.put("transformation", scaled(size));
        tag.putString("id", "minecraft:text_display");
        tag.putString("text", Component.Serializer.toJson(text.copy().withStyle(s -> s.withColor(color)), level.registryAccess()));
        tag.putString("billboard", "center");
        tag.putString("alignment", "center");
        // The box of our own floating text (rooms/text): slate, a little see-through, and readable in the dark.
        tag.putInt("background", 0xEB1F1E1D);
        CompoundTag light = new CompoundTag();
        light.putInt("sky", 15);
        light.putInt("block", 15);
        tag.put("brightness", light);
        tag.putFloat("view_range", 3f);
        spawnDisplay(tag, "kc_label_" + id, at);
    }

    /** A floating, untouchable picture of an item, until {@link #hide}. */
    public void show(String id, net.minecraft.world.item.ItemStack stack, Vec3 local) {
        show(id, stack, local, 1);
    }

    /** The same, so many blocks big. */
    public void show(String id, net.minecraft.world.item.ItemStack stack, Vec3 local, float size) {
        CompoundTag tag = new CompoundTag();
        if (size != 1) {
            tag.put("transformation", scaled(size));
            tag.putFloat("view_range", 3f);
        }
        tag.putString("id", "minecraft:item_display");
        tag.put("item", stack.save(level.registryAccess()));
        tag.putString("billboard", "vertical");
        // The way it looks in a slot: a gun shows its side and not its end.
        tag.putString("item_display", "gui");
        spawnDisplay(tag, "kc_show_" + id, local);
    }

    private static CompoundTag scaled(float size) {
        CompoundTag shape = new CompoundTag();
        shape.put("translation", floats(0, 0, 0));
        shape.put("scale", floats(size, size, size));
        shape.put("left_rotation", floats(0, 0, 0, 1));
        shape.put("right_rotation", floats(0, 0, 0, 1));
        return shape;
    }

    /** A list for a display's {@code transformation}. */
    public static net.minecraft.nbt.ListTag floats(float... values) {
        net.minecraft.nbt.ListTag list = new net.minecraft.nbt.ListTag();
        for (float value : values) list.add(net.minecraft.nbt.FloatTag.valueOf(value));
        return list;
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

    /** After a teleport: takes away what is now out of reach before its chunks can unload with it. */
    public void someoneMoved() {
        bodies.someoneMoved();
    }

    /** Takes everything this run did out again. */
    public void end() {
        if (!site.sides.isEmpty()) for (ServerPlayer player : playersHere()) com.killclaude.camera.Films.sideViews(player, List.of());
        shows.forEach(Show::end);
        shows.clear();
        wools.forEach(IdleWool::hide);
        wools.clear();
        fights.end();
        zips.end();
        lifts.end();
        weights.end();
        handles.end();
        loot.end();
        bodies.end();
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
        bodies.wakeOrSleep(here);
        for (Later l : List.copyOf(later)) {
            if (ticks < l.at()) continue;
            later.remove(l);
            l.work().run();
        }
        for (Show show : List.copyOf(shows)) if (show.tick()) shows.remove(show);
        for (IdleWool wool : wools) wool.tick(ticks);
        fights.tick(here);
        if (here.isEmpty()) return;
        // Said again now and then, for whoever comes late or has died. The same list changes nothing on a client.
        if (!site.sides.isEmpty() && ticks % 40 == 1) {
            BlockPos o = site.origin;
            List<com.killclaude.camera.SideZone> zones = site.sides.stream().map(zone -> zone.move(o.getX(), o.getY(), o.getZ())).toList();
            for (ServerPlayer player : here) com.killclaude.camera.Films.sideViews(player, zones);
        }
        for (ServerPlayer player : here) if (!player.isSpectator()) ground.tick(player);
        zips.tick();
        lifts.tick();
        weights.tick(here);
        handles.tick(here);
        if (ticks % 20 == 0) loot.tick();
        portals.tick(here);
        fights.startWhereEntered(here);
        bodies.tick(here);
    }

    /** While a fight in a high place lasts: brings back whoever falls into this box from above it. Null takes it away. World coordinates. */
    public void net(@Nullable AABB net) {
        ground.net(net);
    }

    /** Where a player who falls from now on is put back, until they stand on solid ground again. World coordinates. */
    public void safeAt(ServerPlayer player, Vec3 spot) {
        ground.set(player, spot);
    }

    public void forgetGround(ServerPlayer player, Vec3 now) {
        ground.set(player, now);
        portals.arrived(player);
    }

    /** The last solid ground this player stood on here. */
    public Vec3 lastGround(ServerPlayer player) {
        Vec3 last = ground.last(player);
        return last == null ? player.position() : last;
    }

    // ---- Clicks ---------------------------------------------------------------------------------

    /** @return true if the click was ours and vanilla should do nothing with it */
    public boolean use(ServerPlayer player, BlockPos world) {
        BlockPos local = world.subtract(site.origin);
        // Vanilla opens it.
        if (chests.use(player, local)) return false;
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
        for (Site.Zip zip : site.zips) {
            if (zip.handle().equals(local)) {
                zips.start(player, zip);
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

    /** Every block here that {@link #use} has an answer for, in the world's coordinates. What is a block of ours anyway, as the wools and chests are, isn't in it. */
    public Set<BlockPos> clickable() {
        Set<BlockPos> out = new HashSet<>();
        for (Site.Interact interact : site.interacts) out.add(site.world(interact.pos()));
        for (Site.Zip zip : site.zips) out.add(site.world(zip.handle()));
        for (BlockPos local : clicks.keySet()) out.add(site.world(local));
        for (BlockPos local : loot.clickable()) out.add(site.world(local));
        return out;
    }

    /** Whether this slot's gate is on offer this run. */
    public boolean gateOpen(String slot) {
        return portals.gateOpen(slot);
    }
}
