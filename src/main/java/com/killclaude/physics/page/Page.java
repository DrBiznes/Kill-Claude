package com.killclaude.physics.page;

import com.killclaude.physics.KinematicMover;
import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/**
 * One leaf of an open book, hinged along z. Pull a tab and it goes over: what folds folds away, everybody and everything on it is
 * thrown, the leaf passes below ({@link Turning}) and they come down on its back, mirrored. A loose thing that lay where the leaf
 * comes down is pressed: it is in the book, and there again when the page is turned back.
 */
public final class Page implements KinematicMover.Path {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int IN = (int) Turning.INNER, OUT = (int) Turning.OUTER;
    private static final double MASS = 120;
    /** Off the paper below it, so that the two never rub. */
    private static final double CLEAR = 0.03;
    /** Ticks between the pull and the turn, between two rows that stand up, and from the start of the turn until things may stand up again. */
    private static final int WARNING = 20, ROW = 3, DONE = 50, DAZED = 40;

    /** How far outside the pages something red still belongs to the book. */
    private static final double REACH = 5;

    private enum Phase { LIES, WARNS, TURNS }

    /** A loose thing in the air: where it was let go, from the hinge, and how it was turned then. */
    private record Thrown(UUID id, Vec3 from, Quaterniond turned) {}

    /** A loose thing between two pages: what it is, how far out and how far along it lies, and on which side. */
    private record Pressed(Loose kind, double out, double along, boolean west) {}

    private static final Map<UUID, Page> ALL = new HashMap<>();

    private final ResourceKey<Level> level;
    private final String owner;
    private final UUID id;
    private final BlockPos corner;
    /** Blocks along the hinge. */
    private final int length;
    private final Vec3 hinge, own;
    private final BlockPos ownCorner;
    private final BiFunction<Integer, Integer, BlockState> front, back;
    /** What stands on the leaf by day and by night, and on the bare pages. */
    private final Scene day, night, east, west;
    /** Stands on the hinge whichever way the leaf lies: what keeps the two pages apart. */
    private @Nullable Scene fold;
    private final Map<UUID, Loose> things = new HashMap<>();
    private final List<Thrown> thrown = new ArrayList<>();
    private final List<Pressed> pressed = new ArrayList<>();
    /** Who rides on the leaf that is turning now, without the players, and who turned it. */
    private final List<LivingEntity> passengers = new ArrayList<>();
    private @Nullable ServerPlayer puller;
    private @Nullable Prize prize;
    private Rules rules = new Rules() {};

    private Phase phase = Phase.LIES;
    private boolean over, printed, down;
    private int since;
    private double clock, flown, liftEnd;

    /** Something loose that can lie on a page. */
    public interface Loose {
        /** Makes one with its lowest corner here. */
        @Nullable UUID make(ServerLevel level, BlockPos lowest, String owner);

        /** Blocks across the page. */
        default int wide() {
            return 1;
        }

        /** Blocks along the hinge. */
        default int deep() {
            return 1;
        }
    }

    /** What a room built on a page adds to it. */
    public interface Rules {
        /** Asked before it turns. False if something would land where it can't, and whoever is asked shows where. */
        default boolean mayTurn(ServerLevel level) {
            return true;
        }

        /** Everything is in the air now. */
        default void thrown() {}

        /** It lies again, and these came over with it. Players aren't among them. */
        default void landed(ServerLevel level, List<LivingEntity> riders, @Nullable ServerPlayer puller) {}
    }

    /** A place on the back of the leaf that wants a loose thing, and what stands up when it has one. */
    public static final class Prize {
        final AABB place;
        final Scene scene;
        boolean won;

        public Prize(AABB place, Scene scene) {
            this.place = place;
            this.scene = scene;
        }
    }

