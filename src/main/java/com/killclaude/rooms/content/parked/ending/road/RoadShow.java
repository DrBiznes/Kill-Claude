package com.killclaude.rooms.content.parked.ending.road;

import static com.killclaude.rooms.content.parked.ending.road.LongWay.CRASH;
import static com.killclaude.rooms.content.parked.ending.road.LongWay.DEAD_END;
import static com.killclaude.rooms.content.parked.ending.road.LongWay.LOW;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.rooms.content.parked.ending.GrokVoice;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Prop;
import com.killclaude.rooms.level.show.Show;
import com.killclaude.run.together.Gather;
import com.killclaude.sound.Conductor;
import com.killclaude.sound.MusicPayload.Focus;
import com.killclaude.sound.Tracks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * What happens along the way, from the crash to the door (docs/FINALE.md §1b to §1d), and the light that goes ahead. The rooms with
 * the seam run themselves ({@link SeamRooms}). Nothing here is saved: a run that is left starts the road again.
 */
final class RoadShow extends Show {
    /** Blocks a tick the road falls away: slower than a walk, so only who stands still is caught. Far behind the last player it hurries. */
    private static final double PACE = 3.4 / 20, HURRY = 11.0 / 20;
    /** So close behind the last player it goes at its own pace again. */
    private static final double BEHIND = 16;
    /** Ticks between the first step on it and the first block that goes. */
    private static final int HEAD_START = 60;
    /** How far ahead of the edge somebody is put back who went down with it. */
    private static final int AHEAD = 15;
    private static final int SAND_EVERY = 14, SAND_WARNS = 26, SAND_FALLS = 7;
    private static final double SAND_RADIUS = 1.9, SAND_HURTS = 4;
    private static final int MOST_DEBRIS = 36;

    /** How far north somebody has to be for each thing the loudspeakers say. The last stretch is quiet. */
    static final int[] SPEAKERS = {-6, -52, -98, -142, -186, -246, -306, -366, -452, -520, -590, -655, -725};

    /** Where each playground button starts, by its id: feet and which way is ahead. */
    private static @Nullable Vec3 startsAt;

    static void startAt(@Nullable Vec3 spot) {
        startsAt = spot;
    }

    private enum Part { VERSIONS, CRASH, DRIVE, SHORE, DONE }

    private record Debris(Prop prop, int until) {}

    /** A load of sand on its way. */
    private static final class Load {
        final Vec3 at;
        final int due;
        @Nullable Prop prop;

        Load(Vec3 at, int due) {
            this.at = at;
            this.due = due;
        }
    }

    private final Falling road;
    private final List<Debris> debris = new ArrayList<>();
    private final List<Load> loads = new ArrayList<>();
    private @Nullable Part heard;
    private Part part = Part.VERSIONS;
    private @Nullable Drive drive;
    private boolean placed;
    /** Everything south of this is gone, and when it started. */
    private double edge = CRASH + 1;
    private int crashed;
    /** Whoever built all this. Nobody says his name before the last fight. */
    private final GrokVoice voice;
    private int speaker;
    private @Nullable Prop light;
    private Vec3 lightHome = Vec3.ZERO, lightAt = Vec3.ZERO;

    RoadShow(LiveSite live, Falling road) {
        super(live);
        this.road = road;
        this.voice = new GrokVoice(live);
    }

    private void speak(List<ServerPlayer> here, double first) {
        if (part == Part.SHORE || part == Part.DONE) {
            voice.stop();
            return;
        }
        if (speaker >= SPEAKERS.length || first > SPEAKERS[speaker] || voice.talking()) return;
        // Whoever is fast misses some.
        while (speaker + 1 < SPEAKERS.length && first <= SPEAKERS[speaker + 1]) speaker++;
        String key = "road." + ++speaker;
        ServerPlayer front = here.stream().min(java.util.Comparator.comparingDouble(this::z)).orElseThrow();
        voice.say(key, front.position().add(0, 8, -14), 4);
        Component line = Component.translatable("killclaude.ending.speaker.says", Component.translatable("killclaude.ending." + key)).withStyle(net.minecraft.ChatFormatting.GRAY);
        site.run.party().forEach(p -> p.sendSystemMessage(line));
    }

