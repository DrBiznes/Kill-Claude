package com.killclaude.rooms.content.onboarding.built.playhouse;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.rooms.level.LiveSite;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * The stage of The Playhouse in a run: four painted flats that come down when somebody pulls their rope, and four trapdoors. Both lie to the
 * north, east, south and west of the middle, in that order. Also the strips under the stage. Server thread only.
 */
public final class Stage {
    static final List<Direction> SIDES = List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);
    /** How far out the flats and the trapdoors are, and how high a flat hangs. */
    static final int FLAT = 5, TRAP = 9, HANGS = 8, TALL = 4;
    static final Block[] COLOURS = {Blocks.RED_WOOL, Blocks.YELLOW_WOOL, Blocks.BLUE_WOOL, Blocks.LIME_WOOL};
    /** The handles at the ends of the four ropes, in the same colours. */
    static final net.minecraft.world.item.DyeColor[] ROPES = {net.minecraft.world.item.DyeColor.RED, net.minecraft.world.item.DyeColor.YELLOW, net.minecraft.world.item.DyeColor.BLUE, net.minecraft.world.item.DyeColor.LIME};
    static final BlockState BOARD = Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState(), WARNS = Blocks.OCHRE_FROGLIGHT.defaultBlockState();
    /** What is painted on them in each act, from the bottom. The top row has the colour of the rope. */
    private static final Block[][] PAINT = {{Blocks.GREEN_CONCRETE, Blocks.LIME_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE}, {Blocks.BLUE_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.WHITE_CONCRETE},
            {Blocks.PURPLE_CONCRETE, Blocks.MAGENTA_CONCRETE, Blocks.PINK_CONCRETE}};
    private static final int HOLDS = 160, BLOWN = 120, RESTS = 14;
    private static final double DAMAGE = 30, PLAYER_DAMAGE = 3;
    private static final ResourceLocation HIT = KcIds.id("scenery"), FALL = KcIds.id("trapdoor");
    private static final DustParticleOptions SHADOW = new DustParticleOptions(new Vector3f(1, 1, 1), 1.3f);

    /** One flat. {@code high} is how far over the stage it is. */
    private static final class Flat {
        int high = HANGS, way;
        long until;
        boolean gone;
        @Nullable ServerPlayer by;
    }

    private final LiveSite live;
    private final int x, feet, z;
    private final Flat[] flats = {new Flat(), new Flat(), new Flat(), new Flat()};
    private final boolean[] open = new boolean[4], warned = new boolean[4];
    public final Strips strips;
    private int act;

    Stage(LiveSite live, int x, int feet, int z, boolean solved) {
        this.live = live;
        this.x = x;
        this.feet = feet;
        this.z = z;
        strips = solved ? new Strips(0, 0, 0, 0, 0) : new Strips(Playhouse.START);
        for (int i = 0; i < Strips.COUNT; i++) paintStrip(i);
        live.after(1, this::tick);
    }

    /** The painted cell of a flat at rest: {@code w} from its middle, {@code h} up. */
    static BlockState paint(int side, int act, int w, int h) {
        return (h == TALL - 1 ? COLOURS[side] : h == 1 && Math.abs(w) == 2 ? PAINT[act][0] : PAINT[act][h]).defaultBlockState();
    }

    static BlockPos cell(int x, int y, int z, int side, int out, int w) {
        Direction d = SIDES.get(side), across = d.getClockWise();
        return new BlockPos(x, y, z).relative(d, out).relative(across, w);
    }

    /** The block to pull at. */
    static BlockPos rope(int x, int feet, int z, int side) {
        return cell(x, feet + 1, z, side, 1, 0);
    }

    public BlockPos rope(int side) {
        return rope(x, feet, z, side);
    }

    /** The middle of a trapdoor, or of the stage for -1. In the world. */
    public Vec3 trap(int side) {
        return live.site.world(Vec3.atBottomCenterOf(side < 0 ? new BlockPos(x, feet, z) : cell(x, feet, z, side, TRAP, 0)));
    }

    public boolean isDown(int side) {
        return !flats[side].gone && flats[side].high == 0;
    }

    public boolean ready(int side) {
        Flat f = flats[side];
        return !f.gone && f.way == 0 && live.level.getGameTime() >= f.until;
    }

    /** What the flats show from now on. Those that hang are painted at once, the others when they are up again. */
    void act(int act) {
        this.act = act;
        for (int i = 0; i < 4; i++) if (flats[i].high == HANGS && !flats[i].gone) draw(i, true);
    }

    private void draw(int side, boolean there) {
        for (int w = -2; w <= 2; w++) for (int h = 0; h < TALL; h++) live.set(cell(x, feet + flats[side].high + h, z, side, FLAT, w), there ? paint(side, act, w, h) : Blocks.AIR.defaultBlockState());
    }

    // ---- Ropes ----------------------------------------------------------------------------------------

    void pull(int side, ServerPlayer player) {
        Flat f = flats[side];
        if (!ready(side)) {
            live.sound(rope(side), SoundEvents.CHAIN_HIT, 1f, 0.8f);
            return;
        }
        f.by = player;
        f.way = f.high == 0 ? 1 : -1;
        live.sound(rope(side), SoundEvents.CHAIN_PLACE, 1.6f, f.way < 0 ? 0.8f : 1.2f);
    }

    /** Off it goes, and another comes after a while. */
    void blow(int side) {
        Flat f = flats[side];
        BlockPos mid = cell(x, feet + 1, z, side, FLAT, 0);
        Vec3 at = live.site.world(Vec3.atCenterOf(mid));
        live.level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, PAINT[act][1].defaultBlockState()), at.x, at.y, at.z, 80, 1.6, 1.2, 1.6, 0.25);
        live.sound(mid, SoundEvents.WOOL_BREAK, 2f, 0.6f);
        live.sound(mid, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 0.8f, 1.2f);
        draw(side, false);
        f.gone = true;
        f.way = 0;
        f.high = HANGS;
        f.until = live.level.getGameTime() + BLOWN;
    }

    private void move(int side) {
        Flat f = flats[side];
        long now = live.level.getGameTime();
        if (f.gone) {
            if (now < f.until) return;
            f.gone = false;
            draw(side, true);
            live.sound(rope(side), SoundEvents.CHAIN_PLACE, 1f, 1f);
            return;
        }
        // The counterweight takes it up again by itself.
        if (f.high == 0 && f.way == 0 && now >= f.until - RESTS + HOLDS) f.way = 1;
        if (f.way == 0 || f.way > 0 && now % 2 != 0) return;
        if (f.way < 0) shadow(side);
        draw(side, false);
        f.high += f.way;
        if (f.way < 0 && f.high <= 1) under(side, f.high == 0);
        draw(side, true);
        if (f.high != 0 && f.high != HANGS) return;
        if (f.high == 0) {
            BlockPos mid = cell(x, feet, z, side, FLAT, 0);
            live.sound(mid, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 1.2f, 0.7f);
            Vec3 at = live.site.world(Vec3.atBottomCenterOf(mid));
            live.level.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.1, at.z, 24, 1.4, 0.05, 1.4, 0.04);
        } else {
            draw(side, false);
            draw(side, true);
        }
        f.way = 0;
        f.until = now + RESTS;
    }

    private void shadow(int side) {
        for (int w = -2; w <= 2; w++) {
            Vec3 at = live.site.world(Vec3.atBottomCenterOf(cell(x, feet, z, side, FLAT, w)));
            live.level.sendParticles(SHADOW, at.x, at.y + 0.1, at.z, 2, 0.3, 0, 0.3, 0);
        }
    }

    /** Whoever stands under it is hit, and out from under it: nobody may end up inside. */
    private void under(int side, boolean lands) {
        AABB box = new AABB(live.site.world(cell(x, feet, z, side, FLAT, -2))).minmax(new AABB(live.site.world(cell(x, feet + 2, z, side, FLAT, 2))));
        Direction d = SIDES.get(side);
        Vec3 out = new Vec3(d.getStepX(), 0, d.getStepZ());
        double plane = Vec3.atCenterOf(live.site.world(cell(x, feet, z, side, FLAT, 0))).dot(out);
        ServerPlayer by = flats[side].by != null && !flats[side].by.isRemoved() ? flats[side].by : null;
        for (LivingEntity target : live.level.getEntitiesOfClass(LivingEntity.class, box, e -> !(e instanceof BossEntity) && !e.isSpectator())) {
            double off = target.position().dot(out) - plane, way = off >= 0 ? 1 : -1, needs = 0.55 + target.getBbWidth() / 2 - Math.abs(off);
            Vec3 push = out.scale(way);
            if (needs > 0) {
                Vec3 to = target.position().add(push.scale(needs));
                if (target instanceof ServerPlayer player) player.connection.teleport(to.x, to.y, to.z, player.getYRot(), player.getXRot());
                else target.setPos(to);
            }
            if (!lands) {
                if (target instanceof ServerPlayer player) Combat.api().damage(DamageEvent.of(null, player, HIT, DamageEvent.Kind.AREA, PLAYER_DAMAGE).noCrit().knockback(push.scale(0.4).add(0, 0.2, 0)));
                else if (KitTargeting.isValidTarget(by, target)) Combat.api().damage(DamageEvent.of(by, target, HIT, DamageEvent.Kind.AREA, DAMAGE).noCrit().proc(0, DamageEvent.MAX_PROC_DEPTH).knockback(push.scale(0.6).add(0, 0.3, 0)));
            }
        }
    }

    // ---- Trapdoors ------------------------------------------------------------------------------------

    static List<BlockPos> trapCells(int x, int floor, int z, int side) {
        List<BlockPos> out = new java.util.ArrayList<>();
        for (int o = TRAP - 1; o <= TRAP + 1; o++) for (int w = -2; w <= 2; w++) out.add(cell(x, floor, z, side, o, w));
        return out;
    }

    private void trapdoor(int side, boolean opens, boolean warns) {
        if (open[side] == opens && warned[side] == warns) return;
        if (open[side] != opens) live.sound(cell(x, feet, z, side, TRAP, 0), opens ? SoundEvents.WOODEN_TRAPDOOR_OPEN : SoundEvents.WOODEN_TRAPDOOR_CLOSE, 2f, 0.6f);
        else if (warns) live.sound(cell(x, feet, z, side, TRAP, 0), SoundEvents.NOTE_BLOCK_HAT.value(), 2f, 0.7f);
        open[side] = opens;
        warned[side] = warns;
        for (BlockPos p : trapCells(x, feet - 1, z, side)) live.set(p, opens ? Blocks.AIR.defaultBlockState() : warns ? WARNS : BOARD);
    }

    public boolean isOpen(int side) {
        return open[side];
    }

    private static final int TURN = 110, WARNING = 30;

    private void traps() {
        boolean fall = live.isCleared("play_one") && !live.facts().has(Playhouse.ID, "strips"), turns = live.fighting("play_two");
        long now = live.level.getGameTime() % (TURN * 2);
        for (int i = 0; i < 4; i++) {
            long mine = turns ? now - (i % 2) * TURN : -1;
            trapdoor(i, fall || mine >= WARNING && mine < TURN - 10, turns && mine >= 0 && mine < WARNING);
        }
        // What falls is out of the play.
        if (live.level.getGameTime() % 5 != 0) return;
        AABB below = live.site.world(new AABB(x - 13, feet - 14, z - 13, x + 14, feet - 5, z + 14));
        for (LivingEntity target : live.level.getEntitiesOfClass(LivingEntity.class, below, e -> !(e instanceof BossEntity) && KitTargeting.isValidTarget(null, e))) {
            Combat.api().damage(DamageEvent.of(null, target, FALL, DamageEvent.Kind.AREA, 1000).noCrit().proc(0, DamageEvent.MAX_PROC_DEPTH));
        }
    }

    // ---- Under the stage ------------------------------------------------------------------------------

    void pullStrip(int rope, ServerPlayer player) {
        BlockPos at = Playhouse.stripRope(rope);
        if (live.facts().has(Playhouse.ID, "strips") || !strips.pull(rope)) {
            live.sound(at, SoundEvents.CHAIN_HIT, 1f, 0.8f);
            return;
        }
        live.sound(at, SoundEvents.CHAIN_PLACE, 1.6f, 1f);
        paintStrip(rope);
        paintStrip(Strips.down(rope));
        if (strips.at(rope) == 0) live.sound(at, SoundEvents.NOTE_BLOCK_BELL.value(), 1.4f, 1f);
        if (!strips.solved()) return;
        live.facts().mark(Playhouse.ID, "strips");
        live.openDoor("play_up");
        live.sound(at, SoundEvents.PLAYER_LEVELUP, 1.4f, 1f);
        Vec3 c = live.site.world(new Vec3(x + 0.5, feet - 7, z + 0.5));
        live.level.sendParticles(ParticleTypes.HAPPY_VILLAGER, c.x, c.y, c.z, 40, 0.6, 2, 4, 0);
        act(1);
    }

    private void paintStrip(int strip) {
        Playhouse.strip(strip, strips.at(strip), live::set);
    }

    // ---- Every tick -----------------------------------------------------------------------------------

    private void tick() {
        live.after(1, this::tick);
        for (int i = 0; i < 4; i++) move(i);
        traps();
    }
}