    private Page(ServerLevel level, String owner, UUID id, BlockPos corner, int length, BiFunction<Integer, Integer, BlockState> front, BiFunction<Integer, Integer, BlockState> back, Scene day, Scene night, Scene east, Scene west) {
        this.level = level.dimension();
        this.owner = owner;
        this.id = id;
        this.corner = corner;
        this.length = length;
        this.front = front;
        this.back = back;
        this.day = day;
        this.night = night;
        this.east = east;
        this.west = west;
        Vec3 built = new Vec3(corner.getX(), corner.getY() + Turning.HALF_THICK, corner.getZ() + length / 2.0);
        // Still lying where it was built, so the world's points are the body's.
        own = SableBridge.toBody(level, id, built);
        ownCorner = BlockPos.containing(SableBridge.toBody(level, id, corner.getCenter()));
        hinge = built.add(0, CLEAR, 0);
    }

    /**
     * Lays a leaf on the east side of a book.
     *
     * @param corner the first block east of the hinge, over the paper, at the north end
     * @param length blocks along the hinge
     * @param front  what the leaf is made of at (out, along) while its front is up, and {@code back} while it is over
     */
    public static @Nullable Page lay(ServerLevel level, String owner, BlockPos corner, int length, BiFunction<Integer, Integer, BlockState> front, BiFunction<Integer, Integer, BlockState> back,
            Scene day, Scene night, Scene east, Scene west) {
        for (int out = IN; out < OUT; out++) {
            for (int along = 0; along < length; along++) level.setBlock(corner.offset(out, 0, along), front.apply(out, along), FLAGS);
        }
        UUID id = SableBridge.assemble(level, corner.offset(IN, 0, 0), corner.offset(OUT - 1, 0, length - 1), corner.offset(IN, 0, 0), name(owner));
        if (id == null) return null;
        SableBridge.setMass(level, id, MASS);
        PhysicsRegistry.track(level, owner, id);
        Page page = new Page(level, owner, id, corner, length, front, back, day, night, east, west);
        ALL.put(id, page);
        KinematicMover.start(level, id, page);
        return page;
    }

    /** What the body is called, so that one an unloaded chunk brings back can be told apart. */
    public static String name(String owner) {
        // Closed off, or "a/page" would take the body of "a/page_rooms" for a stray of its own.
        return "kc_page_" + owner + "/";
    }

    public static @Nullable Page of(@Nullable UUID body) {
        return body == null ? null : ALL.get(body);
    }

    static void clear() {
        ALL.clear();
    }

    public void rules(Rules rules) {
        this.rules = rules;
    }

    public void prize(Prize prize) {
        this.prize = prize;
    }

    /** {@code out} is 0 on the east side of the hinge and -1 on the west side. */
    public void fold(Scene fold) {
        this.fold = fold;
    }

    public boolean won() {
        return prize != null && prize.won;
    }

    /** Whether the back is up, on the west side. */
    public boolean over() {
        return over;
    }

    UUID id() {
        return id;
    }

    /** Whether it is still in the world. */
    public boolean exists() {
        return ALL.get(id) == this;
    }

    /** Whether somebody here is on the leaf, and not on the bare page or a rim. */
    public boolean onLeaf(Vec3 at) {
        // Once it moves it counts for the side it is going to.
        double far = (at.x - hinge.x) * (phase == Phase.TURNS ? -side() : side());
        return far > IN - 0.3 && far < OUT + 0.15 && at.z > corner.getZ() - 0.3 && at.z < corner.getZ() + length + 0.3;
    }

    /** The height of what lies here to stand on. */
    public double floor(Vec3 at) {
        return corner.getY() + (onLeaf(at) ? 1 + CLEAR : 0);
    }

    public boolean lies() {
        return phase == Phase.LIES;
    }

    public int pressedNow() {
        return pressed.size();
    }

    /** Puts a loose thing on the book, with the middle of its underside here. */
    public @Nullable UUID put(ServerLevel level, Loose kind, Vec3 at) {
        UUID made = PhysicsRegistry.track(level, owner, kind.make(level, BlockPos.containing(at.x - kind.wide() / 2.0 + 0.5, at.y + 0.1, at.z - kind.deep() / 2.0 + 0.5), owner));
        if (made != null) things.put(made, kind);
        return made;
    }

