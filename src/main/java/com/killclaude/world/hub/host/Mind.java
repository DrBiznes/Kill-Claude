package com.killclaude.world.hub.host;

import com.killclaude.rooms.content.hub.HubHost;
import com.killclaude.rooms.content.hub.HubHost.Stand;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.watch.Watchers;
import com.killclaude.world.hub.Hub;
import com.killclaude.world.hub.people.ResidentEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What Claude does with his day in one version of the hub: he picks a chore, walks there along the roads, does it for a while and
 * picks another. He goes on with that where no chunk runs; his body is only there while somebody could see it.
 *
 * <p>The gate comes first. Whoever comes near it finds him there, or sees him hurry.
 */
final class Mind {
    /** He doesn't leave the gate while somebody is this near it, and this near they are standing at it. */
    private static final double COMES = 34, THERE = 14;
    /** So many seconds somebody stands at the gate before he comes without the bell. */
    private static final int LINGERS = 12;
    /** Called to the gate from further off, he comes into sight this far down the road, in blocks. */
    private static final double SEEN = 28;
    /** Ticks from the bell until he answers, whatever is in his way. */
    private static final int ANSWERS = 100;
    /** For {@code HostEntity}'s speed, as a factor. About 3.5 and 7 blocks a second. */
    private static final double WALK = 0.88, BRISK = 0.98, HURRY = 1.27;
    /** Showing somebody the way, he waits when nobody is this near. */
    private static final double WAITS = 20;
    /** Ticks from one point of a road to the next where nobody sees him walk. */
    private static final int UNSEEN = (int) (Ways.STEP / 3.5 * 20);
    /** This near he greets somebody, and again only when they were gone this long. */
    private static final double NEAR = 5;
    private static final int AWAY = 20 * 90;
    /** From one time he goes along with a player to the next. */
    private static final int WATCH_AGAIN = 20 * 240;
    private static final String LINES = "killclaude.hub_claude.";

    final ServerLevel level;
    private final Site site;
    private final boolean after;
    private final Ways ways;
    private final BuildingSite building;
    private final Vec3 gate;
    private final RandomSource random;

    private int now;
    private Chore chore = Chore.SORTING;
    /** On the way to the chore, or null while he is at it. */
    private @Nullable List<Vec3> way;
    private int at, sinceStep;
    private boolean hurry;
    /** Where he is as long as he has no body. */
    private Vec3 position;
    private @Nullable HostEntity body;
    private int until, stand, moveOn;
    /** Who has rung the bell and waits for him, and when he answers them at the latest, or 0. */
    private final Set<UUID> rang = new LinkedHashSet<>();
    private int answerBy;
    private int lingers;
    /** Running to the gate, and hasn't said so yet. */
    private boolean shouts;
    /** Asked to come to the gate: he waits there for so long, with nobody near. */
    private int promised;
    private @Nullable UUID watched;
    private int watchAgain = 20 * 60;
    private Vec3 lastSeen = Vec3.ZERO;
    private int stuck;
    /** In the Old Town: where he asks, which of them he is asking and since when, how many he has asked on this round, and where the next round begins. */
    private final List<Stand> doors;
    private int asking = -1, askedAt, asked, round;

    /** Whom he shows the way, stop by stop, or null. The first stop is where he starts. */
    private @Nullable Lead lead;

    private static final class Lead {
        final List<Vec3> stops;
        final IntConsumer reached;
        final BooleanSupplier mayGoOn;
        /** -1 where he starts. */
        int stop = -1;

        Lead(List<Vec3> stops, IntConsumer reached, BooleanSupplier mayGoOn) {
            this.stops = stops;
            this.reached = reached;
            this.mayGoOn = mayGoOn;
        }
    }

    private final Map<UUID, Integer> met = new HashMap<>(), clicked = new HashMap<>();
    private final Map<String, String> said = new HashMap<>();
    private int mumbles;
    /** What he still has to say to those who have just come back, or null. */
    private @Nullable String welcomes;
    /** Cracks he has filled, and what was there. They open again. */
    private final Map<BlockPos, BlockState> mended = new HashMap<>();

