package com.killclaude.rooms.content.branches.finders_keepers;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.TokenEntity;
import com.killclaude.mixin.DisplayAccess;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Show;
import com.killclaude.run.RunEvent;
import com.mojang.math.Transformation;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The treasure-heist mechanic of Finders Keepers (docs/layers/cache/README.md §7c):
 * five golden things stand on a central plinth. Thieves (Token stand-ins until the Evictor arrives)
 * emerge from wall holes, pick one up, and carry it overhead toward the nearest unblocked hole.
 * They do not attack while carrying. Hitting one makes it drop the treasure immediately; walking
 * over a dropped treasure returns it to the plinth. On room clear, each saved treasure pays bonus
 * Tokens to every player in the run. Losing all five loses only the bonus money, never fails the room.
 *
 * <p>Server thread only.
 */
public final class TreasureHeist {
    private TreasureHeist() {}

    /** Tag on every thief controlled by Finders Keepers; scopes our damage listener strictly to this branch. */
    public static final String THIEF_TAG = "kc_fk_thief";
    /** Tag on thieves spawned directly by the heist (Room 2), so they are cleaned up on room clear. */
    public static final String EXTRA_THIEF_TAG = "kc_fk_thief_extra";

    /** The five golden things Claude hid in the lost-property office. */
    public static final List<String> TREASURE_KEYS = List.of("spoon", "duck", "crown", "trophy", "teapot");
    /** Bonus Tokens paid to every player in the run for each treasure still saved on room clear. */
    public static final int TOKENS_PER_SAVED = 8;
    /** Horizontal radius within which a player walking over a dropped treasure returns it to the plinth. */
    public static final double RETURN_RADIUS = 1.8;
    /** Horizontal radius within which a thief grabs a treasure from the plinth or floor. */
    public static final double STEAL_RADIUS = 2.0;
    /** Horizontal radius within which a carrying thief escapes into an unblocked wall hole. */
    public static final double ESCAPE_RADIUS = 1.9;
    /** Room 1 slow thief speed in blocks per tick (~2.8 b/s). */
    public static final double SLOW_THIEF_SPEED = 0.14;
    /** Room 2 normal thief speed in blocks per tick (~4.0 b/s, slower than a sprinting player). */
    public static final double THIEF_SPEED = 0.20;
    /** Ticks between dedicated thief spawns in Room 2. */
    public static final int THIEF_SPAWN_INTERVAL = 140;
    /** Ticks after dropping a treasure before a thief tries to steal again. */
    public static final int THIEF_STUN_TICKS = 30;
    /** Base simultaneous thieves in Room 2 for one player; scales +1 per extra party member. */
    public static final int MAX_THIEVES_BASE = 1;

    private static final float BLOCK_SCALE = 0.45f;
    private static final int GOLD_COLOR = 0xFFD95A;
    private static final int DROPPED_COLOR = 0xFFF3B0;

    /** Positions of the 5 golden things on a 3x3 plinth, relative to the plinth centre block. */
    private static final Vec3[] PLINTH_OFFSETS = {
            new Vec3(0.0, 1.15, -0.75),
            new Vec3(0.75, 1.15, -0.25),
            new Vec3(0.45, 1.15, 0.70),
            new Vec3(-0.45, 1.15, 0.70),
            new Vec3(-0.75, 1.15, -0.25)
    };

    /** One wall hole that thieves emerge from and flee into. */
    public record Hole(String id, BlockPos pos, BlockPos spawnPos, @Nullable String shelfStage, @Nullable BlockPos tipLabelPos) {}

    /** Authored heist setup for one room. */
    public record Plan(String fightId, AABB bounds, BlockPos plinth, List<Hole> holes, boolean adoptFightTokens, double thiefSpeed) {}

    /** Lifecycle of one golden treasure. */
    public enum State { ON_PLINTH, CARRIED, DROPPED, LOST }

    /** Active heist sessions by carrying thief UUID, plus a fallback list for tests and cleanup. */
    private static final Map<UUID, Session> BY_THIEF = new HashMap<>();
    private static boolean initialized;