    @Override
    protected boolean play() {
        List<ServerPlayer> here = site.playersHere().stream().filter(p -> !p.isSpectator()).toList();
        if (here.isEmpty()) return false;
        if (!placed) place();
        double first = here.stream().mapToDouble(this::z).min().orElse(0);
        switch (part) {
            case VERSIONS -> versions(here, first);
            case CRASH -> crash(here, first);
            case DRIVE -> drive(here);
            case SHORE -> shore(here);
            case DONE -> { }
        }
        music();
        speak(here, first);
        tidyUp();
        guide(first);
        return false;
    }

    private void music() {
        if (part == heard || part == Part.DONE) return;
        heard = part;
        switch (part) {
            case VERSIONS -> Conductor.cue(site.run, Tracks.ROAD_VERSIONS, Focus.OPEN);
            case CRASH -> Conductor.cue(site.run, Tracks.ROAD_FALLS, Focus.INSIDE);
            case DRIVE -> Conductor.cue(site.run, Tracks.ROAD_DRIVE, Focus.INSIDE);
            default -> Conductor.cue(site.run, Tracks.ROAD_HOME, Focus.OPEN);
        }
    }

    /** For practice: straight to a later stretch. */
    private void place() {
        placed = true;
        Vec3 to = startsAt;
        startsAt = null;
        if (to == null) return;
        if (to.z < LongWay.SHORE) part = Part.SHORE;
        else if (to.z < DEAD_END) part = Part.DRIVE;
        send(site.playersHere(), to);
        if (part == Part.DRIVE) drive = new Drive(site, to.z < LongWay.BOULEVARD);
    }

    private void send(List<ServerPlayer> who, Vec3 to) {
        int i = 0;
        for (ServerPlayer player : who) {
            Vec3 spot = site.site.world(to.add(i % 2 * 1.2, 0, i / 2 * 1.2));
            i++;
            site.forgetGround(player, spot);
            site.run.teleport(player, spot, 180);
        }
    }

    private double z(ServerPlayer player) {
        return player.getZ() - site.site.origin.getZ();
    }

    private Vec3 local(ServerPlayer player) {
        return player.position().subtract(Vec3.atLowerCornerOf(site.site.origin));
    }

    // ---- Into the second stretch ----------------------------------------------------------------

    private void versions(List<ServerPlayer> here, double first) {
        if (first > CRASH + 14) return;
        // Everybody stands before the crash, or the one who is there first waits for them a moment.
        ServerPlayer leader = site.run.countdowns().tick("long_way/crash", Gather.Kind.DOOR, p -> site.run.siteOf(p) == site && z(p) < CRASH + 14,
                Component.translatable("killclaude.long_way.ahead"), true);
        if (leader == null && first > CRASH - 2) return;
        ServerPlayer front = leader != null ? leader : here.stream().min(java.util.Comparator.comparingDouble(this::z)).orElseThrow();
        site.run.bring(site, front, p -> z(p) > CRASH + 14);
        site.run.reviveAll();
        part = Part.CRASH;
        crashed = t;
        site.sound(BlockPos.containing(0, LongWay.HIGH, CRASH), SoundEvents.GENERIC_EXPLODE.value(), 6f, 0.6f);
        site.sound(BlockPos.containing(0, LongWay.HIGH, CRASH), SoundEvents.GLASS_BREAK, 4f, 0.5f);
        particles(ParticleTypes.FLASH, new Vec3(0.5, LongWay.HIGH + 3, CRASH - 2), 3, 1.5, 0);
        particles(ParticleTypes.END_ROD, new Vec3(0.5, LongWay.HIGH + 3, CRASH - 2), 120, 4, 0.3);
        for (ServerPlayer p : here) site.run.title(p, Component.translatable("killclaude.long_way.ahead"), null);
    }

