package com.killclaude.rooms.content.onboarding.built.greenhouse;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.Tag;
import com.killclaude.enemy.boss.GardenerEntity;
import com.killclaude.enemy.boss.SproutEntity;
import com.killclaude.enemy.boss.Waterworks;
import com.killclaude.rooms.block.ValveBlock;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The Greenhouse's garden during a run (docs/BOSSES.md §13): three thirsty flowers, each opened the way the Gardener is in the
 * round of the same number, a fight after each of the first two and the Gardener after the third, then the way up to the wool.
 * What comes next always follows from the facts, so a run that is picked up again goes on by itself.
 */
public final class GardenLessons implements Waterworks.Pipes {
    /** What follows each lesson. The ids are in saved runs, so they stay. */
    public static final List<String> FIGHTS = List.of("greenhouse", "greenhouse_2", "greenhouse_crown");

    private static final int FIRST = 40, BETWEEN = 60, HINT_EVERY = 500, WOOL_HINT_FIRST = 700, WOOL_HINT_EVERY = 1000;

    /** Where everything stands, in level coordinates. @param middle feet on the garden's floor @param pots where the flowers grow from */
    record Plan(BlockPos middle, List<BlockPos> valves, List<BlockPos> pots, double pond, double garden, AABB inside, double crown) {}

    private final LiveSite live;
    private final Plan plan;
    private final Waterworks works;
    private final UUID[] sprouts;
    /** Blocks that grew here during the run and stand in the water like the authored ones. */
    private final Map<BlockPos, BlockState> grown = new HashMap<>();
    private int now, nextAt = FIRST, hintAt, woolAt = WOOL_HINT_FIRST;
    private boolean open;
    /** Layers of water standing here, whoever let it in. */
    private int layers;

    private GardenLessons(LiveSite live, Plan plan) {
        this.live = live;
        this.plan = plan;
        this.sprouts = new UUID[plan.pots().size()];
        this.works = new Waterworks(this, (sound, volume, pitch) -> live.sound(plan.middle(), sound, volume, pitch));
    }

    static void add(Site site, Plan plan) {
        site.onSetup.add(live -> {
            GardenLessons garden = new GardenLessons(live, plan);
            live.memory().put("garden", garden);
            garden.grow();
            if (live.isCleared(FIGHTS.get(2))) live.stage("leaves_lit");
            garden.again();
        });
    }

    public static GardenLessons of(LiveSite live) {
        return (GardenLessons) live.memory().get("garden");
    }

    private void again() {
        live.after(1, () -> {
            tick();
            again();
        });
    }

    /** Flowers watered so far. */
    int done() {
        return live.facts().count("progress", "garden");
    }

    private @Nullable GardenerEntity boss() {
        return live.memory().get("gardener") instanceof GardenerEntity boss && !boss.isRemoved() ? boss : null;
    }

    /** A click on a valve goes to the boss while it is here. */
    void turn(int valve) {
        GardenerEntity boss = boss();
        if (boss != null) boss.turn(valve);
        else works.turn(valve);
    }

    // ---- For the robot ---------------------------------------------------------------------------

    /** The flower to water now, or null between lessons. */
    public @Nullable SproutEntity thirsty() {
        return open ? sprout(done()) : null;
    }

    /** On the grass across from a flower. World coordinates. */
    public Vec3 lookOut(int lesson) {
        Vec3 middle = Vec3.atBottomCenterOf(plan.middle()), out = Vec3.atBottomCenterOf(plan.pots().get(lesson)).subtract(middle);
        return live.site.world(middle.subtract(out.scale(0.35)).add(0, 0.1, 0));
    }

    public Waterworks.Valve valve(int i) {
        return works.valve(i);
    }

    /** Every block the water can touch that is not as it was built, now that it should be dry. */
    public List<BlockPos> leftWet() {
        int r = (int) Math.ceil(plan.pond()) + 1;
        List<BlockPos> out = new java.util.ArrayList<>();
        for (BlockPos at : BlockPos.betweenClosed(plan.middle().offset(-r, 0, -r), plan.middle().offset(r, Waterworks.FULL + 1, r))) {
            BlockState is = live.level.getBlockState(live.site.world(at));
            if (!is.getFluidState().isEmpty() && live.site.authored(at).getFluidState().isEmpty()) out.add(at.immutable());
        }
        return out;
    }

    // ---- What happens ----------------------------------------------------------------------------