    Mind(ServerLevel level, Site site, boolean after) {
        this.level = level;
        this.site = site;
        this.after = after;
        ways = new Ways(site);
        building = new BuildingSite(level);
        random = level.getRandom();
        doors = HubHost.asking(site);
        gate = place(HubHost.CHORES.get(Chore.SORTING.id()).getFirst().at());
        position = gate;
        until = 20 * 40;
    }

    /** From the plan to the world, on the ground. */
    private Vec3 place(Vec3 at) {
        Vec3 ground = Ways.ground(site, at.x, at.y, at.z);
        return site.world(ground == null ? at : ground);
    }

    @Nullable HostEntity body() {
        return body != null && body.isAlive() ? body : null;
    }

    boolean atGate() {
        return (chore == Chore.SORTING || lead != null) && where().distanceTo(gate) < 12;
    }

    private Vec3 where() {
        return body() == null ? position : body.position();
    }

    /** Leaves nothing behind that the plan doesn't have. */
    void tidy() {
        building.clear();
        reopen();
    }

    // ---- Every tick -----------------------------------------------------------------------------

    void tick() {
        now++;
        embody();
        if (lead != null) {
            guide();
            return;
        }
        // Also when he was on his way there already, but in no hurry.
        if ((chore != Chore.SORTING || way != null && !hurry) && called()) call();
        if (way != null) walk();
        else if (now >= until && !(chore == Chore.SORTING && (now < promised || wanted(COMES)))) next();
        else if (chore == Chore.WATCHING) watch();
        else work();
        answer();
        if (body() != null && now % 5 == 0) company();
    }

    /** Whether he has to be at the gate though nobody rang: it is open, or somebody stands there and doesn't know about the bell. */
    private boolean called() {
        if (Hub.gateIsOpen(level.getServer())) return true;
        if (now % 20 == 0) lingers = level.players().stream().anyMatch(p -> plays(p) && p.position().distanceTo(gate) < THERE) ? lingers + 1 : 0;
        return lingers >= LINGERS;
    }

    /** Whoever only watches sits on the bench at the gate for a long time, and needs nothing from him. */
    private static boolean plays(ServerPlayer player) {
        return !player.isSpectator() && !Watchers.chose(player.getUUID());
    }

    /** Whether somebody is at the gate or it is open. */
    private boolean wanted(double within) {
        return Hub.gateIsOpen(level.getServer()) || level.players().stream().anyMatch(p -> plays(p) && p.position().distanceTo(gate) < within);
    }

    /** Puts him where he is by now as soon as that part of the land runs, and takes him away with it. */
    private void embody() {
        boolean runs = level.isPositionEntityTicking(BlockPos.containing(where()));
        if (body() != null) {
            position = body.position();
            if (runs) return;
            body.discard();
        }
        body = null;
        if (!runs) return;
        body = HubClaude.HOST.get().create(level);
        if (body == null) return;
        body.appear(position, way == null ? towards(position, look()) : 0);
        body.begin(way == null ? chore : Chore.WALKING);
        level.addFreshEntity(body);
        stuck = 0;
    }