    // ---- Everything at once ---------------------------------------------------------------------

    private void crash(List<ServerPlayer> here, double first) {
        if (t - crashed > HEAD_START && edge > DEAD_END + 1) {
            int before = Mth.ceil(edge);
            double last = here.stream().mapToDouble(this::z).max().orElse(edge);
            edge -= Mth.clampedLerp(PACE, HURRY, (edge - last - BEHIND) / 12);
            for (int z = before - 1; z >= Mth.ceil(edge); z--) goes(z);
        }
        for (ServerPlayer player : here) keepAhead(player);
        if (inside(first, Everything.SAND - 3, Everything.CAKE + 6) && t % SAND_EVERY == 0) aim(here);
        loads.removeIf(this::fall);
        if (t % 5 == 0) for (int i = 0; i < 4; i++) crumble(Mth.floor(edge) - site.level.random.nextInt(3));
        if (here.stream().allMatch(p -> z(p) < DEAD_END - 1)) {
            part = Part.DRIVE;
            drive = new Drive(site, false);
            site.run.reviveAll();
            loads.forEach(l -> { if (l.prop != null) l.prop.discard(); });
            loads.clear();
        }
    }

    private static boolean inside(double z, int south, int north) {
        return z <= south && z >= north;
    }

    private boolean hall(double z) {
        return z <= Everything.REEF && z > Everything.FORGE;
    }

    /** One row of the road: it drops, or in the drowned hall the water has got to it. */
    private void goes(int z) {
        if (hall(z)) {
            flood(z);
            return;
        }
        List<BlockPos> row = road.rows().get(z);
        if (row == null) return;
        int dropped = 0;
        for (BlockPos p : row) {
            BlockState was = site.level.getBlockState(site.site.world(p));
            if (was.isAir()) continue;
            site.set(p, Blocks.AIR.defaultBlockState());
            if (dropped < 2 && debris.size() < MOST_DEBRIS && site.level.random.nextInt(9) == 0) {
                dropped++;
                drop(p, was);
            }
        }
        if (z % 3 == 0) site.sound(new BlockPos(0, road.spot(z).getY(), z), SoundEvents.DEEPSLATE_BREAK, 3f, 0.5f);
    }

    private void drop(BlockPos p, BlockState state) {
        Vec3 at = Vec3.atLowerCornerOf(p);
        Prop prop = Prop.block(site, "kc_road_debris", state, at, new Vector3f(1));
        var random = site.level.random;
        site.after(1, () -> prop.pose(at.add(random.nextDouble() * 6 - 3, -30, random.nextDouble() * 6 - 3),
                new Quaternionf().rotateXYZ(random.nextFloat() * 4, random.nextFloat() * 4, 0), new Vector3f(0.8f), 30));
        debris.add(new Debris(prop, t + 32));
    }

    /** Dust from the rows that go next. */
    private void crumble(int z) {
        List<BlockPos> row = hall(z) ? null : road.rows().get(z);
        if (row == null || row.isEmpty()) return;
        BlockPos p = row.get(site.level.random.nextInt(Math.min(row.size(), 14)));
        particles(new BlockParticleOption(ParticleTypes.BLOCK, site.site.authored(p)), Vec3.atCenterOf(p).add(0, 0.7, 0), 6, 0.4, 0.05);
    }

    private void flood(int z) {
        for (int x = -Everything.HALF; x <= Everything.HALF; x++) for (int y = LOW + 1; y < LOW + Everything.HALL_HIGH; y++) {
            BlockPos p = new BlockPos(x, y, z);
            if (site.site.volume.isAir(x, y, z)) site.set(p, Blocks.WATER.defaultBlockState());
        }
        particles(ParticleTypes.SPLASH, new Vec3(0.5, LOW + 3, z), 40, 3, 0.2);
        if (z % 3 == 0) site.sound(new BlockPos(0, LOW + 2, z), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2f, 0.6f);
    }