    private void tick() {
        List<ServerPlayer> here = live.playersHere().stream().filter(p -> live.site.world(plan.inside()).contains(p.position())).toList();
        if (here.isEmpty()) return;
        now++;
        // Practice goes straight to the boss.
        if ("greenhouse".equals(live.memory().get("practise")) && done() < FIGHTS.size()) {
            live.facts().set("progress", "garden", FIGHTS.size());
            FIGHTS.subList(0, 2).forEach(live::skip);
            grow();
        }
        for (int i = 0; i < sprouts.length; i++) keep(i);
        if (now % 10 == 0) fishOut();
        if (boss() == null) works.tick(false);

        int done = done();
        if (open) {
            if (now < hintAt) return;
            hintAt = now + HINT_EVERY;
            say("lesson" + (done + 1));
        } else if (done > 0 && !live.isCleared(FIGHTS.get(done - 1))) {
            if (now >= nextAt && !live.fighting(FIGHTS.get(done - 1)) && works.water() == 0) {
                if (done == FIGHTS.size()) clearMiddle();
                live.start(FIGHTS.get(done - 1));
            }
        } else if (done < FIGHTS.size()) {
            if (now < nextAt) return;
            open = true;
            hintAt = now + HINT_EVERY;
            works.open(done + 1, live.level.random);
            live.label("garden", Component.translatable("killclaude.greenhouse.thirsty"), 0xFFD36B, Vec3.atBottomCenterOf(plan.pots().get(done)).add(0, 7.2, 0));
            say("lesson" + (done + 1));
        } else if (!live.run.isDone("greenhouse") && here.stream().allMatch(p -> p.getY() < live.site.origin.getY() + plan.crown() - 3) && --woolAt <= 0) {
            woolAt = WOOL_HINT_EVERY;
            say("wool");
        }
    }

    private void say(String line) {
        live.run.say(Component.translatable("killclaude.greenhouse." + line, Component.keybind("key.use")));
    }

    /** After a fight: a moment to look round before the next flower wants something. */
    void breathe() {
        nextAt = now + BETWEEN;
    }

    /** The Gardener is itself again. */
    void freed() {
        live.memory().remove("gardener");
        live.stage("leaves_lit");
        woolAt = WOOL_HINT_FIRST;
    }

    private void watered(int lesson) {
        if (!open || lesson != done()) return;
        open = false;
        nextAt = now + BETWEEN;
        live.facts().set("progress", "garden", lesson + 1);
        works.shut();
        live.hide("garden");
        live.sound(plan.pots().get(lesson), SoundEvents.PLAYER_LEVELUP, 1.2f, 1.2f);
        grow();
        say("watered" + (lesson + 1));
    }

    // ---- The flowers -----------------------------------------------------------------------------

    private @Nullable SproutEntity sprout(int i) {
        return i < sprouts.length && sprouts[i] != null && live.level.getEntity(sprouts[i]) instanceof SproutEntity s && !s.isRemoved() ? s : null;
    }

    private void keep(int i) {
        SproutEntity sprout = sprout(i);
        if (sprout == null) {
            Vec3 at = live.site.world(Vec3.atBottomCenterOf(plan.pots().get(i)));
            if (!live.level.isPositionEntityTicking(BlockPos.containing(at))) return;
            sprout = EnemyEntities.SPROUT.get().create(live.level);
            if (sprout == null) return;
            Vec3 in = live.site.world(Vec3.atBottomCenterOf(plan.middle())).subtract(at);
            sprout.addTag(Site.RUN_TAG);
            sprout.moveTo(at.x, at.y, at.z, KcEnemyEntity.yawOf(in.x, in.z), 0);
            sprout.onWatered(() -> watered(i));
            live.level.addFreshEntity(sprout);
            sprouts[i] = sprout.getUUID();
        }
        boolean drinking = sprout.getEnemyState() == EnemyState.OPEN;
        sprout.be(open && i == done(), works.water() >= (drinking ? Waterworks.FULL - 1 : Waterworks.FULL), i < done());
    }