    private static float towards(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Math.atan2(from.x - to.x, to.z - from.z));
    }

    // ---- Where to -------------------------------------------------------------------------------

    private void next() {
        if (chore == Chore.BUILDING && building.finished()) {
            go(Chore.ADMIRING);
            return;
        }
        ServerPlayer along = someoneToWatch();
        if (along != null) {
            startWatching(along);
            return;
        }
        List<Chore> all = new ArrayList<>();
        double[] weights = new double[Chore.values().length];
        double sum = 0;
        for (Chore c : Chore.values()) {
            if (c.weight == 0 || c == chore || !c.fits(after) || places(c).isEmpty()) continue;
            Vec3 there = place(places(c).getFirst().at());
            double w = c.weight;
            // Where somebody might see him, and not from one end of the island to the other every time.
            if (level.players().stream().anyMatch(p -> p.position().distanceTo(there) < 60)) w *= 3;
            if (where().distanceTo(there) > 130) w *= 0.3;
            weights[all.size()] = w;
            sum += w;
            all.add(c);
        }
        double pick = random.nextDouble() * sum;
        int i = 0;
        while (i < all.size() - 1 && (pick -= weights[i]) > 0) i++;
        go(all.get(i));
    }

    private void go(Chore to) {
        if (chore == Chore.MENDING) reopen();
        chore = to;
        hurry = false;
        stand = 0;
        asking = -1;
        asked = 0;
        stroll(place(places(to).getFirst().at()));
    }

    /** Along the roads to this place, whatever he is doing. */
    private void stroll(Vec3 goal) {
        at = 0;
        sinceStep = 0;
        stuck = 0;
        Vec3 from = where().subtract(site.world(Vec3.ZERO)), local = goal.subtract(site.world(Vec3.ZERO));
        way = ways.way(from, local).stream().map(site::world).toList();
        // The road's nearest point can lie behind him. He doesn't walk back to it when the one after it is nearer to him than to that point.
        while (way.size() > 1 && where().distanceTo(way.get(1)) < way.get(0).distanceTo(way.get(1))) way = way.subList(1, way.size());
        lastSeen = where();
        if (body() != null) {
            body.begin(Chore.WALKING);
            body.getNavigation().stop();
        }
    }

    /** He is wanted at the gate: he comes running, the last stretch of road for all to see, from wherever he was. */
    private void call() {
        go(Chore.SORTING);
        hurry = true;
        if (Ways.length(where(), way) > SEEN) {
            int from = way.size() - 1;
            while (from > 0 && Ways.length(way.get(from - 1), way.subList(from, way.size())) <= SEEN) from--;
            puff();
            put(way.get(from));
            puff();
            at = Math.min(from + 1, way.size() - 1);
        }
        shouts = true;
    }

    /** Somebody has rung the bell. */
    void ring(ServerPlayer player) {
        // Whoever he shows round comes first.
        if (lead != null) return;
        rang.add(player.getUUID());
        promised = now + 20 * 120;
        if (answerBy == 0) answerBy = now + ANSWERS;
        if (chore != Chore.SORTING || way != null && !hurry) call();
    }

    /** Those who rang get what a click on him gives as soon as he is there, and he is there in five seconds at the latest. */
    private void answer() {
        if (answerBy == 0 || body() == null || way != null && now < answerBy) return;
        if (way != null || flat(body.position(), gate) > 0.8) {
            way = List.of(gate);
            put(gate);
            arrive();
        }
        stand = 0;
        answerBy = 0;
        for (UUID id : rang) {
            // Not into whatever else they have gone on to do.
            if (level.getPlayerByUUID(id) instanceof ServerPlayer player && player.isAlive() && !player.isSpectator() && player.containerMenu == player.inventoryMenu && player.position().distanceTo(gate) < THERE) {
                body.lookAt(player);
                met.put(id, now);
                Hub.talk(player, body);
            }
        }
        rang.clear();
    }

    private void put(Vec3 to) {
        position = to;
        if (body() != null) {
            body.getNavigation().stop();
            body.teleportTo(to.x, to.y, to.z);
        }
    }

    private void puff() {
        if (body() == null) return;
        effect(ParticleTypes.POOF, where().add(0, 1, 0), 12, 0.3);
        sound(SoundEvents.WIND_CHARGE_BURST.value(), 0.5f, 1.2f);
    }

    // ---- Walking --------------------------------------------------------------------------------

    private void walk() {
        if (body() == null) {
            if (++sinceStep < (hurry ? UNSEEN / 2 : UNSEEN)) return;
            sinceStep = 0;
            position = way.get(at);
            if (++at >= way.size()) arrive();
            return;
        }
        if (shouts) line("called");
        shouts = false;
        Vec3 here = body.position();
        // The last one exactly, the others in passing.
        while (at < way.size() - 1 && flat(here, way.get(at)) < 2.2) at++;
        if (at == way.size() - 1 && flat(here, way.get(at)) < 0.7) {
            arrive();
            return;
        }
        // To the first point he has not passed. He used to head for the one after it, and when he cut a corner by more than those 2.2 blocks he
        // never passed it at all: he stood at the next one until the check below took him back to it. That was the jump at the start of a walk.
        if (now % 10 == 0 || body.getNavigation().isDone()) steer(way.get(at), hurry ? HURRY : lead != null ? BRISK : WALK);
        if (now % 20 != 0) return;
        if (flat(here, lastSeen) > 0.6) stuck = 0;
        else if (++stuck >= 2) {
            // Nothing he can't get past: he goes on from the next point.
            stuck = 0;
            put(way.get(at));
        }
        lastSeen = here;
    }

    private void steer(Vec3 to, double speed) {
        body.getNavigation().moveTo(to.x, to.y, to.z, 0, speed);
    }

    private static double flat(Vec3 a, Vec3 b) {
        return Math.abs(a.y - b.y) > 3 ? 99 : a.subtract(b).horizontalDistance();
    }

    private void arrive() {
        position = way.getLast();
        way = null;
        if (lead != null) {
            if (body() != null) body.getNavigation().stop();
            lead.reached.accept(lead.stop);
            return;
        }
        hurry = false;
        moveOn = now + 20 * 8;
        until = now + 20 * (chore.least + random.nextInt(chore.most - chore.least + 1));
        if (body() == null) return;
        body.getNavigation().stop();
        body.begin(chore);
        if (chore.sits()) put(position);
        turn();
        if (chore == Chore.FISHING) body.cast(BlockPos.containing(look()));
    }

    private void turn() {
        float yaw = towards(body.position(), look());
        body.setYRot(yaw);
        body.setYBodyRot(yaw);
        body.setYHeadRot(yaw);
    }

    // ---- At work --------------------------------------------------------------------------------

    private List<Stand> stands() {
        return chore == Chore.WAITING ? List.of(HubHost.WELCOME) : places(chore);
    }

    /** Where this chore is done. The Old Town's doors begin with another one on every round. */
    private List<Stand> places(Chore what) {
        if (what != Chore.ASKING) return HubHost.CHORES.getOrDefault(what.id(), List.of());
        if (doors.isEmpty()) return doors;
        List<Stand> from = new ArrayList<>(doors);
        java.util.Collections.rotate(from, -(round % doors.size()));
        return from;
    }

    private Vec3 look() {
        List<Stand> all = stands();
        return all.isEmpty() ? where().add(0, 0, 1) : site.world(all.get(stand % all.size()).look());
    }

    private void work() {
        if (body() == null) return;
        List<Stand> all = stands();
        Vec3 look = look(), here = place(all.get(stand % all.size()).at());
        // Back to the first place at the gate when somebody comes, where everybody looks for him.
        boolean wait = chore == Chore.SORTING && now % 20 == 0 && wanted(COMES);
        if (wait) stand = 0;
        if (flat(body.position(), here) > 0.8 && !chore.sits()) {
            if (now % 10 == 0) steer(here, WALK);
            if (now > moveOn - 20) put(here);
            return;
        }
        if (all.size() > 1 && now > moveOn) {
            moveOn = now + 20 * (7 + random.nextInt(6));
            if (chore != Chore.SORTING || !wanted(COMES)) stand = (stand + 1) % all.size();
            // From door to door he takes the lane.
            if (chore == Chore.ASKING) stroll(place(all.get(stand).at()));
            return;
        }
        if (now % 10 == 0 && body.quietFor(0) && !(chore == Chore.SORTING && wanted(COMES))) body.face(look, 12);
        switch (chore) {
            case BUILDING -> build();
            case MENDING -> {
                if (now % 60 == 0) mend();
            }
            case SORTING -> {
                if (!wanted(COMES)) busy(45, null, look, SoundEvents.BOOK_PAGE_TURN);
            }
            case TINKERING -> busy(30, ParticleTypes.WAX_ON, look, SoundEvents.BRUSH_GENERIC);
            case GARDENING -> busy(35, ParticleTypes.HAPPY_VILLAGER, look, SoundEvents.HOE_TILL);
            case FEEDING -> busy(50, ParticleTypes.HEART, look, SoundEvents.GENERIC_EAT);
            case ASKING -> ask();
            case TRAINING -> busy(18, random.nextInt(3) == 0 ? ParticleTypes.CRIT : null, look, SoundEvents.PLAYER_ATTACK_WEAK);
            case WAITING -> {
                if (welcomes == null || now < mumbles) return;
                line(welcomes);
                welcomes = null;
                level.players().forEach(p -> met.put(p.getUUID(), now));
            }
            case READING -> {
                if (now % 110 == 0) sound(SoundEvents.BOOK_PAGE_TURN, 0.7f, 1);
            }
            case FISHING -> {
                if (now % 30 == 0) effect(ParticleTypes.FISHING, look.add(0, 0.6, 0), 3, 0.1);
                if (now % 400 != 0) return;
                // Something bit. It always lets go.
                body.swing(InteractionHand.MAIN_HAND, true);
                effect(ParticleTypes.SPLASH, look.add(0, 0.6, 0), 20, 0.2);
                sound(SoundEvents.FISHING_BOBBER_SPLASH, 0.4f, 1);
            }
            default -> {}
        }
    }

    /** Three lines at one door: he asks, they answer, he writes it down. After three doors he has enough for today. */
    private void ask() {
        if (asking != stand) {
            asking = stand;
            askedAt = now;
            moveOn = now + 20 * 16;
        }
        int since = now - askedAt;
        ResidentEntity who = level.getEntitiesOfClass(ResidentEntity.class, new net.minecraft.world.phys.AABB(look(), look()).inflate(5)).stream()
                .min(java.util.Comparator.comparingDouble(r -> r.distanceToSqr(look()))).orElse(null);
        if (since == 15) {
            line("asking.ask");
            if (who != null) who.face(body.getEyePosition(), 20 * 12);
        } else if (since == 100 && who != null) {
            body.hush();
            who.say("asked");
        } else if (since == 195) {
            if (who != null) who.hush();
            line("asking.thanks");
            body.swing(InteractionHand.MAIN_HAND, true);
            sound(SoundEvents.VILLAGER_WORK_CARTOGRAPHER, 0.5f, 1.2f);
        } else if (since == 270) {
            moveOn = now;
            if (++asked < 3) return;
            round += asked;
            until = now;
        }
    }

    private void busy(int every, @Nullable ParticleOptions what, Vec3 at, SoundEvent sound) {
        if (now % every != 0) return;
        body.swing(InteractionHand.MAIN_HAND, true);
        if (what != null) effect(what, at, 4, 0.3);
        sound(sound, 0.5f, 1);
    }

    private void build() {
        if (now % 24 != 0) return;
        BlockPos at = building.step();
        if (at == null) return;
        // What stood here when he came he has taken down by then.
        if (building.finished()) until = now;
        body.face(at.getCenter(), 24);
        body.setItemInHand(InteractionHand.MAIN_HAND, building.next());
        body.swing(InteractionHand.MAIN_HAND, true);
    }

    /** The nearest cracks round the place he looks at, one at a time. */
    private void mend() {
        BlockPos middle = BlockPos.containing(look());
        for (BlockPos at : BlockPos.betweenClosed(middle.offset(-2, -2, -2), middle.offset(2, 2, 2))) {
            BlockState below = level.getBlockState(at.below());
            if (!level.getBlockState(at).isAir() || !below.is(Blocks.TUFF) && !below.is(Blocks.COARSE_DIRT) || !level.getBlockState(at.above()).isAir()) continue;
            // A crack is a gap in the ground: solid on two sides.
            int walls = 0;
            for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) if (level.getBlockState(at.relative(d)).isSolidRender(level, at.relative(d))) walls++;
            if (walls < 2 || !level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(at)).isEmpty()) continue;
            mended.put(at.immutable(), level.getBlockState(at));
            level.setBlock(at, Blocks.MOSS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            body.swing(InteractionHand.MAIN_HAND, true);
            body.face(at.getCenter(), 40);
            effect(ParticleTypes.HAPPY_VILLAGER, at.getCenter().add(0, 0.6, 0), 5, 0.3);
            sound(SoundEvents.MOSS_PLACE, 0.8f, 1);
            return;
        }
    }

    private void reopen() {
        mended.forEach((at, was) -> level.setBlock(at, was, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        mended.clear();
    }

    private void effect(ParticleOptions what, Vec3 at, int many, double spread) {
        level.sendParticles(what, at.x, at.y, at.z, many, spread, spread, spread, 0);
    }

    private void sound(SoundEvent what, float volume, float pitch) {
        level.playSound(null, body.getX(), body.getY(), body.getZ(), what, SoundSource.NEUTRAL, volume, pitch);
    }

    // ---- Showing the way ------------------------------------------------------------------------

    boolean leading() {
        return lead != null;
    }

    void lead(Vec3 from, List<Vec3> stops, IntConsumer reached, BooleanSupplier mayGoOn) {
        if (chore == Chore.MENDING) reopen();
        chore = Chore.LEADING;
        way = null;
        rang.clear();
        answerBy = 0;
        put(from);
        if (body() != null) {
            body.begin(chore);
            body.hush();
        }
        lead = new Lead(List.copyOf(stops), reached, mayGoOn);
    }

    void stopLeading() {
        if (lead == null) return;
        lead = null;
        way = null;
        if (wanted(COMES)) go(Chore.SORTING);
        else next();
    }

    private void guide() {
        if (body() == null) return;
        ServerPlayer near = level.getNearestPlayer(body, 64) instanceof ServerPlayer player ? player : null;
        boolean alone = near == null || near.distanceTo(body) > WAITS;
        if (way != null && !alone) {
            walk();
            return;
        }
        if (way != null) body.getNavigation().stop();
        if (near != null && now % 10 == 0) body.face(near.getEyePosition(), 12);
        if (way != null || alone || !lead.mayGoOn.getAsBoolean() || lead == null) return;
        if (++lead.stop >= lead.stops.size()) {
            stopLeading();
            return;
        }
        Vec3 zero = site.world(Vec3.ZERO);
        way = ways.way(where().subtract(zero), lead.stops.get(lead.stop).subtract(zero)).stream().map(site::world).toList();
        at = 0;
        stuck = 0;
        hurry = false;
    }

    // ---- With people ----------------------------------------------------------------------------

    private @Nullable ServerPlayer someoneToWatch() {
        if (body() == null || now < watchAgain) return null;
        return level.players().stream().filter(p -> !p.isSpectator() && p.onGround() && !p.isPassenger() && p.distanceTo(body) < 40 && Math.abs(p.getY() - body.getY()) < 8).findFirst().orElse(null);
    }

    private void startWatching(ServerPlayer player) {
        if (chore == Chore.MENDING) reopen();
        chore = Chore.WATCHING;
        watched = player.getUUID();
        until = now + 20 * (chore.least + random.nextInt(chore.most - chore.least + 1));
        watchAgain = until + WATCH_AGAIN;
        body.begin(chore);
        stuck = 0;
    }

    private void watch() {
        ServerPlayer player = watched == null ? null : level.getServer().getPlayerList().getPlayer(watched);
        // His chunk is only just waking up.
        if (body() == null) return;
        if (player == null || player.level() != level || player.isPassenger() || player.distanceTo(body) > 48) {
            until = now;
            return;
        }
        double far = player.distanceTo(body);
        if (now % 10 == 0) {
            body.face(player.getEyePosition(), 12);
            if (far > 6) steer(player.position(), far > 12 ? HURRY : WALK);
            else if (far < 4.5) body.getNavigation().stop();
        }
        if (now % 70 == 0 && far < 12) {
            body.swing(InteractionHand.MAIN_HAND, true);
            sound(SoundEvents.VILLAGER_WORK_CARTOGRAPHER, 0.5f, 1.2f);
            if (random.nextInt(3) == 0 && body.quietFor(20 * 8)) line("watched");
        }
        // A door or a jump he can't follow over: he gives up politely.
        if (now % 20 != 0) return;
        stuck = far > 8 && flat(body.position(), lastSeen) < 0.6 ? stuck + 1 : 0;
        if (stuck > 4) until = now;
        lastSeen = body.position();
    }

    /** Greets whoever comes near, and mumbles over his work. */
    private void company() {
        boolean listeners = false;
        for (ServerPlayer player : level.players()) {
            double far = player.distanceTo(body);
            if (player.isSpectator() || far > 10) continue;
            listeners = true;
            if (far > NEAR) continue;
            Integer last = met.put(player.getUUID(), now);
            if (last != null && now - last < AWAY || body.talking() || chore == Chore.WAITING || hurry) continue;
            body.lookAt(player);
            line("greet");
        }
        if (!listeners) return;
        if (mumbles < now - 20 * 60) mumbles = now + 20 * 6;
        if (now < mumbles || way != null || chore == Chore.WATCHING || chore == Chore.WAITING || !body.quietFor(20 * 6)) return;
        mumbles = now + 20 * (18 + random.nextInt(20));
        line("doing." + chore.id());
    }

    void clicked(ServerPlayer player, HostEntity claude) {
        if (lead != null) return;
        // Not while the last line is still being written.
        if (claude.talking() && claude.saysFor() < 20) return;
        Integer last = clicked.put(player.getUUID(), now);
        claude.lookAt(player);
        if (last == null || now - last > 20 * 30) {
            line("click");
            return;
        }
        clicked.remove(player.getUUID());
        line("gate");
        go(Chore.SORTING);
        promised = now + 20 * 120;
    }

    /** One of his lines for this, never the same twice in a row. Before the win he also has those of {@code <event>.before}: what worries him. */
    private void line(String event) {
        if (body() == null) return;
        List<String> keys = new ArrayList<>();
        for (String base : after ? List.of(LINES + event + ".") : List.of(LINES + event + ".", LINES + event + ".before."))
            for (int n = 1; Language.getInstance().has(base + n); n++) keys.add(base + n);
        if (keys.isEmpty()) return;
        int pick = random.nextInt(keys.size());
        if (keys.size() > 1 && keys.get(pick).equals(said.get(event))) pick = (pick + 1) % keys.size();
        String key = keys.get(pick);
        said.put(event, key);
        body.speak(Component.translatable(key));
    }

    /** Meets a party that comes back from a run. @return true once that is settled, also when somebody at the gate needs him more */
    boolean welcome(Run.Outcome outcome) {
        Vec3 landing = HubLayout.LAND.world(HubLayout.LAND.row());
        if (level.players().stream().noneMatch(p -> !p.isSpectator() && p.position().distanceTo(landing) < 16)) return false;
        if (answerBy != 0 || called()) return true;
        if (chore == Chore.MENDING) reopen();
        way = null;
        chore = Chore.WAITING;
        put(place(HubHost.WELCOME.at()));
        until = now + 20 * chore.most;
        welcomes = outcome == Run.Outcome.WON ? "after_win" : "after_loss";
        mumbles = now + 40;
        if (body() != null) {
            body.begin(chore);
            turn();
        }
        return true;
    }

    // ---- For the playground and the robot -------------------------------------------------------

    void show(ServerPlayer player, Chore what) {
        if (what == Chore.WAITING) return;
        if (what == Chore.SORTING) {
            // To the bell, with him at the other end of the land.
            Vec3 bell = site.world(HubHost.BELL.getBottomCenter()), front = place(HubHost.BELL.getBottomCenter().add(0, -2, 3));
            chore = Chore.FISHING;
            way = null;
            lingers = 0;
            put(place(HubHost.CHORES.get(chore.id()).getFirst().at()));
            until = now + 20 * 60;
            player.teleportTo(level, front.x, front.y, front.z, Set.of(), towards(front, bell), -10);
            return;
        }
        if (what == Chore.WATCHING) {
            put(player.position().add(3, 0, -3));
            way = null;
            watchAgain = now;
            chore = Chore.WATCHING;
            watched = player.getUUID();
            until = now + 20 * 40;
            if (body() != null) body.begin(chore);
            return;
        }
        if (what == Chore.ADMIRING || what == Chore.BUILDING) building.nearlyDone();
        if (places(what).isEmpty()) return;
        Vec3 there = place(places(what).getFirst().at());
        // A little way off, so that he is seen arriving.
        List<Vec3> way = ways.way(site.world(Vec3.ZERO).scale(-1).add(gate), there.subtract(site.world(Vec3.ZERO)));
        Vec3 from = way.size() < 3 ? there : site.world(way.get(way.size() - 3));
        put(from);
        go(what);
        Vec3 look = site.world(places(what).getFirst().look()), side = there.subtract(look).multiply(1, 0, 1).normalize().yRot(0.9f).scale(4);
        Vec3 eye = place(there.add(side).subtract(site.world(Vec3.ZERO)));
        player.teleportTo(level, eye.x, eye.y, eye.z, Set.of(), towards(eye, there), 5);
    }

    @Override
    public String toString() {
        Vec3 p = where();
        return (way == null ? "" : "to ") + chore.id() + " at " + BlockPos.containing(p).toShortString() + (body() == null ? ", unseen" : "");
    }
}
