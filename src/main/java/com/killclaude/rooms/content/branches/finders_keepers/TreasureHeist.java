package com.killclaude.rooms.content.branches.finders_keepers;

import com.killclaude.director.Economy;
import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EvictorEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Show;
import com.killclaude.run.RunEvent;
import com.killclaude.run.save.Facts;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The treasure-heist mechanic of Finders Keepers (docs/layers/cache/README.md §7c):
 * five {@link GoldenThings} item entities rest on a low dark central plinth. {@link EvictorEntity}
 * thieves emerge from wall holes, pick one up via {@link EvictorEntity#steal}, and carry it overhead
 * toward the nearest unblocked hole. Hitting an Evictor makes it drop the item; a player walking over
 * a dropped item triggers {@link ItemEntityPickupEvent.Pre}, which cancels bag pickup and teleports
 * the golden thing back to its plinth slot. On room clear, each saved treasure pays Tokens scaled by
 * {@link Economy#pay}. Lost treasures persist in {@link Facts} across leaving and returning.
 *
 * <p>Server thread only.
 */
public final class TreasureHeist {
    private TreasureHeist() {}

    /** Tag on every Evictor thief controlled by Finders Keepers. */
    public static final String THIEF_TAG = "kc_fk_thief";
    /** Tag on every GoldenThings ItemEntity owned by a heist room; scopes the pickup listener strictly to this branch. */
    public static final String GOLDEN_TAG = "kc_fk_golden";

    /** Base bonus Tokens per saved treasure on layer 1 (scaled by {@link Economy#pay}: 5 on L1, 8 on L2). */
    public static final int BASE_TOKENS_PER_SAVED = 5;
    /** Ticks between Evictor thief spawns in Room 2. */
    public static final int THIEF_SPAWN_INTERVAL = 140;
    /** Base simultaneous Evictor thieves in Room 2 for one player; scales +1 per extra party member. */
    public static final int MAX_THIEVES_BASE = 1;

    /** Minimum squared distance from a treasure's plinth slot to consider it dropped on the floor. */
    private static final double OFF_PLINTH_DIST_SQ = 0.75 * 0.75;

    /** Positions of the 5 golden things on a 3x3 low slab plinth, relative to the plinth centre block bottom. */
    private static final Vec3[] PLINTH_OFFSETS = {
            new Vec3(0.0, 0.55, -0.75),
            new Vec3(0.75, 0.55, -0.25),
            new Vec3(0.45, 0.55, 0.70),
            new Vec3(-0.45, 0.55, 0.70),
            new Vec3(-0.75, 0.55, -0.25)
    };

    /** One wall hole that Evictors emerge from and flee into. */
    public record Hole(String id, BlockPos pos, BlockPos spawnPos, @Nullable String shelfStage) {}

    /** Authored heist setup for one room. */
    public record Plan(String fightId, AABB bounds, BlockPos plinth, List<Hole> holes, boolean onePerHole) {}

    /** Tracked golden item binding for {@link ItemEntityPickupEvent.Pre}. */
    private record TrackedItem(Vec3 plinthWorldPos, Runnable onReturned) {
        void returnIfOffPlinth(ItemEntity item) {
            if (item.position().distanceToSqr(plinthWorldPos) <= OFF_PLINTH_DIST_SQ) return;
            item.setPos(plinthWorldPos.x, plinthWorldPos.y, plinthWorldPos.z);
            item.setDeltaMovement(Vec3.ZERO);
            item.setPickUpDelay(0);
            item.hasImpulse = true;
            onReturned.run();
        }
    }

    /** Active heist golden items by entity UUID, for {@link ItemEntityPickupEvent.Pre}. */
    private static final Map<UUID, TrackedItem> BY_ITEM = new HashMap<>();
    private static boolean initialized;

    /** Registers the branch-scoped item pickup listener. Safe to call more than once. */
    public static void init() {
        if (initialized) return;
        initialized = true;
        NeoForge.EVENT_BUS.addListener(TreasureHeist::onItemPickup);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> BY_ITEM.clear());
    }

    private static void onItemPickup(ItemEntityPickupEvent.Pre event) {
        ItemEntity item = event.getItemEntity();
        if (item.level().isClientSide() || !item.getTags().contains(GOLDEN_TAG)) return;
        // Golden things must never land in a player's bag.
        event.setCanPickup(TriState.FALSE);
        if (item.hasPickUpDelay()) return;
        TrackedItem tracked = BY_ITEM.get(item.getUUID());
        if (tracked != null) tracked.returnIfOffPlinth(item);
    }

    /** Package-private registration helper used by {@link HeistShow} and {@link FindersKeepersGameTests}. */
    static void trackGoldenItem(ItemEntity item, Vec3 plinthWorldPos, Runnable onReturned) {
        item.addTag(GOLDEN_TAG);
        item.setPickUpDelay(0);
        BY_ITEM.put(item.getUUID(), new TrackedItem(plinthWorldPos, onReturned));
    }

    static void untrackGoldenItem(ItemEntity item) {
        BY_ITEM.remove(item.getUUID());
    }

    /** Fact kind used to persist lost treasure indices per room. */
    static String lostFactKind(String fightId) {
        return "fk_lost_" + fightId;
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

    /** Tips a shelf beside a hole, shutting that hole and lifting any previously tipped shelf. */
    public static boolean tipShelf(LiveSite live, String fightId, String holeId, @Nullable ServerPlayer player) {
        Object stored = live.memory().get(memoryKey(fightId));
        if (!(stored instanceof HeistShow show)) return false;
        return show.tipShelf(holeId);
    }

    private static String memoryKey(String fightId) {
        return "fk_heist_" + fightId;
    }

    // ---- Testable core session ------------------------------------------------------------------

    /** One golden treasure tracked by a {@link Session}. */
    static final class Treasure {
        final int index;
        final Vec3 plinthPos;
        boolean lost;

        Treasure(int index, Vec3 plinthPos) {
            this.index = index;
            this.plinthPos = plinthPos;
        }
    }

    /**
     * Pure heist state machine (lost-treasure persistence, mutual-exclusion shelf tipping, and Economy payout).
     * Used directly by {@link HeistShow} in runs and exercised in {@link FindersKeepersGameTests}.
     */
    static final class Session {
        final Plan plan;
        final List<Treasure> treasures = new ArrayList<>();
        private @Nullable String blockedHole;

        Session(Plan plan) {
            this.plan = plan;
            Vec3 center = Vec3.atBottomCenterOf(plan.plinth());
            for (int i = 0; i < GoldenThings.ALL.size(); i++) {
                treasures.add(new Treasure(i, center.add(PLINTH_OFFSETS[i])));
            }
        }

        /** Restores previously lost treasures from saved run facts so lost items stay lost on re-entry. */
        void restoreLost(Facts.Place facts) {
            String kind = lostFactKind(plan.fightId());
            for (Treasure t : treasures) {
                if (facts.has(kind, String.valueOf(t.index))) t.lost = true;
            }
        }

        /** Marks a treasure as lost and persists its index in {@code facts}. */
        boolean markLost(Treasure treasure, @Nullable Facts.Place facts) {
            if (treasure.lost) return false;
            treasure.lost = true;
            if (facts != null) facts.mark(lostFactKind(plan.fightId()), String.valueOf(treasure.index));
            return true;
        }

        /**
         * Tips the shelf for {@code holeId}, blocking that hole and lifting any other tipped shelf
         * so both holes are never shut at once.
         *
         * @return true if the blocked hole changed
         */
        boolean tipHole(String holeId) {
            Hole target = findHole(holeId);
            if (target == null) return false;
            if (holeId.equals(blockedHole)) return false;
            blockedHole = holeId;
            return true;
        }

        @Nullable String blockedHole() {
            return blockedHole;
        }

        boolean isHoleBlocked(String holeId) {
            return holeId.equals(blockedHole);
        }

        @Nullable Hole findHole(String holeId) {
            for (Hole h : plan.holes()) {
                if (h.id().equals(holeId)) return h;
            }
            return null;
        }

        List<Hole> unblockedHoles() {
            List<Hole> out = new ArrayList<>();
            for (Hole h : plan.holes()) {
                if (!h.id().equals(blockedHole)) out.add(h);
            }
            return out;
        }

        int savedCount() {
            int n = 0;
            for (Treasure t : treasures) if (!t.lost) n++;
            return n;
        }

        int bonusTokens(int layer) {
            return savedCount() * Economy.pay(BASE_TOKENS_PER_SAVED, layer);
        }
    }

    // ---- Live show inside a run -----------------------------------------------------------------

    private static final class HeistShow extends Show {
        private final Plan plan;
        private final Session session;
        private final Map<Integer, ItemEntity> items = new HashMap<>();
        private final Map<UUID, Treasure> itemToTreasure = new HashMap<>();
        private final List<EvictorEntity> thieves = new ArrayList<>();
        private final Map<UUID, Boolean> wasCarrying = new HashMap<>();
        private int spawnCooldown = 40;
        private int holeCursor;
        private boolean spawnedInitial;
        private boolean cleared;

        HeistShow(LiveSite live, Plan plan) {
            super(live);
            this.plan = plan;
            this.session = new Session(plan);
            this.session.restoreLost(live.facts());

            // Restore at most one tipped shelf on reload.
            for (Hole hole : plan.holes()) {
                if (hole.shelfStage() == null) continue;
                if (live.facts().has("shelf_tipped", plan.fightId() + "_" + hole.id())) {
                    session.tipHole(hole.id());
                    live.stage(hole.shelfStage());
                    break;
                }
            }
            spawnGoldenThings();
            if (live.isCleared(plan.fightId())) cleared = true;
        }

        private void spawnGoldenThings() {
            for (Treasure tr : session.treasures) {
                if (tr.lost) continue;
                Vec3 worldPos = site.site.world(tr.plinthPos);
                ItemEntity item = GoldenThings.put(site.level, GoldenThings.ALL.get(tr.index).get(), worldPos);
                item.addTag(Site.RUN_TAG);
                trackGoldenItem(item, worldPos, () -> onTreasureReturned(tr));
                items.put(tr.index, item);
                itemToTreasure.put(item.getUUID(), tr);
            }
        }

        private List<Vec3> unblockedWorldHoles() {
            List<Vec3> out = new ArrayList<>();
            for (Hole h : session.unblockedHoles()) {
                out.add(site.site.world(Vec3.atBottomCenterOf(h.pos())));
            }
            return out;
        }

        private void updateEvictorHoles() {
            List<Vec3> worldHoles = unblockedWorldHoles();
            for (EvictorEntity thief : thieves) {
                if (!thief.isRemoved() && thief.isAlive()) {
                    UUID thiefId = thief.getUUID();
                    thief.steal(worldHoles, thing -> onEvictorEscaped(thiefId, thing));
                }
            }
        }

        private void spawnEvictorAt(Hole hole) {
            EvictorEntity thief = EnemyEntities.EVICTOR.get().create(site.level);
            if (thief == null) return;
            Vec3 spawnWorld = site.site.world(Vec3.atBottomCenterOf(hole.spawnPos()));
            thief.moveTo(spawnWorld.x, spawnWorld.y, spawnWorld.z, 0, 0);
            thief.addTag(Site.RUN_TAG);
            thief.addTag(THIEF_TAG);
            UUID thiefId = thief.getUUID();
            thief.steal(unblockedWorldHoles(), thing -> onEvictorEscaped(thiefId, thing));
            site.level.addFreshEntity(thief);
            thieves.add(thief);
            wasCarrying.put(thiefId, false);
            site.sound(hole.pos(), SoundEvents.SILVERFISH_AMBIENT, 0.9f, 1.3f);
        }

        @Override
        protected boolean play() {
            if (cleared) return false;
            List<ServerPlayer> here = site.playersHere();
            if (here.isEmpty()) return false;
            if (!site.fighting(plan.fightId())) return false;

            if (plan.onePerHole()) {
                if (!spawnedInitial) {
                    spawnedInitial = true;
                    for (Hole hole : session.unblockedHoles()) spawnEvictorAt(hole);
                }
            } else {
                tickDedicatedSpawner(here.size());
            }

            tickThieves();
            return false;
        }

        private void tickDedicatedSpawner(int partySize) {
            if (spawnCooldown > 0) {
                spawnCooldown--;
                return;
            }
            int alive = 0;
            for (EvictorEntity e : thieves) if (e.isAlive() && !e.isRemoved()) alive++;
            int limit = MAX_THIEVES_BASE + Math.max(0, partySize - 1);
            if (alive >= limit) return;
            if (session.savedCount() <= 0) return;
            List<Hole> open = session.unblockedHoles();
            if (open.isEmpty()) return;

            Hole hole = open.get(Math.floorMod(holeCursor++, open.size()));
            spawnEvictorAt(hole);
            spawnCooldown = THIEF_SPAWN_INTERVAL;
        }

        private void tickThieves() {
            Iterator<EvictorEntity> it = thieves.iterator();
            while (it.hasNext()) {
                EvictorEntity thief = it.next();
                UUID id = thief.getUUID();
                boolean prev = wasCarrying.getOrDefault(id, false);
                if (thief.isRemoved() || !thief.isAlive()) {
                    // If the thief died while carrying (not escaped), play the drop clatter.
                    if (prev && wasCarrying.containsKey(id)) {
                        playDropFeedback(toLocal(thief.position()));
                    }
                    wasCarrying.remove(id);
                    it.remove();
                    continue;
                }
                boolean now = thief.isCarrying();
                if (!prev && now) {
                    site.sound(BlockPos.containing(toLocal(thief.position())), SoundEvents.NOTE_BLOCK_PLING.value(), 0.9f, 1.5f);
                } else if (prev && !now) {
                    playDropFeedback(toLocal(thief.position()));
                }
                wasCarrying.put(id, now);
            }
        }

        private void playDropFeedback(Vec3 localPos) {
            site.sound(BlockPos.containing(localPos), SoundEvents.ANVIL_LAND, 0.45f, 1.7f);
            particles(ParticleTypes.HAPPY_VILLAGER, localPos.add(0, 0.5, 0), 6, 0.3, 0.02);
        }

        private void onTreasureReturned(Treasure tr) {
            site.sound(plan.plinth(), SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f, 1.35f);
            particles(ParticleTypes.END_ROD, tr.plinthPos, 8, 0.25, 0.03);
        }

        private void onEvictorEscaped(UUID thiefId, ItemEntity thing) {
            // Remove from wasCarrying first so tickThieves does not treat the escape as a drop.
            wasCarrying.remove(thiefId);
            untrackGoldenItem(thing);
            Treasure tr = itemToTreasure.remove(thing.getUUID());
            if (tr != null) {
                items.remove(tr.index);
                if (session.markLost(tr, site.facts())) {
                    site.sound(plan.plinth(), SoundEvents.VILLAGER_NO, 0.9f, 0.9f);
                }
            }
        }

        boolean tipShelf(String holeId) {
            Hole target = session.findHole(holeId);
            if (target == null || target.shelfStage() == null) return false;
            String previous = session.blockedHole();
            if (!session.tipHole(holeId)) return false;

            // Lift the other shelf back up so at most one hole is ever shut.
            if (previous != null) {
                Hole prevHole = session.findHole(previous);
                if (prevHole != null && prevHole.shelfStage() != null) {
                    site.unstage(prevHole.shelfStage());
                    site.facts().set("shelf_tipped", plan.fightId() + "_" + prevHole.id(), 0);
                }
            }

            site.stage(target.shelfStage());
            site.facts().mark("shelf_tipped", plan.fightId() + "_" + holeId);
            site.sound(target.pos(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 1.0f, 0.85f);
            particles(ParticleTypes.CLOUD, Vec3.atCenterOf(target.pos()), 12, 0.6, 0.04);
            updateEvictorHoles();
            return true;
        }

        void onClear() {
            if (cleared) return;
            cleared = true;
            for (EvictorEntity thief : List.copyOf(thieves)) {
                if (!thief.isRemoved()) {
                    particles(ParticleTypes.POOF, toLocal(thief.position()).add(0, 0.5, 0), 8, 0.3, 0.03);
                    thief.discard();
                }
            }
            thieves.clear();
            wasCarrying.clear();

            // Return any remaining golden things neatly to their plinth slots.
            for (Treasure tr : session.treasures) {
                if (tr.lost) continue;
                ItemEntity item = items.get(tr.index);
                if (item != null && !item.isRemoved()) {
                    Vec3 worldPos = site.site.world(tr.plinthPos);
                    item.setPos(worldPos.x, worldPos.y, worldPos.z);
                    item.setDeltaMovement(Vec3.ZERO);
                    item.setPickUpDelay(0);
                    item.hasImpulse = true;
                }
            }

            if (!site.facts().mark("fk_paid", plan.fightId())) return;
            int saved = session.savedCount();
            if (saved > 0) {
                int payout = session.bonusTokens(site.run.layer());
                site.run.pay(RunEvent.Pay.ROOM, payout,
                        Component.translatable("killclaude.finders_keepers.saved_reason", saved, GoldenThings.ALL.size()));
                site.sound(plan.plinth(), SoundEvents.PLAYER_LEVELUP, 0.9f, 1.2f);
            } else {
                site.sound(plan.plinth(), SoundEvents.VILLAGER_NO, 0.9f, 0.8f);
            }
        }

        private Vec3 toLocal(Vec3 worldPos) {
            return worldPos.subtract(site.site.origin.getX(), site.site.origin.getY(), site.site.origin.getZ());
        }

        @Override
        public void end() {
            super.end();
            for (EvictorEntity thief : thieves) {
                if (!thief.isRemoved()) thief.discard();
            }
            thieves.clear();
            wasCarrying.clear();
            for (ItemEntity item : items.values()) {
                untrackGoldenItem(item);
                if (!item.isRemoved()) item.discard();
            }
            items.clear();
            itemToTreasure.clear();
        }
    }
}