    /** Something small in the middle, a little bigger after each flower. The third time it is the Gardener. */
    private void grow() {
        int done = Math.min(done(), 2);
        if (live.isCleared(FIGHTS.get(2))) return;
        for (int h = 0; h < done; h++) {
            BlockPos at = plan.middle().above(h);
            BlockState leaves = (h + 1 == done ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
            put(at, leaves);
        }
    }

    private void clearMiddle() {
        for (int h = 0; h < 2; h++) put(plan.middle().above(h), live.site.authored(plan.middle().above(h)));
        Vec3 at = live.site.world(Vec3.atBottomCenterOf(plan.middle()));
        live.level.sendParticles(ParticleTypes.CHERRY_LEAVES, at.x, at.y + 1, at.z, 60, 1, 1, 1, 0.1);
    }

    /** What fell into the pond and can't fly comes back onto the grass, or a fight would end at the bottom of it. */
    private void fishOut() {
        Vec3 middle = live.site.world(Vec3.atBottomCenterOf(plan.middle()));
        AABB pond = AABB.ofSize(middle.add(0, -3, 0), plan.pond() * 2, 5, plan.pond() * 2);
        for (KcEnemyEntity enemy : live.level.getEntitiesOfClass(KcEnemyEntity.class, pond, e -> e.isAlive() && e.isInWater() && e.getY() < middle.y - 0.9)) {
            var entry = EnemyEntities.of(enemy.getType());
            Vec3 out = enemy.position().subtract(middle).multiply(1, 0, 1);
            if (entry == null || !entry.has(Tag.GROUND) || out.lengthSqr() < 1) continue;
            live.level.sendParticles(ParticleTypes.SPLASH, enemy.getX(), middle.y, enemy.getZ(), 30, 0.4, 0.2, 0.4, 0.2);
            Vec3 to = middle.add(out.normalize().scale(plan.garden() - 1.5));
            enemy.teleportTo(to.x, to.y + 0.2, to.z);
            live.level.playSound(null, enemy.blockPosition(), SoundEvents.PLAYER_SPLASH, enemy.getSoundSource(), 0.8f, 1.2f);
        }
    }

    // ---- The water, for the lessons and for the boss -----------------------------------------------

    @Override
    public int valves() {
        return plan.valves().size();
    }

    @Override
    public void showValve(int valve, Waterworks.Valve look) {
        BlockPos at = plan.valves().get(valve).above();
        BlockState was = grown.getOrDefault(at, live.site.authored(at));
        ValveBlock.Look now = switch (look) {
            case READY -> ValveBlock.Look.READY;
            case RESTING -> ValveBlock.Look.RESTING;
            case ROOTED -> ValveBlock.Look.ROOTED;
        };
        put(at, was.setValue(ValveBlock.LOOK, now));
        if (now == ValveBlock.Look.RESTING && was.getValue(ValveBlock.LOOK) == ValveBlock.Look.READY && (open || boss() != null)) gush(valve);
        // Says what to do as long as it is new.
        String tag = "garden_valve_" + valve;
        live.hide(tag);
        String say = !open ? null : now == ValveBlock.Look.READY && done() < 2 ? "turn" : now == ValveBlock.Look.ROOTED ? "pull" : null;
        if (say != null) live.label(tag, Component.translatable("killclaude.greenhouse." + say, Component.keybind("key.use")), 0xFFFFFF, Vec3.atBottomCenterOf(at).add(0, 2.5, 0));
    }

    /** A block that changed for now, wet or dry as the water stands. */
    private void put(BlockPos at, BlockState dry) {
        grown.put(at, dry);
        int layer = at.getY() - plan.middle().getY();
        live.set(at, layer < layers ? wet(dry) : dry);
    }

    /** Water shoots out of the pipe behind a wheel that was just turned. */
    private void gush(int valve) {
        Vec3 middle = Vec3.atBottomCenterOf(plan.middle()), out = Vec3.atBottomCenterOf(plan.valves().get(valve)).subtract(middle);
        Vec3 mouth = live.site.world(middle.add(out.scale(1 + 1.45 / out.length()))).add(0, 4.1, 0);
        for (int t = 0; t < 40; t += 2) {
            live.after(t, () -> live.level.sendParticles(ParticleTypes.SPLASH, mouth.x, mouth.y, mouth.z, 25, 0.25, 0.3, 0.25, 0.4));
        }
    }

    /**
     * Fills a layer or empties it. Water that spreads by itself would soak every fence and stair it touches and leave them soaked,
     * so all of them are filled here, and put back as they were.
     */
    @Override
    public void water(int layer, boolean in) {
        layers = in ? layer + 1 : layer;
        int r = (int) Math.ceil(plan.pond());
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (Math.hypot(dx, dz) > plan.pond()) continue;
                BlockPos at = plan.middle().offset(dx, layer, dz);
                BlockState dry = grown.getOrDefault(at, live.site.authored(at)), wet = wet(dry);
                if (wet != dry) live.set(at, in ? wet : dry);
            }
        }
    }

    /** What a block is under water. Itself, if water changes nothing. */
    private static BlockState wet(BlockState dry) {
        if (dry.hasProperty(BlockStateProperties.WATERLOGGED)) return dry.setValue(BlockStateProperties.WATERLOGGED, true);
        return dry.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty() ? Blocks.WATER.defaultBlockState() : dry;
    }
}
