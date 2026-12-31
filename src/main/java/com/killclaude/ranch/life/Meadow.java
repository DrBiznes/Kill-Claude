package com.killclaude.ranch.life;

import com.killclaude.KillClaude;
import com.killclaude.meta.Profiles;
import com.killclaude.ranch.Building;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.rooms.content.hub.RanchSites;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Subagents;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One ranch with everybody's pets on it, on the server (docs/RANCH.md §7, §9): who is out and who naps, what each is doing, and which places are
 * taken. It exists while somebody is near ({@link Meadows}). Tests make one of their own.
 */
public final class Meadow {
    /** Ticks between two looks at who has something to do. */
    private static final int EVERY = 10;
    /** Whoever comes back sooner than this has been told everything. */
    private static final int AWAY = 20 * 45;
    /** One of those who sleep changes places with one who is up. */
    private static final int SHIFT = 20 * 100;
    /** Between two rare moments, and as much again at most. */
    private static final int RARE = 20 * 60 * 5;

    public final ServerLevel level;
    public final RandomSource random = RandomSource.create();
    private final Vec3 origin;
    private final ToIntFunction<Building> levels;

    private final Map<Shares.Who, HomePet> pets = new LinkedHashMap<>();
    private final List<Activity> going = new ArrayList<>();
    private final Map<String, Activity> places = new HashMap<>();
    private final Map<Idea, Integer> restsUntil = new HashMap<>();

    /** Where nobody runs about, in level coordinates, and of that what nobody walks through either, in the world's. */
    private List<AABB> taken = List.of(), shut = List.of();
    private int[] stands = {};

    private Map<UUID, Herd> herds = Map.of();
    private Map<UUID, Gear> gears = Map.of();
    private final Set<Shares.Who> first = new HashSet<>();
    /** The one with each player, and where it was last. */
    private final Map<UUID, With> with = new HashMap<>();
    private final Map<UUID, Integer> leftAt = new HashMap<>();
    private final Set<UUID> here = new HashSet<>();

    private boolean opened, closed;
    private int ticks, talkAt, ideaAt, rareAt, shiftAt, looks, everythingUntil;
    private long nanos;

    public final Ball ball;
    public final Seesaw seesaw;
    public final Barrel barrel;
    public final Swing swing;

    private record With(String key, @Nullable Vec3 at) {}

    /** @param origin where the level coordinates of {@code rooms/content/hub} begin @param levels which level of each building stands there */
    public Meadow(ServerLevel level, Vec3 origin, ToIntFunction<Building> levels) {
        this.level = level;
        this.origin = origin;
        this.levels = levels;
        ball = new Ball(this);
        seesaw = new Seesaw(this);
        barrel = new Barrel(this);
        swing = new Swing(this);
        rareAt = RARE / 2 + random.nextInt(RARE);
        shiftAt = SHIFT;
    }

    // ---- Where things are ---------------------------------------------------------------------------

    /** Level coordinates, as in {@link HubRanch} and {@link RanchSites}, in the world. */
    public Vec3 world(Vec3 at) {
        return at.add(origin);
    }

    public Vec3 local(Vec3 world) {
        return world.subtract(origin);
    }

    public int stands(Building building) {
        return levels.applyAsInt(building);
    }

    public int ticks() {
        return ticks;
    }

    /** Whether one can run about there: on the meadow, off everything that stands on it. In the world's coordinates. */
    public boolean free(Vec3 world) {
        Vec3 at = local(world);
        return Math.hypot(at.x - HubRanch.MIDDLE.x, at.z - HubRanch.MIDDLE.z) < HubRanch.RUN && Math.abs(at.y - HubRanch.MIDDLE.y) < 1.5
                && taken.stream().noneMatch(box -> box.contains(at.x, HubRanch.MIDDLE.y + 0.5, at.z));
    }

    /** Somewhere on the meadow, with nothing in between if somebody wants to run there. */
    public Vec3 spot(@Nullable Vec3 from) {
        Vec3 at = world(HubRanch.MIDDLE);
        for (int i = 0; i < 24; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(random.nextDouble()) * HubRanch.RUN;
            at = world(HubRanch.MIDDLE).add(Math.cos(a) * r, 0, Math.sin(a) * r);
            if (free(at) && (from == null || straight(from, at))) return at;
        }
        for (int i = 0; i < 200 && !free(at); i++) at = world(HubRanch.MIDDLE).add((random.nextDouble() - 0.5) * 2 * HubRanch.RUN, 0, (random.nextDouble() - 0.5) * 2 * HubRanch.RUN);
        return at;
    }