    /** Nobody is put back on ground that is about to go, and the tide pushes whoever it has caught. */
    private void keepAhead(ServerPlayer player) {
        double z = z(player);
        Vec3 last = site.lastGround(player).subtract(Vec3.atLowerCornerOf(site.site.origin));
        if (last.z > edge - AHEAD / 2.0) {
            int to = Mth.floor(edge) - AHEAD;
            // Near the end that is firm ground: the last rows go too.
            BlockPos spot = to > DEAD_END ? road.spot(to) : new BlockPos(0, LOW + 1, DEAD_END - 3);
            site.safeAt(player, site.site.world(Vec3.atBottomCenterOf(spot)));
        }
        if (hall(z) && player.isInWater()) {
            player.setDeltaMovement(player.getDeltaMovement().multiply(0.6, 1, 0).add(0, 0, -0.42));
            player.hurtMarked = true;
            if (t % 20 == 0) hurt(player, 1);
        }
    }

    private void hurt(ServerPlayer player, double amount) {
        Combat.api().damage(DamageEvent.of(null, player, KcIds.id("long_way"), DamageEvent.Kind.AREA, amount).noCrit().hitStop(0));
    }

    /** A load of sand for a place somebody is about to run through. */
    private void aim(List<ServerPlayer> here) {
        var random = site.level.random;
        ServerPlayer at = here.get(random.nextInt(here.size()));
        int z = Mth.floor(z(at)) - 4 - random.nextInt(9);
        if (!inside(z, Everything.SAND - 3, Everything.CAKE + 6)) return;
        double x = Mth.clamp(local(at).x + random.nextDouble() * 6 - 3, -3.5, 4.5);
        loads.add(new Load(new Vec3(x, Everything.SAND_FLOOR + 1, z + 0.5), t + SAND_WARNS + SAND_FALLS));
    }