    /** The body of a loose thing, or null while it lies between two pages. */
    public @Nullable UUID body(Loose kind) {
        for (Map.Entry<UUID, Loose> thing : things.entrySet()) if (thing.getValue() == kind) return thing.getKey();
        return null;
    }

    /** Whether a loose thing is in the air. */
    public boolean flies(UUID thing) {
        return thrown.stream().anyMatch(t -> t.id.equals(thing));
    }

    // ---- KinematicMover.Path

    @Override
    public Vec3 offset(double seconds) {
        return new Vec3(0, CLEAR, 0);
    }

    @Override
    public double roll(double seconds) {
        double turned = phase == Phase.TURNS ? Turning.angle(clock) : 0;
        return over ? Math.PI - turned : turned;
    }

    @Override
    public Vec3 own() {
        return own;
    }

    @Override
    public double topSpeed() {
        return 25;
    }

    @Override
    public double topSpin() {
        return 4;
    }

    // ---- Before every physics substep

    static void physics(ServerLevel level, double seconds) {
        for (Page page : ALL.values()) {
            if (page.level != level.dimension()) continue;
            if (page.phase == Phase.TURNS) page.clock += seconds;
            if (!page.thrown.isEmpty()) page.carry(level, seconds);
        }
    }

    private void carry(ServerLevel level, double seconds) {
        flown += seconds * 20;
        double way = over ? -1 : 1;
        for (Iterator<Thrown> it = thrown.iterator(); it.hasNext();) {
            Thrown thing = it.next();
            Quaterniond round = new Quaterniond().rotateZ(way * Turning.round(flown));
            Vector3d at = round.transform(new Vector3d(thing.from.x, thing.from.y, thing.from.z));
            Vec3 target = hinge.add(at.x, at.y + Turning.lift(flown, liftEnd), at.z);
            boolean alive = SableBridge.drive(level, thing.id, null, target, round.mul(thing.turned), seconds, 90, 12);
            // Held for a moment where it lands, or it would keep the speed it came with.
            if (!alive || flown > Turning.TICKS + 2) it.remove();
        }
    }

    // ---- Once a tick

    static void tick(ServerLevel level) {
        if (ALL.isEmpty()) return;
        ALL.values().removeIf(page -> page.level == level.dimension() && !SableBridge.exists(level, page.id));
        for (Page page : List.copyOf(ALL.values())) if (page.level == level.dimension()) page.step(level);
    }

    /** Turns the page. False while it is still turning. */
    public boolean turn(ServerLevel level) {
        if (phase != Phase.LIES || !rules.mayTurn(level)) return false;
        phase = Phase.WARNS;
        since = 0;
        play(level, hinge, SoundEvents.BOOK_PAGE_TURN, 2, 0.6f);
        return true;
    }

    private void step(ServerLevel level) {
        since++;
        switch (phase) {
            case LIES -> {
                if (since % ROW == 0) stand(level);
                win(level);
            }
            case WARNS -> warn(level);
            case TURNS -> turning(level);
        }
    }

    private void warn(ServerLevel level) {
        if (since % 2 == 0 && fold(level)) play(level, hinge, SoundEvents.BAMBOO_BREAK, 1, 0.8f);
        if (since % 4 == 0) {
            for (int along = 0; along <= length; along++) spark(level, ParticleTypes.END_ROD, hinge.add(0, 1.2, along - length / 2.0));
            for (LivingEntity one : riders(level)) mark(level, landing(one.position()), 0.6);
            for (UUID thing : loose(level, true)) mark(level, landing(SableBridge.position(level, thing)), 0.9);
        }
        if (since == WARNING - Turning.AHEAD) letGo(level);
        if (since < WARNING) return;
        while (fold(level)) { }
        phase = Phase.TURNS;
        since = 0;
        clock = 0;
        printed = false;
        down = false;
        play(level, hinge, SoundEvents.ENDER_DRAGON_FLAP, 1.5f, 0.8f);
    }