    /** The nearest height near that point where one can stand, for {@code RanchSpots} off the meadow. The point itself if there is none. */
    public Vec3 floor(Vec3 world) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
        for (int off : new int[] {0, 1, -1, 2, -2, 3, -3}) {
            at.set(world.x, Math.floor(world.y) + off, world.z);
            var here = level.getBlockState(at).getCollisionShape(level, at);
            double high = here.isEmpty() ? 0 : here.max(net.minecraft.core.Direction.Axis.Y);
            if (high > 0.9 || !level.getBlockState(at.above()).getCollisionShape(level, at.above()).isEmpty()) continue;
            if (high > 0) return new Vec3(world.x, at.getY() + high, world.z);
            var under = level.getBlockState(at.below()).getCollisionShape(level, at.below());
            if (!under.isEmpty()) return new Vec3(world.x, at.getY() - 1 + under.max(net.minecraft.core.Direction.Axis.Y), world.z);
        }
        return world;
    }

    /** Whether one can simply run from here to there over the grass. */
    boolean straight(Vec3 from, Vec3 to) {
        double y = HubRanch.MIDDLE.y + 0.5;
        Vec3 a = local(from), b = local(to);
        if (Math.abs(a.y - HubRanch.MIDDLE.y) > 1 || Math.abs(b.y - HubRanch.MIDDLE.y) > 1 || !free(from) || !free(to)) return false;
        Vec3 c = new Vec3(a.x, y, a.z), d = new Vec3(b.x, y, b.z);
        for (AABB box : taken) if (box.inflate(0.4, 2, 0.4).clip(c, d).isPresent()) return false;
        return true;
    }

    /** Whether the way of this one may not lead through that block: a play thing, unless it is going there or comes from there. */
    boolean shut(int x, int y, int z, HomePet pet) {
        for (AABB box : shut) {
            if (!box.contains(x + 0.5, y + 0.5, z + 0.5) || box.contains(pet.position().add(0, 0.3, 0))) continue;
            if (pet.goal() == null || !box.contains(pet.goal().add(0, 0.3, 0))) return true;
        }
        return false;
    }

    /** Whether one of them may look for a way in this tick. A search over the whole ranch is the dearest thing here. */
    boolean mayLook() {
        return looks++ < 1;
    }

    // ---- Who is here ----------------------------------------------------------------------------------

    public Collection<HomePet> pets() {
        return Collections.unmodifiableCollection(pets.values());
    }

    public @Nullable HomePet pet(Shares.Who who) {
        return pets.get(who);
    }

    /** Those that are up and have nothing to do. */
    public List<HomePet> idle(Predicate<HomePet> which) {
        List<HomePet> out = new ArrayList<>();
        for (HomePet pet : pets.values()) if (pet.doing == null && !pet.nap && !pet.wrapped() && !pet.isRemoved() && which.test(pet)) out.add(pet);
        return out;
    }

    /** Whoever is here now, on the whole ranch, and can see what they do. */
    public List<ServerPlayer> watching() {
        return level.players().stream().filter(player -> !player.isSpectator() && player.position().closerThan(world(HubRanch.MIDDLE), Meadows.SEEN_FROM)).toList();
    }

    /** @param present everybody whose pets are at home here, the longest here first */
    public void tick(List<ServerPlayer> present) {
        if (closed) return;
        long began = System.nanoTime();
        ticks++;
        looks = 0;
        makeRoom();
        ball.tick();
        seesaw.tick();
        barrel.tick();
        swing.tick();
        if (ticks % 100 == 1) Loose.tidy(level);
        settle(present);
        for (ServerPlayer player : present) greet(player);
        if (ticks % EVERY == 0) invent();
        for (Activity one : List.copyOf(going)) run(one);
        for (HomePet pet : pets.values()) think(pet);
        if (ticks % EVERY == 0) chatter();
        opened = true;
        nanos += (System.nanoTime() - began - nanos) / 20;
    }

    /** What a tick of it costs, in milliseconds, without what the game itself does for each entity. */
    public double cost() {
        return nanos / 1.0e6;
    }

    /** Everybody goes, and nothing of it is left in the world. */
    public void close() {
        if (closed) return;
        closed = true;
        List.copyOf(going).forEach(this::finish);
        pets.values().forEach(HomePet::discard);
        pets.clear();
        ball.remove();
        seesaw.remove();
        barrel.remove();
        swing.remove();
        Loose.clear(level);
    }

    public boolean closed() {
        return closed;
    }

    private void settle(List<ServerPlayer> present) {
        boolean changed = ticks % 40 == 0 || !opened;
        Map<UUID, Herd> now = Shares.map();
        Map<UUID, Gear> gear = new HashMap<>();
        for (ServerPlayer player : present) {
            if (!Profiles.ready(player)) continue;
            Herd herd = Profiles.get(player, Herd.PART);
            now.put(player.getUUID(), herd);
            // A profile is replaced whole, so another object is another herd.
            gear.put(player.getUUID(), Profiles.get(player, Gear.PART));
            changed |= herds.get(player.getUUID()) != herd || gears.get(player.getUUID()) != gear.get(player.getUUID());
            changed |= along(player, herd);
        }
        changed |= now.size() != herds.size();
        if (ticks >= shiftAt) {
            shiftAt = ticks + SHIFT;
            changed |= shift();
        }
        herds = now;
        gears = gear;
        if (changed) house();
    }

    /** Notes who is with this player and where. @return whether one has just come back */
    private boolean along(ServerPlayer player, Herd herd) {
        With was = with.get(player.getUUID());
        boolean back = was != null && !was.key.equals(herd.with()) && herd.get(was.key) != null;
        if (back) first.add(new Shares.Who(player.getUUID(), was.key));
        if (herd.with().isEmpty()) {
            if (!back) with.remove(player.getUUID());
            return back;
        }
        var body = Subagents.body(player);
        if (back) return true;
        with.put(player.getUUID(), new With(herd.with(), body != null && body.level() == level ? body.position() : was == null ? null : was.at));
        return false;
    }

    private boolean shift() {
        List<HomePet> up = idle(pet -> true);
        List<HomePet> asleep = pets.values().stream().filter(pet -> pet.lies).toList();
        if (up.isEmpty() || asleep.isEmpty()) return false;
        HomePet next = asleep.get(random.nextInt(asleep.size()));
        HomePet tired = up.stream().filter(pet -> pet.who().owner().equals(next.who().owner())).findFirst().orElse(null);
        if (tired == null) return false;
        tired.nap = true;
        first.add(next.who());
        return true;
    }

    /** Everybody where they belong: out on the meadow, in bed, or not here. */
    private void house() {
        Map<UUID, List<String>> homes = Shares.map();
        herds.forEach((owner, herd) -> {
            List<Herd.One> home = new ArrayList<>(herd.all().stream().filter(one -> one.isA() != null && !one.key().equals(herd.with())).toList());
            // Whoever was found last is out on the meadow, and new ones come first.
            Collections.reverse(home);
            home.sort(Comparator.comparing(one -> !one.wrapped()));
            for (Herd.One one : home) if (one.wrapped()) first.add(new Shares.Who(owner, one.key()));
            homes.put(owner, home.stream().map(Herd.One::key).toList());
        });
        List<Shares.Who> out = pets.values().stream().filter(pet -> !pet.nap).map(HomePet::who).toList();
        Shares.Plan plan = Shares.plan(homes, HubRanch.BEDS.size(), out, first);
        for (HomePet pet : List.copyOf(pets.values())) {
            boolean stays = plan.awake().contains(pet.who()) || plan.naps().contains(pet.who());
            if (stays && !pet.isRemoved()) continue;
            if (!pet.isRemoved()) pet.puff(6);
            forget(pet);
        }
        for (Shares.Who who : plan.awake()) {
            HomePet pet = pets.get(who);
            Herd.One one = herds.get(who.owner()).get(who.key());
            if (pet == null) {
                With was = with.get(who.owner());
                boolean back = was != null && was.key.equals(who.key()) && was.at != null;
                add(HomePet.make(this, who, one, gears.get(who.owner()), back && free(was.at) ? was.at : opened ? world(HubRanch.DOOR).add(random.nextDouble() - 0.5, 0, random.nextDouble() * 2 - 1) : spot(null)), opened);
            } else {
                pet.wear(one, gears.get(who.owner()));
                if (pet.nap) getUp(pet);
            }
        }
        for (Shares.Who who : plan.naps()) {
            HomePet pet = pets.get(who);
            Herd.One one = herds.get(who.owner()).get(who.key());
            if (pet == null) {
                int bed = bed();
                pet = HomePet.make(this, who, one, gears.get(who.owner()), bedAt(bed));
                pet.nap = true;
                pet.bed = bed;
                add(pet, false);
                pet.lie(bedAt(bed), 90);
            } else {
                pet.wear(one, gears.get(who.owner()));
                pet.nap = true;
                if (pet.bed < 0) pet.bed = bed();
            }
        }
        first.clear();
        with.keySet().removeIf(owner -> !herds.containsKey(owner));
        herds.forEach((owner, herd) -> {
            if (herd.with().isEmpty()) with.remove(owner);
        });
    }

    private void add(HomePet pet, boolean puff) {
        pets.put(pet.who(), pet);
        level.addFreshEntity(pet);
        if (puff) pet.puff(6);
    }

    private void forget(HomePet pet) {
        pets.remove(pet.who());
        quit(pet);
        pet.discard();
    }

    /** It drops what it does. The others go on if they can. */
    void quit(HomePet pet) {
        Activity doing = pet.doing;
        if (doing == null) return;
        doing.cast.remove(pet);
        pet.doing = null;
        if (doing.cast.isEmpty() || !doing.without(pet)) finish(doing);
        pet.calm();
    }

    private int bed() {
        for (int i = 0; i < HubRanch.BEDS.size(); i++) {
            int bed = i;
            if (pets.values().stream().noneMatch(pet -> pet.bed == bed)) return i;
        }
        return 0;
    }

    private Vec3 bedAt(int bed) {
        return world(HubRanch.BEDS.get(bed)).add(0, 0.07, 0);
    }

    private void getUp(HomePet pet) {
        boolean lay = pet.lies;
        pet.rise();
        pet.rest = 20;
        if (lay) pet.hop(0.3);
    }

    // ---- What was built ---------------------------------------------------------------------------------

    /** Something was built, maybe where somebody was standing. Everybody stops what they did: their places may be gone. */
    private void makeRoom() {
        int[] now = Arrays.stream(Building.values()).mapToInt(levels).toArray();
        if (Arrays.equals(now, stands)) return;
        stands = now;
        List<AABB> all = new ArrayList<>(RanchSites.taken(levels));
        // The barn is where they sleep, and the railway lies flat: nobody dawdles there, but anybody may walk through.
        Vec3 bed = HubRanch.BEDS.getFirst().add(0, 0.5, 0);
        shut = all.stream().filter(box -> !box.contains(bed) && !flat(box)).map(box -> box.move(origin)).toList();
        // The toys are no blocks.
        all.addAll(Seesaw.room());
        all.addAll(Barrel.room());
        all.addAll(Swing.room());
        taken = List.copyOf(all);
        List.copyOf(going).forEach(this::finish);
        for (HomePet pet : pets.values()) {
            Vec3 at = local(pet.position()).add(0, 0.5, 0);
            if (!pet.nap && taken.stream().anyMatch(box -> box.contains(at)) && !box(bed).contains(at)) pet.pop(spot(null));
        }
    }

    private AABB box(Vec3 inside) {
        return taken.stream().filter(box -> box.contains(inside)).findFirst().orElse(new AABB(0, 0, 0, 0, 0, 0));
    }

    /** The two boxes of the railway are three high and long. */
    private static boolean flat(AABB box) {
        return box.getYsize() == 3 && Math.max(box.getXsize(), box.getZsize()) > 15;
    }

    List<AABB> taken() {
        return taken;
    }

    // ---- What they do ------------------------------------------------------------------------------------

    boolean hold(Activity by, String... wanted) {
        for (String place : wanted) if (places.getOrDefault(place, by) != by) return false;
        for (String place : wanted) {
            places.put(place, by);
            by.held.add(place);
        }
        return true;
    }

    void release(Activity by, String place) {
        if (by.held.remove(place)) places.remove(place, by);
    }

    /** How many places are taken, for tests. */
    public int taken(String prefix) {
        return (int) places.keySet().stream().filter(place -> place.startsWith(prefix)).count();
    }

    /** Whether nobody uses that place. */
    public boolean open(String place) {
        return !places.containsKey(place);
    }

    /** What goes on, for tests and robots. */
    public List<Activity> going() {
        return List.copyOf(going);
    }

    private void run(Activity one) {
        if (one.over()) return;
        boolean on;
        try {
            one.age++;
            on = one.tick();
        } catch (RuntimeException e) {
            // A game among pets that breaks is no reason to throw everybody out of the hub.
            KillClaude.LOGGER.error("[ranch] {} broke", one.id(), e);
            on = false;
        }
        if (!on) finish(one);
    }

    void finish(Activity one) {
        if (one.over()) return;
        going.remove(one);
        try {
            one.close();
        } catch (RuntimeException e) {
            KillClaude.LOGGER.error("[ranch] {} did not end well", one.id(), e);
        }
        if (one.of != null) restsUntil.put(one.of, ticks + one.of.rest());
        for (String place : List.copyOf(one.held)) release(one, place);
        // Whoever is still held up with nothing under it, on a swing or half way through a jump, is down on the grass at once.
        for (HomePet pet : List.copyOf(one.cast)) {
            if ((pet.propped() || pet.leaping()) && level.noCollision(pet, pet.getBoundingBox().move(0, -0.6, 0))) pet.pop(floor(spot(null)));
            idle(pet);
        }
        one.cast.clear();
    }

    /** Whatever goes on is over. */
    public void stopAll() {
        List.copyOf(going).forEach(this::finish);
    }

    static void idle(HomePet pet) {
        pet.doing = null;
        pet.calm();
        pet.rest = 20;
    }

    /** Whether everything it takes stands here. */
    public boolean built(Idea idea) {
        return idea.needs().entrySet().stream().allMatch(need -> stands(need.getKey()) >= need.getValue());
    }

    /** Begins it now if it can be. */
    private boolean begin(Idea idea, List<HomePet> free) {
        if (!built(idea)) return false;
        List<HomePet> all = new ArrayList<>(free);
        Collections.shuffle(all, new java.util.Random(random.nextLong()));
        Activity made = null;
        try {
            made = idea.begin(this, all);
        } catch (RuntimeException e) {
            KillClaude.LOGGER.error("[ranch] {} could not begin", idea.id(), e);
        }
        if (made == null) {
            // Whatever it had taken before it gave up.
            places.values().removeIf(by -> !going.contains(by));
            for (HomePet pet : pets.values()) if (pet.doing != null && !going.contains(pet.doing)) idle(pet);
            return false;
        }
        made.of = idea;
        going.add(made);
        return true;
    }

    /** Somebody wants something of them, such as a game with a player. It begins even if they are not asked for ideas. */
    public boolean start(Idea idea, List<HomePet> with) {
        return begin(idea, with);
    }

    /** For the playground and robots: this one, now. Everybody drops what they do for it. */
    public boolean force(String id) {
        Idea idea = Ideas.get(id);
        if (idea == null) return false;
        stopAll();
        return begin(idea, idle(pet -> true));
    }

    /** All of these that can be at once, as far as the pets go round. Says how many began. */
    int force(List<Idea> ideas) {
        stopAll();
        return (int) ideas.stream().filter(idea -> begin(idea, idle(pet -> true))).count();
    }

    /** For the playground: for this long everybody is busy. */
    public void everything(int forTicks) {
        everythingUntil = ticks + forTicks;
        restsUntil.clear();
    }

    /** For tests: nothing begins by itself and nobody strolls off, so the pet a test is busy with stays its own. */
    public boolean quiet;

    private void invent() {
        if (quiet) return;
        boolean all = ticks < everythingUntil;
        if (!all && ticks < ideaAt) return;
        List<HomePet> free = idle(pet -> true);
        // A few always only stroll about.
        if (!all && free.size() < 3 || free.isEmpty()) return;
        ideaAt = ticks + 40 + random.nextInt(80);
        boolean rare = !all && ticks >= rareAt;
        List<Idea> could = new ArrayList<>();
        int sum = 0;
        for (Idea idea : Ideas.all()) {
            if (idea.rare() != rare || restsUntil.getOrDefault(idea, 0) > ticks && !all) continue;
            int weight = built(idea) ? idea.weight(this) : 0;
            if (weight <= 0) continue;
            sum += weight;
            could.add(idea);
        }
        if (rare) rareAt = ticks + RARE + random.nextInt(RARE);
        // Those that can't be now cost nothing, so the next one is asked.
        while (!could.isEmpty() && sum > 0) {
            int at = random.nextInt(sum);
            Idea pick = null;
            for (Idea idea : could) {
                at -= idea.weight(this);
                if (at < 0) {
                    pick = idea;
                    break;
                }
            }
            if (pick == null) return;
            if (begin(pick, free)) {
                if (!all) return;
                free = idle(pet -> true);
                if (free.isEmpty()) return;
            }
            could.remove(pick);
            sum = could.stream().mapToInt(idea -> idea.weight(this)).sum();
        }
    }

    /** They come running when a player does, and one of them reports. */
    private void greet(ServerPlayer player) {
        boolean now = !player.isSpectator() && player.position().closerThan(world(HubRanch.MIDDLE), HubRanch.REACH);
        UUID id = player.getUUID();
        if (now == here.contains(id)) return;
        if (!now) {
            here.remove(id);
            leftAt.put(id, ticks);
            return;
        }
        here.add(id);
        Integer left = leftAt.get(id);
        if (left != null && ticks - left < AWAY) return;
        List<HomePet> near = pets.values().stream().filter(pet -> pet.of(player) && pet.doing == null && !pet.nap).sorted(Comparator.comparingDouble(pet -> pet.distanceToSqr(player))).limit(5).toList();
        if (near.isEmpty()) return;
        begin(new Greet(player), near);
    }

    private void think(HomePet pet) {
        pet.show();
        if (pet.isRemoved()) return;
        if (pet.nap) {
            if (pet.lies || pet.doing != null) return;
            if (pet.bed < 0) pet.bed = bed();
            Vec3 bed = bedAt(pet.bed);
            // Through the barn's door and down the aisle.
            if (pet.gone(bed, HomePet.WALK)) pet.lie(bed, 90);
            return;
        }
        if (pet.doing != null || pet.leaping()) return;
        if (pet.lost()) {
            // On a play thing or a roof there may be no way down at all.
            if (free(pet.position())) pet.go(spot(pet.position()), HomePet.WALK);
            else pet.pop(spot(null));
        }
        if (pet.going() || quiet) return;
        if (--pet.rest > 0) {
            if (pet.rest % 2 == 0) for (ServerPlayer player : level.players()) if (pet.distanceToSqr(player) < 25 && !player.isSpectator()) {
                pet.turn(player.position(), 24);
                break;
            }
            return;
        }
        pet.rest = 30 + random.nextInt(120);
        if (free(pet.position()) && random.nextInt(4) == 0) pet.hop(0.32);
        else pet.go(spot(free(pet.position()) ? pet.position() : null), random.nextInt(3) == 0 ? HomePet.RUN : HomePet.WALK);
    }

    // ---- Talking ------------------------------------------------------------------------------------------

    /** Now and then somebody near a player has something to add. */
    private void chatter() {
        if (ticks < talkAt || random.nextInt(10) != 0) return;
        List<HomePet> near = pets.values().stream().filter(pet -> level.players().stream().anyMatch(player -> player.distanceToSqr(pet) < 49)).toList();
        if (near.isEmpty()) return;
        HomePet pet = near.get(random.nextInt(near.size()));
        speak(pet, pet.lies ? "nap" : pet.doing != null ? "toy" : "chat");
    }

    /** One at a time over the whole meadow, or they talk across each other. What is new about it comes before anything else it could say. */
    public boolean speak(HomePet pet, String event) {
        if (ticks < talkAt) return false;
        pet.say(pet.wrapped() ? "bundle" : event);
        talkAt = ticks + 260 + random.nextInt(200);
        return true;
    }
}