    /** @return true once it is down */
    private boolean fall(Load load) {
        int left = load.due - t;
        if (left > SAND_FALLS) {
            // The ring closes until the sand is there.
            double r = SAND_RADIUS;
            for (int i = 0; i < 12; i++) {
                double a = i * Math.PI / 6 + t * 0.05;
                particles(dust(0xD97757, 1.3f), load.at.add(Math.cos(a) * r, 0.1, Math.sin(a) * r), 1, 0, 0);
            }
            return false;
        }
        Vec3 corner = load.at.add(-1.5, 0, -1.5);
        if (load.prop == null) load.prop = Prop.block(site, "kc_road_sand", Blocks.SAND.defaultBlockState(), corner.add(0, 24, 0), new Vector3f(3));
        else if (left == SAND_FALLS - 1) load.prop.pose(corner, new Quaternionf(), new Vector3f(3), SAND_FALLS - 1);
        if (left > 0) return false;
        load.prop.discard();
        particles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()), load.at.add(0, 0.6, 0), 60, 1.1, 0.1);
        site.sound(BlockPos.containing(load.at), SoundEvents.SAND_BREAK, 2f, 0.6f);
        Vec3 w = site.site.world(load.at);
        List<ServerPlayer> hit = site.playersHere().stream().filter(p -> !p.isSpectator() && Math.abs(p.getY() - w.y) < 3 && Math.hypot(p.getX() - w.x, p.getZ() - w.z) < SAND_RADIUS + 0.2).toList();
        hit.forEach(p -> hurt(p, SAND_HURTS));
        // A low heap stays, unless somebody is under it.
        BlockPos middle = BlockPos.containing(load.at);
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            BlockPos p = middle.offset(x, 0, z);
            if (Math.abs(x) + Math.abs(z) == 2 || !site.level.getBlockState(site.site.world(p)).isAir() || site.level.getBlockState(site.site.world(p.below())).isAir()) continue;
            if (hit.isEmpty() && site.level.getEntitiesOfClass(ServerPlayer.class, new AABB(site.site.world(p))).isEmpty()) site.set(p, Blocks.SANDSTONE_SLAB.defaultBlockState());
        }
        return true;
    }

    // ---- The dead end and home ------------------------------------------------------------------

    private void drive(List<ServerPlayer> here) {
        if (drive == null || !drive.tick(here)) return;
        part = Part.SHORE;
        site.run.reviveAll();
        // Whoever flew stands there already.
        List<ServerPlayer> behind = site.playersHere().stream().filter(p -> z(p) > LongWay.SHORE + 4).toList();
        if (!behind.isEmpty()) site.run.arrive(site, "shore", behind);
    }

    private void shore(List<ServerPlayer> here) {
        Vec3 door = site.site.world(Vec3.atBottomCenterOf(HomeShore.DOOR));
        if (site.run.countdowns().tick("long_way/door", Gather.Kind.DOOR, p -> site.run.siteOf(p) == site && p.position().distanceTo(door) < 4.5,
                Component.translatable("killclaude.long_way.door"), true) == null) return;
        part = Part.DONE;
        site.sound(HomeShore.DOOR, SoundEvents.WOODEN_DOOR_OPEN, 2f, 0.7f);
        site.run.finishStage(30);
    }

    // ---- The light ahead ------------------------------------------------------------------------

    /** What is left of Claude: it keeps a dozen blocks ahead of whoever is in front. */
    private void guide(double first) {
        if (t % 5 != 0) return;
        Vec3 want = ahead(first - 12).add(Math.sin(t * 0.05) * 1.5, Math.sin(t * 0.09) * 0.4, 0);
        lightAt = lightAt == Vec3.ZERO || lightAt.distanceTo(want) > 60 ? want : lightAt.lerp(want, 0.3);
        if (light == null || light.gone() || lightHome.distanceTo(lightAt) > 40) {
            if (light != null) light.discard();
            lightHome = lightAt;
            light = Prop.block(site, "kc_road_light", Blocks.SHROOMLIGHT.defaultBlockState(), lightAt, new Vector3f(0.45f));
        }
        float turn = t * 0.06f;
        light.pose(lightAt, new Quaternionf().rotateY(turn), new Vector3f(0.45f), 6);
        particles(dust(0xFFB067, 1.1f), lightAt.add(0, 0.2, 0), 2, 0.25, 0);
    }

    private Vec3 ahead(double z) {
        if (part == Part.SHORE || part == Part.DONE) {
            double to = Math.max(z, HomeShore.DOOR.getZ() - 2);
            return new Vec3(HomeShore.street(Mth.floor(to)) + 0.5, HomeShore.ground((int) HomeShore.street(Mth.floor(to)), Mth.floor(to)) + 3.5, to);
        }
        if (z > CRASH) return new Vec3(0.5, LongWay.HIGH + 3.5, z);
        if (z < DEAD_END) {
            // Over the walls, and in front of the first one until somebody sits in a machine.
            boolean off = drive != null && drive.moving();
            return new Vec3(0.5, LOW + (off ? 15.5 : 6.5), Math.max(z - 8, off ? LongWay.GATE + 8 : LongWay.BOULEVARD + 5));
        }
        return Vec3.atBottomCenterOf(road.spot(Mth.floor(z))).add(0, 2.5, 0);
    }

    private void tidyUp() {
        debris.removeIf(d -> {
            if (t < d.until()) return false;
            d.prop().discard();
            return true;
        });
    }

    @Override
    public void end() {
        voice.stop();
        debris.forEach(d -> d.prop().discard());
        debris.clear();
        loads.forEach(l -> { if (l.prop != null) l.prop.discard(); });
        loads.clear();
        if (light != null) light.discard();
        light = null;
        if (drive != null) drive.end();
        super.end();
    }
}