    private void turning(ServerLevel level) {
        double angle = Turning.angle(clock);
        if (!printed && angle > Math.PI / 2) {
            printed = true;
            print(level, over ? front : back);
            play(level, hinge.add(0, 8, 0), SoundEvents.BOOK_PAGE_TURN, 3, 0.5f);
        }
        if (!down && angle >= Math.PI) {
            down = true;
            play(level, hinge.add(-side() * 8, 0, 0), SoundEvents.WOOL_FALL, 2, 0.6f);
        }
        press(level, angle);
        unpress(level, angle);
        aside(level, angle);
        if (since < DONE) return;
        over = !over;
        clock = 0;
        phase = Phase.LIES;
        since = 0;
        passengers.removeIf(one -> !one.isAlive());
        rules.landed(level, List.copyOf(passengers), puller != null && !puller.hasDisconnected() ? puller : null);
        passengers.clear();
        puller = null;
    }

    /** Which way is out on the side the leaf lies on: 1 is east. */
    private int side() {
        return over ? -1 : 1;
    }

    public Vec3 landing(Vec3 at) {
        double far = Math.abs(at.x - hinge.x);
        boolean rides = (at.x - hinge.x) * side() > 0 && far > IN - 0.3;
        // Whoever stood half over the edge comes down on it.
        return new Vec3(rides ? hinge.x - side() * Math.min(far, OUT - 0.4) : at.x, hinge.y + Turning.HALF_THICK, at.z);
    }

    private void mark(ServerLevel level, Vec3 at, double wide) {
        for (int i = 0; i < 10; i++) {
            double turn = Math.PI * 2 * i / 10;
            spark(level, ParticleTypes.END_ROD, at.add(Math.cos(turn) * wide, 0.15, Math.sin(turn) * wide));
        }
    }

    /** Everybody the leaf sweeps over, on either side of the hinge. */
    List<LivingEntity> riders(ServerLevel level) {
        AABB book = new AABB(hinge.x - OUT - 0.3, corner.getY() - 0.5, corner.getZ() - 0.3, hinge.x + OUT + 0.3, corner.getY() + 7, corner.getZ() + length + 0.3);
        return level.getEntitiesOfClass(LivingEntity.class, book, one -> one.isAlive() && !one.isSpectator() && Math.abs(one.getX() - hinge.x) < OUT + 0.15 && !(one instanceof Player player && player.getAbilities().flying));
    }

    /** The loose things on the leaf, or on the bare page it is going to lie on. */
    private List<UUID> loose(ServerLevel level, boolean onLeaf) {
        List<UUID> out = new ArrayList<>();
        for (SableBridge.Body body : SableBridge.bodies(level)) {
            if (body.id().equals(id) || body.pinned() || KinematicMover.isPlatform(level, body.id())) continue;
            double far = (body.position().x - hinge.x) * side() * (onLeaf ? 1 : -1), along = body.position().z - corner.getZ(), up = body.position().y - corner.getY();
            if (far > IN - 0.5 && far < OUT + 0.6 && along > -0.6 && along < length + 0.6 && up > (onLeaf ? 0.8 : -0.5) && up < 8) out.add(body.id());
        }
        return out;
    }