    /** Registers the branch-scoped damage listener. Safe to call more than once. */
    public static void init() {
        if (initialized) return;
        initialized = true;
        NeoForge.EVENT_BUS.addListener(TreasureHeist::onEntityDamaged);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> BY_THIEF.clear());
    }

    private static void onEntityDamaged(LivingDamageEvent.Post event) {
        Entity entity = event.getEntity();
        if (entity.level().isClientSide() || event.getNewDamage() <= 0) return;
        if (!entity.getTags().contains(THIEF_TAG)) return;
        Session session = BY_THIEF.get(entity.getUUID());
        if (session != null) session.onThiefDamaged(entity);
    }

    /** Attaches a heist room to a {@link Site} so it wakes up on setup and cleans up on run end. */
    public static void attach(Site site, Plan plan) {
        site.onSetup.add(live -> {
            HeistShow show = new HeistShow(live, plan);
            live.memory().put(memoryKey(plan.fightId()), show);
            live.play(show);
        });
    }

    /** Called by the room's {@link Site.Fight} {@code onClear} callback. */
    public static void onRoomClear(LiveSite live, String fightId) {
        Object stored = live.memory().get(memoryKey(fightId));
        if (stored instanceof HeistShow show) show.onClear();
    }

    /** Tips a shelf beside a hole, blocking thieves from spawning there or escaping through it. */
    public static boolean tipShelf(LiveSite live, String fightId, String holeId, @Nullable ServerPlayer player) {
        Object stored = live.memory().get(memoryKey(fightId));
        if (!(stored instanceof HeistShow show)) return false;
        return show.tipShelf(holeId, player);
    }

    private static String memoryKey(String fightId) {
        return "fk_heist_" + fightId;
    }

    // ---- Testable core session ------------------------------------------------------------------

    /** One golden treasure tracked by a {@link Session}. */
    static final class Treasure {
        final int index;
        final String key;
        final Vec3 plinthPos;
        State state = State.ON_PLINTH;
        @Nullable UUID carrierId;
        Vec3 pos;

        Treasure(int index, String key, Vec3 plinthPos) {
            this.index = index;
            this.key = key;
            this.plinthPos = plinthPos;
            this.pos = plinthPos;
        }
    }

    /**
     * Pure heist state machine (treasures, thieves, blocked holes, drop/return/payout math).
     * Used directly by {@link HeistShow} in runs and exercised in {@link FindersKeepersGameTests}.
     */
    static final class Session {
        final Plan plan;
        final List<Treasure> treasures = new ArrayList<>();
        final Set<String> blockedHoles = new HashSet<>();
        final Map<UUID, Integer> thiefStun = new HashMap<>();
        @Nullable Listener listener;

        interface Listener {
            default void onStolen(Treasure t, Entity thief) {}
            default void onDropped(Treasure t, Entity thief) {}
            default void onReturned(Treasure t, @Nullable ServerPlayer player) {}
            default void onLost(Treasure t) {}
        }

        Session(Plan plan) {
            this.plan = plan;
            Vec3 center = Vec3.atBottomCenterOf(plan.plinth());
            for (int i = 0; i < TREASURE_KEYS.size(); i++) {
                treasures.add(new Treasure(i, TREASURE_KEYS.get(i), center.add(PLINTH_OFFSETS[i])));
            }
        }

        void registerThief(UUID id) {
            BY_THIEF.put(id, this);
        }

        void unregisterThief(UUID id) {
            BY_THIEF.remove(id, this);
            thiefStun.remove(id);
        }

        void dispose() {
            BY_THIEF.values().removeIf(s -> s == this);
            thiefStun.clear();
        }

        @Nullable Treasure carriedBy(UUID thiefId) {
            for (Treasure t : treasures) {
                if (t.state == State.CARRIED && thiefId.equals(t.carrierId)) return t;
            }
            return null;
        }

        /** Makes {@code thief} steal {@code treasure} if it is available. */
        boolean steal(Entity thief, Treasure treasure) {
            if (treasure.state != State.ON_PLINTH && treasure.state != State.DROPPED) return false;
            if (carriedBy(thief.getUUID()) != null) return false;
            treasure.state = State.CARRIED;
            treasure.carrierId = thief.getUUID();
            registerThief(thief.getUUID());
            if (listener != null) listener.onStolen(treasure, thief);
            return true;
        }

        /** Called when a tagged thief takes damage (or dies): drops its carried treasure immediately. */
        boolean onThiefDamaged(Entity thief) {
            Treasure carried = carriedBy(thief.getUUID());
            if (carried == null) return false;
            carried.state = State.DROPPED;
            carried.carrierId = null;
            // Keep drop pos at floor height where the thief stood (in local coords if listener overrides, else entity pos).
            carried.pos = new Vec3(carried.pos.x, plan.plinth().getY() + 0.55, carried.pos.z);
            thiefStun.put(thief.getUUID(), THIEF_STUN_TICKS);
            if (listener != null) listener.onDropped(carried, thief);
            return true;
        }

        /** Returns any dropped treasures within {@link #RETURN_RADIUS} (horizontal) of {@code localPos}. */
        int returnNear(Vec3 localPos, @Nullable ServerPlayer player) {
            int returned = 0;
            for (Treasure t : treasures) {
                if (t.state != State.DROPPED) continue;
                double dx = t.pos.x - localPos.x;
                double dz = t.pos.z - localPos.z;
                if (dx * dx + dz * dz <= RETURN_RADIUS * RETURN_RADIUS) {
                    t.state = State.ON_PLINTH;
                    t.pos = t.plinthPos;
                    returned++;
                    if (listener != null) listener.onReturned(t, player);
                }
            }
            return returned;
        }

        /** Marks a treasure as lost when a carrying thief reaches an unblocked wall hole. */
        boolean lose(Treasure treasure) {
            if (treasure.state == State.LOST) return false;
            treasure.state = State.LOST;
            treasure.carrierId = null;
            if (listener != null) listener.onLost(treasure);
            return true;
        }

        /** Marks a wall hole blocked by a tipped shelf. Returns true if it was previously open. */
        boolean blockHole(String holeId) {
            for (Hole h : plan.holes()) {
                if (h.id().equals(holeId)) return blockedHoles.add(holeId);
            }
            return false;
        }

        boolean isHoleBlocked(String holeId) {
            return blockedHoles.contains(holeId);
        }

        List<Hole> unblockedHoles() {
            List<Hole> out = new ArrayList<>();
            for (Hole h : plan.holes()) {
                if (!blockedHoles.contains(h.id())) out.add(h);
            }
            return out;
        }

        @Nullable Hole nearestUnblockedHole(Vec3 localFrom) {
            Hole best = null;
            double bestDist = Double.MAX_VALUE;
            for (Hole h : plan.holes()) {
                if (blockedHoles.contains(h.id())) continue;
                double d = localFrom.distanceToSqr(Vec3.atCenterOf(h.pos()));
                if (d < bestDist) {
                    bestDist = d;
                    best = h;
                }
            }
            return best;
        }

        @Nullable Treasure nearestStealable(Vec3 localFrom) {
            Treasure best = null;
            double bestDist = Double.MAX_VALUE;
            for (Treasure t : treasures) {
                if (t.state != State.ON_PLINTH && t.state != State.DROPPED) continue;
                double d = localFrom.distanceToSqr(t.pos);
                if (d < bestDist) {
                    bestDist = d;
                    best = t;
                }
            }
            return best;
        }

        int savedCount() {
            int n = 0;
            for (Treasure t : treasures) if (t.state != State.LOST) n++;
            return n;
        }

        int bonusTokens() {
            return savedCount() * TOKENS_PER_SAVED;
        }
    }

    // ---- Live show inside a run -----------------------------------------------------------------

    private static final class HeistShow extends Show implements Session.Listener {
        private final Plan plan;
        private final Session session;
        private final Map<Integer, Entity> blockDisplays = new HashMap<>();
        private final Map<Integer, Entity> nameDisplays = new HashMap<>();
        private final List<Entity> thieves = new ArrayList<>();
        private int spawnCooldown = 40;
        private int holeCursor;
        private boolean cleared;

        HeistShow(LiveSite live, Plan plan) {
            super(live);
            this.plan = plan;
            this.session = new Session(plan);
            this.session.listener = this;
            // Restore tipped shelves and labels on run reload.
            for (Hole hole : plan.holes()) {
                if (hole.shelfStage() == null) continue;
                if (live.facts().has("shelf_tipped", plan.fightId() + "_" + hole.id())) {
                    session.blockHole(hole.id());
                    live.stage(hole.shelfStage());
                } else if (hole.tipLabelPos() != null) {
                    live.label(tipLabelId(hole), Component.translatable("killclaude.finders_keepers.tip_shelf"), 0xFFE6A3, Vec3.atCenterOf(hole.tipLabelPos()));
                }
            }
            spawnTreasureDisplays();
            if (live.isCleared(plan.fightId())) cleared = true;
        }

        private String tipLabelId(Hole hole) {
            return "fk_tip_" + plan.fightId() + "_" + hole.id();
        }

        private void spawnTreasureDisplays() {
            for (Treasure tr : session.treasures) {
                Entity block = spawnGoldBlock(tr);
                Entity name = spawnTreasureName(tr);
                if (block != null) blockDisplays.put(tr.index, block);
                if (name != null) nameDisplays.put(tr.index, name);
            }
        }

        private @Nullable Entity spawnGoldBlock(Treasure tr) {
            CompoundTag tag = new CompoundTag();
            tag.putString("id", "minecraft:block_display");
            tag.put("block_state", NbtUtils.writeBlockState(Blocks.GOLD_BLOCK.defaultBlockState()));
            CompoundTag light = new CompoundTag();
            light.putInt("sky", 15);
            light.putInt("block", 15);
            tag.put("brightness", light);
            tag.putFloat("view_range", 3f);
            Entity entity = site.spawnDisplay(tag, "fk_gold_" + plan.fightId() + "_" + tr.index, tr.pos);
            if (entity instanceof Display display) {
                DisplayAccess access = (DisplayAccess) display;
                float half = BLOCK_SCALE * 0.5f;
                access.killclaude$setTransformation(new Transformation(new Vector3f(-half, 0f, -half), new Quaternionf(), new Vector3f(BLOCK_SCALE), null));
                access.killclaude$setInterpolationDuration(0);
                access.killclaude$setInterpolationDelay(0);
            }
            return entity;
        }

        private @Nullable Entity spawnTreasureName(Treasure tr) {
            CompoundTag tag = new CompoundTag();
            tag.putString("id", "minecraft:text_display");
            Component text = Component.translatable("killclaude.finders_keepers.treasure." + tr.key).withStyle(s -> s.withColor(GOLD_COLOR));
            tag.putString("text", Component.Serializer.toJson(text, site.level.registryAccess()));
            tag.putString("billboard", "center");
            tag.putString("alignment", "center");
            tag.putInt("background", 0xEB1F1E1D);
            CompoundTag light = new CompoundTag();
            light.putInt("sky", 15);
            light.putInt("block", 15);
            tag.put("brightness", light);
            tag.putFloat("view_range", 3f);
            return site.spawnDisplay(tag, "fk_name_" + plan.fightId() + "_" + tr.index, tr.pos.add(0, 0.75, 0));
        }

        private void moveDisplays(Treasure tr, double bobY) {
            Vec3 world = site.site.world(tr.pos).add(0, bobY, 0);
            Entity block = blockDisplays.get(tr.index);
            if (block != null && !block.isRemoved()) block.setPos(world.x, world.y, world.z);
            Entity name = nameDisplays.get(tr.index);
            if (name != null && !name.isRemoved()) name.setPos(world.x, world.y + 0.72, world.z);
        }

        private void discardDisplays(int index) {
            Entity block = blockDisplays.remove(index);
            if (block != null) block.discard();
            Entity name = nameDisplays.remove(index);
            if (name != null) name.discard();
        }

        @Override
        protected boolean play() {
            if (cleared) return false;
            List<ServerPlayer> here = site.playersHere();
            if (here.isEmpty()) return false;
            if (!site.fighting(plan.fightId())) {
                // Idle gentle bob on plinth before the fight starts.
                double bob = Math.sin(t * 0.12) * 0.06;
                for (Treasure tr : session.treasures) {
                    if (tr.state == State.ON_PLINTH) moveDisplays(tr, bob);
                }
                return false;
            }

            // 1. Adopt or spawn thieves.
            if (plan.adoptFightTokens()) {
                adoptFightTokens();
            } else {
                tickDedicatedSpawner(here.size());
            }

            // 2. Tick tracked thieves.
            tickThieves();

            // 3. Tick dropped treasures (bob + player walk-over return).
            tickDropped(here);

            // 4. Keep plinth treasures gently bobbing.
            double bob = Math.sin(t * 0.12) * 0.06;
            for (Treasure tr : session.treasures) {
                if (tr.state == State.ON_PLINTH) moveDisplays(tr, bob);
            }
            return false;
        }

        private void adoptFightTokens() {
            AABB worldBox = site.site.world(plan.bounds());
            for (TokenEntity token : site.level.getEntitiesOfClass(TokenEntity.class, worldBox, e -> e.isAlive() && !e.getTags().contains(THIEF_TAG))) {
                token.addTag(THIEF_TAG);
                thieves.add(token);
                session.registerThief(token.getUUID());
            }
        }

        private void tickDedicatedSpawner(int partySize) {
            if (spawnCooldown > 0) {
                spawnCooldown--;
                return;
            }
            int alive = 0;
            for (Entity e : thieves) if (e.isAlive() && !e.isRemoved()) alive++;
            int limit = MAX_THIEVES_BASE + Math.max(0, partySize - 1);
            if (alive >= limit) return;
            List<Hole> open = session.unblockedHoles();
            if (open.isEmpty()) return;
            if (session.nearestStealable(Vec3.atCenterOf(plan.plinth())) == null) return;

            Hole hole = open.get(Math.floorMod(holeCursor++, open.size()));
            TokenEntity thief = EnemyEntities.TOKEN.get().create(site.level);
            if (thief == null) return;
            Vec3 spawnWorld = site.site.world(Vec3.atBottomCenterOf(hole.spawnPos()));
            thief.moveTo(spawnWorld.x, spawnWorld.y, spawnWorld.z, 0, 0);
            thief.addTag(Site.RUN_TAG);
            thief.addTag(THIEF_TAG);
            thief.addTag(EXTRA_THIEF_TAG);
            site.level.addFreshEntity(thief);
            thieves.add(thief);
            session.registerThief(thief.getUUID());
            site.sound(hole.pos(), SoundEvents.SILVERFISH_AMBIENT, 0.9f, 1.3f);
            spawnCooldown = THIEF_SPAWN_INTERVAL;
        }

        private void tickThieves() {
            Iterator<Entity> it = thieves.iterator();
            while (it.hasNext()) {
                Entity thief = it.next();
                if (thief.isRemoved() || !thief.isAlive()) {
                    Treasure carried = session.carriedBy(thief.getUUID());
                    if (carried != null) {
                        carried.pos = toLocal(thief.position()).add(0, 0.55, 0);
                        session.onThiefDamaged(thief);
                    }
                    session.unregisterThief(thief.getUUID());
                    it.remove();
                    continue;
                }
                UUID id = thief.getUUID();
                int stun = session.thiefStun.getOrDefault(id, 0);
                if (stun > 0) session.thiefStun.put(id, stun - 1);

                Vec3 localPos = toLocal(thief.position());
                Treasure carried = session.carriedBy(id);
                if (carried != null) {
                    // Carrying: never attack; walk toward nearest unblocked hole.
                    if (thief instanceof KcEnemyEntity kc) kc.distract(thief, 2);
                    carried.pos = localPos.add(0, 1.25, 0);
                    moveDisplays(carried, 0);
                    Hole exit = session.nearestUnblockedHole(localPos);
                    if (exit != null) {
                        steerToward(thief, site.site.world(Vec3.atBottomCenterOf(exit.spawnPos())), plan.thiefSpeed());
                        double dx = localPos.x - (exit.pos().getX() + 0.5);
                        double dz = localPos.z - (exit.pos().getZ() + 0.5);
                        if (dx * dx + dz * dz <= ESCAPE_RADIUS * ESCAPE_RADIUS) {
                            session.lose(carried);
                            discardDisplays(carried.index);
                        }
                    } else {
                        // All holes are blocked: thief stalls in place while still not attacking.
                        thief.setDeltaMovement(thief.getDeltaMovement().multiply(0.5, 1, 0.5));
                    }
                } else if (stun <= 0 && !session.unblockedHoles().isEmpty()) {
                    Treasure target = session.nearestStealable(localPos);
                    if (target != null) {
                        if (thief instanceof KcEnemyEntity kc) kc.distract(thief, 2);
                        steerToward(thief, site.site.world(target.pos), plan.thiefSpeed());
                        double dx = localPos.x - target.pos.x;
                        double dz = localPos.z - target.pos.z;
                        if (dx * dx + dz * dz <= STEAL_RADIUS * STEAL_RADIUS) {
                            session.steal(thief, target);
                        }
                    }
                }
            }
        }

        private final Map<UUID, Vec3> thiefWaypoints = new HashMap<>();

        private void steerToward(Entity entity, Vec3 targetWorld, double speed) {
            UUID id = entity.getUUID();
            Vec3 goal = thiefWaypoints.get(id);
            boolean needRefresh = goal == null || t % 5 == 0 || entity.position().distanceToSqr(goal) < 0.36;
            if (needRefresh) {
                goal = targetWorld;
                if (entity instanceof TokenEntity mob) {
                    Path path = mob.getNavigation().createPath(BlockPos.containing(targetWorld), 0);
                    if (path != null && !path.isDone() && path.getNodeCount() > 1) {
                        goal = path.getEntityPosAtNode(mob, Math.min(1, path.getNodeCount() - 1));
                    }
                }
                thiefWaypoints.put(id, goal);
            }
            double dx = goal.x - entity.getX();
            double dz = goal.z - entity.getZ();
            double dist = Math.hypot(dx, dz);
            if (dist < 0.08) return;
            double vx = (dx / dist) * speed;
            double vz = (dz / dist) * speed;
            Vec3 dm = entity.getDeltaMovement();
            entity.setDeltaMovement(vx, dm.y, vz);
            float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0f;
            entity.setYRot(yaw);
            entity.setYBodyRot(yaw);
            entity.setYHeadRot(yaw);
        }

        private void tickDropped(List<ServerPlayer> here) {
            double bob = Math.sin(t * 0.18) * 0.12;
            for (Treasure tr : session.treasures) {
                if (tr.state == State.DROPPED) moveDisplays(tr, bob);
            }
            for (ServerPlayer player : here) {
                if (player.isSpectator() || !player.isAlive()) continue;
                session.returnNear(toLocal(player.position()), player);
            }
        }

        boolean tipShelf(String holeId, @Nullable ServerPlayer player) {
            Hole target = null;
            for (Hole h : plan.holes()) if (h.id().equals(holeId)) target = h;
            if (target == null || target.shelfStage() == null) return false;
            if (!session.blockHole(holeId)) return false;
            site.facts().mark("shelf_tipped", plan.fightId() + "_" + holeId);
            site.stage(target.shelfStage());
            site.hide(tipLabelId(target));
            site.sound(target.pos(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 1.0f, 0.85f);
            particles(ParticleTypes.CLOUD, Vec3.atCenterOf(target.pos()), 12, 0.6, 0.04);
            Component msg = Component.translatable("killclaude.finders_keepers.shelf_tipped").withStyle(ChatFormatting.YELLOW);
            site.playersHere().forEach(p -> p.sendSystemMessage(msg));
            return true;
        }

        void onClear() {
            if (cleared) return;
            cleared = true;
            // Clean up dedicated thieves and return any carried/dropped treasures to the plinth.
            for (Entity thief : List.copyOf(thieves)) {
                session.unregisterThief(thief.getUUID());
                if (thief.getTags().contains(EXTRA_THIEF_TAG) && !thief.isRemoved()) {
                    particles(ParticleTypes.POOF, toLocal(thief.position()).add(0, 0.5, 0), 8, 0.3, 0.03);
                    thief.discard();
                }
            }
            thieves.clear();
            for (Treasure tr : session.treasures) {
                if (tr.state == State.CARRIED || tr.state == State.DROPPED) {
                    tr.state = State.ON_PLINTH;
                    tr.carrierId = null;
                    tr.pos = tr.plinthPos;
                    moveDisplays(tr, 0);
                }
            }
            if (!site.facts().mark("fk_paid", plan.fightId())) return;
            int saved = session.savedCount();
            if (saved > 0) {
                int payout = session.bonusTokens();
                site.run.pay(RunEvent.Pay.ROOM, payout,
                        Component.translatable("killclaude.finders_keepers.saved_reason", saved, TREASURE_KEYS.size()));
                site.sound(plan.plinth(), SoundEvents.PLAYER_LEVELUP, 0.9f, 1.2f);
            } else {
                Component msg = Component.translatable("killclaude.finders_keepers.all_lost").withStyle(ChatFormatting.GRAY);
                site.playersHere().forEach(p -> p.sendSystemMessage(msg));
            }
        }

        private Vec3 toLocal(Vec3 worldPos) {
            return worldPos.subtract(site.site.origin.getX(), site.site.origin.getY(), site.site.origin.getZ());
        }

        // ---- Session.Listener feedback ----------------------------------------------------------

        @Override
        public void onStolen(Treasure tr, Entity thief) {
            tr.pos = toLocal(thief.position()).add(0, 1.25, 0);
            moveDisplays(tr, 0);
            site.sound(BlockPos.containing(tr.pos), SoundEvents.ITEM_PICKUP, 1.0f, 0.8f);
            Component name = Component.translatable("killclaude.finders_keepers.treasure." + tr.key);
            Component msg = Component.translatable("killclaude.finders_keepers.stolen", name).withStyle(ChatFormatting.GOLD);
            site.playersHere().forEach(p -> p.sendSystemMessage(msg));
        }

        @Override
        public void onDropped(Treasure tr, Entity thief) {
            tr.pos = new Vec3(toLocal(thief.position()).x, plan.plinth().getY() + 0.55, toLocal(thief.position()).z);
            moveDisplays(tr, 0);
            site.sound(BlockPos.containing(tr.pos), SoundEvents.ANVIL_LAND, 0.5f, 1.6f);
            particles(ParticleTypes.HAPPY_VILLAGER, tr.pos, 6, 0.3, 0.02);
            Component name = Component.translatable("killclaude.finders_keepers.treasure." + tr.key);
            Component msg = Component.translatable("killclaude.finders_keepers.dropped", name).withStyle(s -> s.withColor(DROPPED_COLOR));
            site.playersHere().forEach(p -> p.sendSystemMessage(msg));
        }

        @Override
        public void onReturned(Treasure tr, @Nullable ServerPlayer player) {
            moveDisplays(tr, 0);
            site.sound(plan.plinth(), SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f, 1.35f);
            particles(ParticleTypes.END_ROD, tr.plinthPos, 8, 0.25, 0.03);
            Component name = Component.translatable("killclaude.finders_keepers.treasure." + tr.key);
            Component msg = Component.translatable("killclaude.finders_keepers.returned", name).withStyle(ChatFormatting.GREEN);
            if (player != null) player.sendSystemMessage(msg);
        }

        @Override
        public void onLost(Treasure tr) {
            site.sound(plan.plinth(), SoundEvents.VILLAGER_NO, 0.9f, 0.9f);
            Component name = Component.translatable("killclaude.finders_keepers.treasure." + tr.key);
            Component msg = Component.translatable("killclaude.finders_keepers.lost", name).withStyle(ChatFormatting.RED);
            site.playersHere().forEach(p -> p.sendSystemMessage(msg));
        }

        @Override
        public void end() {
            super.end();
            session.dispose();
            for (Entity thief : thieves) {
                if (thief.getTags().contains(EXTRA_THIEF_TAG) && !thief.isRemoved()) thief.discard();
            }
            thieves.clear();
            for (int idx : List.copyOf(blockDisplays.keySet())) discardDisplays(idx);
            for (int idx : List.copyOf(nameDisplays.keySet())) discardDisplays(idx);
            for (Hole h : plan.holes()) site.hide(tipLabelId(h));
        }
    }
}