    /** Everybody and everything goes up while the leaf still lies. */
    private void letGo(ServerLevel level) {
        passengers.clear();
        for (LivingEntity one : riders(level)) {
            boolean player = one instanceof Player;
            if (!player && onLeaf(one.position())) passengers.add(one);
            double x = Turning.sideways(landing(one.position()).x - one.getX(), one.onGround(), player);
            one.setDeltaMovement(x, Turning.upwards(player), 0);
            one.hurtMarked = true;
            one.fallDistance = 0;
            Passing.start(one, id, Turning.TICKS + 3);
            if (!player) one.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, Turning.TICKS + DAZED, 5, false, false));
        }
        play(level, hinge.add(side() * 8, 1, 0), SoundEvents.SLIME_BLOCK_FALL, 2, 0.7f);
        play(level, hinge.add(side() * 8, 1, 0), SoundEvents.PLAYER_ATTACK_SWEEP, 2, 0.6f);
        thrown.clear();
        flown = 0;
        double top = 0;
        for (UUID thing : loose(level, true)) {
            SableBridge.Body body = SableBridge.info(level, thing);
            Quaterniond turned = SableBridge.turned(level, thing);
            if (body == null || turned == null) continue;
            Vec3 from = body.position().subtract(hinge);
            thrown.add(new Thrown(thing, from, turned));
            // Upside down, the highest of them is the one that touches the page.
            top = Math.max(top, from.y + (body.box().maxY - body.position().y));
        }
        liftEnd = top + Turning.HALF_THICK + 0.05;
        rules.thrown();
    }

    /** Whoever walks in under a leaf that is coming down is pushed out at the end they are nearer to. */
    private void aside(ServerLevel level, double angle) {
        if (angle < Math.PI / 2 || angle >= Math.PI) return;
        for (LivingEntity one : riders(level)) {
            double far = -(one.getX() - hinge.x) * side(), over = one.getY() - hinge.y;
            if (far < IN || over > far * Math.tan(Math.PI - angle)) continue;
            double end = one.getZ() < hinge.z ? -1 : 1;
            boolean out = OUT - far < length / 2.0 - Math.abs(one.getZ() - hinge.z);
            one.setDeltaMovement(out ? -side() * 1.2 : 0, 0.3, out ? 0 : end * 1.2);
            one.hurtMarked = true;
        }
    }

    /** Takes loose things into the book just before the leaf comes down on them. */
    private void press(ServerLevel level, double angle) {
        if (angle < Math.PI / 2 || angle >= Math.PI) return;
        for (UUID thing : loose(level, false)) {
            Loose kind = things.get(thing);
            SableBridge.Body body = SableBridge.info(level, thing);
            if (kind == null || body == null || flies(thing)) continue;
            // What was thrown is over the leaf by now, this is under it.
            double far = Math.abs(body.position().x - hinge.x), under = body.box().maxY - hinge.y;
            if (body.position().y > corner.getY() + 3 || far * Math.tan(Math.PI - angle) > under + 1.2) continue;
            pressed.add(new Pressed(kind, far, body.position().z - corner.getZ(), !over));
            things.remove(thing);
            SableBridge.remove(level, List.of(thing));
            Vec3 at = body.position();
            level.sendParticles(ParticleTypes.POOF, at.x, at.y, at.z, 12, 0.5, 0.1, 0.5, 0.05);
            play(level, at, SoundEvents.WOOL_PLACE, 1.5f, 0.5f);
        }
    }

    /** Lets them out again once the leaf is off them. */
    private void unpress(ServerLevel level, double angle) {
        if (angle < Math.PI / 4) return;
        for (Pressed one : List.copyOf(pressed)) {
            if (one.west != over) continue;
            pressed.remove(one);
            Vec3 at = new Vec3(hinge.x + side() * one.out, corner.getY(), corner.getZ() + one.along);
            put(level, one.kind, at);
            play(level, at, SoundEvents.CHICKEN_EGG, 1.5f, 0.8f);
        }
    }

    // ---- What stands on it

    private BlockPos onFront(BlockPos at) {
        return ownCorner.offset(at.getX(), 1 + at.getY(), at.getZ());
    }

    private BlockPos onBack(BlockPos at) {
        return ownCorner.offset(at.getX(), -1 - at.getY(), at.getZ());
    }

    private BlockPos onEast(BlockPos at) {
        return corner.offset(at);
    }

    private BlockPos onWest(BlockPos at) {
        return corner.offset(-1 - at.getX(), at.getY(), at.getZ());
    }

    private void stand(ServerLevel level) {
        boolean moved = over ? night.rise(level, this::onBack, pos -> free(level, pos)) | east.rise(level, this::onEast, pos -> free(level, pos))
                : day.rise(level, this::onFront, pos -> free(level, pos)) | west.rise(level, this::onWest, pos -> free(level, pos));
        if (over && won()) moved |= prize.scene.rise(level, this::onBack, pos -> free(level, pos));
        if (fold != null) moved |= fold.rise(level, this::onEast, pos -> free(level, pos));
        if (moved) play(level, hinge, SoundEvents.BAMBOO_PLACE, 1.2f, 0.8f + level.random.nextFloat() * 0.3f);
    }

    private boolean fold(ServerLevel level) {
        boolean moved = over ? night.fold(level, this::onBack) | east.fold(level, this::onEast) : day.fold(level, this::onFront) | west.fold(level, this::onWest);
        if (prize != null) moved |= prize.scene.fold(level, this::onBack);
        if (fold != null) moved |= fold.fold(level, this::onEast);
        return moved;
    }

    /** Folds what stands on the bare pages, for when the leaf is taken away. */
    public void tidy(ServerLevel level) {
        east.foldAll(level, this::onEast);
        west.foldAll(level, this::onWest);
        if (fold != null) fold.foldAll(level, this::onEast);
    }

    /** Nobody and nothing loose is where a block wants to stand. */
    private boolean free(ServerLevel level, BlockPos pos) {
        AABB box = AABB.ofSize(SableBridge.toWorld(level, pos.getCenter()), 1, 1, 1).deflate(0.02);
        if (!level.getEntitiesOfClass(LivingEntity.class, box, one -> !one.isSpectator()).isEmpty()) return false;
        for (UUID thing : things.keySet()) {
            SableBridge.Body body = SableBridge.info(level, thing);
            if (body != null && body.box().deflate(0.1).intersects(box)) return false;
        }
        return true;
    }

    private void print(ServerLevel level, BiFunction<Integer, Integer, BlockState> picture) {
        for (int out = IN; out < OUT; out++) {
            for (int along = 0; along < length; along++) level.setBlock(ownCorner.offset(out, 0, along), picture.apply(out, along), FLAGS);
        }
    }

    private void win(ServerLevel level) {
        if (prize == null || prize.won || !over || since < 10) return;
        for (UUID thing : things.keySet()) {
            Vec3 at = SableBridge.position(level, thing);
            if (at == null || !prize.place.contains(hinge.x - at.x, at.y - corner.getY(), at.z - corner.getZ())) continue;
            prize.won = true;
            play(level, at, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1, 1);
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, at.x, at.y + 1, at.z, 60, 0.6, 0.6, 0.6, 0.4);
            for (ServerPlayer player : level.players()) {
                if (player.position().distanceToSqr(hinge) < 60 * 60) player.displayClientMessage(Component.translatable("killclaude.page.won"), true);
            }
            return;
        }
    }

    /** Turns the page this red block belongs to: one of its own leaf, or one of the book round it. */
    static boolean pull(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        UUID body = SableBridge.bodyAt(level, pos);
        Page nearest = null;
        for (Page page : ALL.values()) {
            if (page.level != level.dimension() || (body == null ? page.away(pos) > REACH : !body.equals(page.id))) continue;
            if (nearest == null || page.away(pos) < nearest.away(pos)) nearest = page;
        }
        if (nearest == null) return false;
        if (nearest.turn(level)) nearest.puller = player;
        return true;
    }

    /** Blocks between here and the two pages. Books stand close together on a shelf. */
    private double away(BlockPos pos) {
        Vec3 at = pos.getCenter();
        double x = Math.max(0, Math.abs(at.x - hinge.x) - OUT), z = Math.max(0, Math.abs(at.z - hinge.z) - length / 2.0);
        return Math.max(Math.abs(at.y - hinge.y) - 20, Math.hypot(x, z));
    }

    static void spark(ServerLevel level, ParticleOptions what, Vec3 at) {
        level.sendParticles(what, at.x, at.y, at.z, 1, 0, 0, 0, 0);
    }

    static void play(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch);
    }
}
