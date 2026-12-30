package com.killclaude.rooms.content.frontier;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.boss.ExpressEntity;
import com.killclaude.rooms.content.frontier.built.derby.Derby;
import com.killclaude.rooms.content.frontier.built.derby.Ranch;
import com.killclaude.rooms.content.frontier.built.few_shot.FewShot;
import com.killclaude.rooms.content.frontier.built.few_shot.Gallery;
import com.killclaude.rooms.content.frontier.hidden.heist.Heist;
import com.killclaude.rooms.content.frontier.hidden.last_call.LastCall;
import com.killclaude.rooms.content.frontier.hidden.short_fuse.ShortFuse;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Monument;
import com.killclaude.rooms.style.WoolStand;
import com.killclaude.run.Run;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * What a run needs of the land (README §2, §5): the monument and the bell on the turntable, the floor for the last fight, the
 * ways into the branches, and the two wools that are won on the land itself, each in a cage until its game is won.
 *
 * <p>The Derby and Few-Shot are no buildings with a door: the party rides up and starts them at a button. Their wools wait
 * beside them.
 */
public final class FrontierRun {
    private FrontierRun() {}

    static final String DERBY = "derby", FEW_SHOT = "few_shot";
    private static final int F = Frontier.FLOOR, FEET = Frontier.YARD + 1;
    private static final int BELL_X = -8, BELL_Z = 30;
    private static final double ARENA = Town.TABLE;
    /** The buttons that start a heat and a round, and where their wools stand. */
    private static final BlockPos DERBY_BUTTON = new BlockPos(74, F + 2, 68), SHOT_BUTTON = new BlockPos(17, F + 2, 97);
    private static final BlockPos DERBY_WOOL = new BlockPos(70, F + 1, 50), SHOT_WOOL = new BlockPos(13, F + 1, 80);

    static void build(Site site, Sculpt s) {
        Look before = s.look;
        s.look = LastCall.SALOON;
        court(site, s);
        way(site, DERBY, new Vec3(80.5, F + 1, 62.5), -90, new Vec3(86.5, F + 7, 62.5));
        way(site, FEW_SHOT, new Vec3(3.5, F + 1, 88.5), -90, new Vec3(6.5, F + 8, 88.5));
        // Where the party is while it plays: the run knows it as in that branch (Run.enterBuilding), though no door leads there.
        site.arrival("in_" + DERBY, Ranch.LINE_X - 2.5, F + 1, Ranch.MID_Z + Ranch.BEND - 1, -90);
        site.arrival("in_" + FEW_SHOT, Gallery.COUNTER - 1.5, F + 1, 88.5, -90);
        saloon(site, s);
        mine(site, s);
        baggage(site, s);
        prize(site, s, DERBY, DERBY_WOOL, Direction.SOUTH);
        prize(site, s, FEW_SHOT, SHOT_WOOL, Direction.SOUTH);
        // The Derby has no button: Odds-On waits at the gate and is talked to (Derby.host). This is what taking him up on it does.
        site.interacts.add(new Site.Interact("derby_start", DERBY_BUTTON, FrontierRun::startDerby));
        // Nor has Few-Shot: The Barker keeps his booth behind the counter (FewShot.host).
        site.interacts.add(new Site.Interact("few_shot_start", SHOT_BUTTON, FrontierRun::startFewShot));
        site.onSetup.add(FrontierRun::setup);
        steps(site);
        s.look = before;
    }

    /**
     * What the two games ask for, heat by heat and round by round (ROOMS_AND_PUZZLES §4b). They are no buildings, so each has a box of
     * its own to count in: the Derby's is the ranch with its gate and its wool, Few-Shot's the gallery with the booth and its wool.
     */
    private static void steps(Site site) {
        site.hints(DERBY).within(box(64, F - 6, 26, Ranch.EAST + 10, F + 40, 98))
                .step("heat_1", live -> !live.facts().has("progress", "derby_heat_2") && !live.facts().has("progress", DERBY))
                .step("heat_2", live -> !live.facts().has("progress", "derby_heat_3") && !live.facts().has("progress", DERBY))
                .step("heat_3", live -> !live.facts().has("progress", DERBY))
                .step("wool", live -> true);
        site.hints(FEW_SHOT).within(box(0, F - 4, Gallery.Z0 - 4, Gallery.X1 + 1, F + 30, Gallery.Z1 + 4))
                .step("round_1", live -> !live.facts().has("progress", "few_shot_round_2") && !live.facts().has("progress", FEW_SHOT))
                .step("round_2", live -> !live.facts().has("progress", "few_shot_round_3") && !live.facts().has("progress", FEW_SHOT))
                .step("round_3", live -> !live.facts().has("progress", FEW_SHOT))
                .step("wool", live -> true);
    }

    static void startDerby(LiveSite live, ServerPlayer player) {
        if (!resting() || live.run.isDone(DERBY)) return;
        if (live.run.building() == null) live.run.enterBuilding(DERBY);
        Derby.start(live.level, Derby.openHeat(), FrontierWalk.walkers(live.level.getServer()));
    }

    static void startFewShot(LiveSite live, ServerPlayer player) {
        if (!resting() || live.run.isDone(FEW_SHOT)) return;
        if (live.run.building() == null) live.run.enterBuilding(FEW_SHOT);
        FewShot.start(live.level, FewShot.openRound(), FrontierWalk.walkers(live.level.getServer()));
    }

    /** Whether the game beside this wool is being played now. */
    public static boolean playing(String wing) {
        return wing.equals(DERBY) ? Derby.phase() != Derby.Phase.IDLE : FewShot.phase() != FewShot.Phase.IDLE;
    }

    /** For the robot of a run, which neither rides nor shoots (the playground's robots do): the game beside this wool counts as won. */
    public static void winForTest(net.minecraft.server.level.ServerLevel level, String wing) {
        if (wing.equals(DERBY)) Derby.wonForTest(level);
        else FewShot.wonForTest(level);
    }

    /** One game at a time, and none over another. */
    private static boolean resting() {
        return (Derby.phase() == Derby.Phase.IDLE || Derby.phase() == Derby.Phase.OVER) && (FewShot.phase() == FewShot.Phase.IDLE || FewShot.phase() == FewShot.Phase.OVER);
    }

    // ---- The turntable ----------------------------------------------------------------------------

    private static void court(Site site, Sculpt s) {
        Monument.build(site, s, 0, FEET, 0, new com.killclaude.rooms.style.monument.WaterTower());
        for (int x : new int[] {BELL_X - 1, BELL_X + 1}) s.box(x, FEET, BELL_Z, x, FEET + 3, BELL_Z, Blocks.STRIPPED_SPRUCE_LOG);
        BlockState beam = Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int x = BELL_X - 1; x <= BELL_X + 1; x++) s.set(x, FEET + 3, BELL_Z, beam);
        BlockPos bell = new BlockPos(BELL_X, FEET + 2, BELL_Z);
        s.set(bell.getX(), bell.getY(), bell.getZ(), Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING).setValue(BellBlock.FACING, Direction.SOUTH));
        site.interacts.add(new Site.Interact("finale_bell", bell, (live, player) -> live.run.ringBell(player)));
        site.examBell = bell;
        s.sign(BELL_X + 2, FEET, BELL_Z + 1, Direction.SOUTH, "killclaude.sign.frontier_bell", 4);

        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 8 + i * Math.PI / 4;
            site.examSpawns.add(ground((int) Math.floor(Math.cos(a) * 21), FEET, (int) Math.floor(Math.sin(a) * 21)));
        }
        for (int i = 0; i < 4; i++) site.examSpawns.add(air(i % 2 == 0 ? 14 : -15, FEET + 9, i < 2 ? 14 : -15));
        int r = (int) ARENA;
        // As far as the bell, which hangs outside the table.
        site.examTrigger = box(-r, FEET, -r, r - 1, FEET + 8, BELL_Z + 3);
        site.examFloor = new Site.ExamFloor(new Vec3(0, FEET, 0), ARENA, 0, new Vec3(0.5, FEET, 36.5));
        // The table as it was before the monument stood on it.
        site.stage("table_clear", o -> {
            int wide = Monument.RADIUS;
            o.clear(-wide, FEET, -wide, wide, FEET + Monument.HEIGHT, wide);
            for (int x = -wide; x <= wide; x++) for (int z = -wide; z <= wide; z++) o.set(x, FEET - 1, z, Town.table(x, z));
            // The rails across it go too: the floor of a last fight is bare.
            int far = (int) ARENA + 1;
            for (int x = -far; x <= far; x++) for (int z = -far; z <= far; z++) {
                if (Math.hypot(x, z) <= far && Math.max(Math.abs(x), Math.abs(z)) > wide && !site.volume.isAir(x, FEET, z)) o.set(x, FEET, z, Sculpt.AIR);
            }
        });
        // The Express's levers: it stands them up itself, and whoever throws one turns the table to face it.
        for (int i = 0; i < 4; i++) {
            int track = i;
            BlockPos lever = ExpressEntity.lever(track).offset(0, FEET, 0);
            site.interacts.add(new Site.Interact("lever_" + track, lever, (live, player) -> {
                Vec3 middle = live.site.world(new Vec3(0, FEET, 0));
                for (ExpressEntity express : live.level.getEntitiesOfClass(ExpressEntity.class, new net.minecraft.world.phys.AABB(middle, middle).inflate(48))) express.throwLever(track);
            }));
        }
        site.onExamStart = live -> {
            live.clearMonument();
            live.stage("table_clear");
            // The block locomotive is the boss now, so it does not also stand on the line (the stage is the town's: Town.engine).
            if (live.site.stages.containsKey("engine_gone")) live.stage("engine_gone");
            hold(live);
            live.after(20, () -> keepIn(live));
        };
    }

    /** Nobody fights from out on the land: whoever is off the table is set down on it, without their horse. */
    private static void hold(LiveSite live) {
        for (ServerPlayer player : live.playersHere()) {
            Vec3 at = player.position().subtract(Vec3.atLowerCornerOf(live.site.origin));
            double r = Math.hypot(at.x, at.z);
            if (player.isSpectator() || r < ARENA + 1) continue;
            player.stopRiding();
            live.run.teleport(player, live.site.world(new Vec3(at.x / r * 22, FEET, at.z / r * 22)), player.getYRot());
        }
    }

    private static void keepIn(LiveSite live) {
        if (!live.fighting()) return;
        hold(live);
        live.after(20, () -> keepIn(live));
    }

    // ---- The ways in ------------------------------------------------------------------------------

    private static void way(Site site, String slot, Vec3 back, float yaw, Vec3 label) {
        site.slots.add(slot);
        site.arrival("gate_" + slot, back.x, back.y, back.z, yaw);
        site.labels.put("gate_" + slot, label);
    }

    /** Last Call is inside the saloon: through its doors, and it is larger inside. */
    private static void saloon(Site site, Sculpt s) {
        way(site, LastCall.ID, new Vec3(-2.5, F + 1, 87.5), -90, new Vec3(-5.5, F + 7.5, 87.5));
        s.clear(-7, F + 1, 86, -5, F + 3, 88);
        site.door("gate_" + LastCall.ID, -7, F + 1, 86, -7, F + 3, 88, Blocks.MANGROVE_PLANKS.defaultBlockState(), true);
        site.portals.add(new Site.Portal("gate_" + LastCall.ID, box(-20, F + 1, 82, -11, F + 3, 92), true, "wing:" + LastCall.ID));
        for (int z = 81; z <= 93; z += 4) s.set(-22, F + 4, z, Blocks.OCHRE_FROGLIGHT);
    }

    /** Short Fuse is down the mine in the foot of the Rim. */
    private static void mine(Site site, Sculpt s) {
        int x = -122, f = F + 7;
        way(site, ShortFuse.ID, new Vec3(x + 0.5, f, -119.5), 0, new Vec3(x + 0.5, f + 5.5, -119.5));
        site.door("gate_" + ShortFuse.ID, x - 2, f, -122, x + 2, f + 3, -122, Blocks.DARK_OAK_PLANKS.defaultBlockState(), true);
        site.portals.add(new Site.Portal("gate_" + ShortFuse.ID, box(x - 2, f, -127, x + 2, f + 2, -124), true, "wing:" + ShortFuse.ID));
    }

    /** The Heist is through the baggage car's side door, up two steps from the yard. */
    private static void baggage(Site site, Sculpt s) {
        int yard = Frontier.YARD, deck = Town.DECK, x1 = Town.carEast(3), x0 = x1 - Town.CAR + 1;
        for (int y = yard + 1; y <= deck; y++) s.box(x0 + 3, y, 3, x0 + 6, y, 3 + deck - y, Blocks.SPRUCE_PLANKS);
        s.clear(x0 + 3, deck + 1, 3, x0 + 6, deck + 4, 7);
        way(site, Heist.ID, new Vec3(x0 + 5, yard + 1, 8.5), 0, new Vec3(x0 + 5, deck + 6.5, 3.5));
        s.clear(x0 + 3, deck + 1, 2, x0 + 6, deck + 3, 2);
        site.door("gate_" + Heist.ID, x0 + 3, deck + 1, 2, x0 + 6, deck + 3, 2, Blocks.OAK_PLANKS.defaultBlockState(), true);
        site.portals.add(new Site.Portal("gate_" + Heist.ID, box(x0 + 2, deck + 1, -1, x1 - 2, deck + 3, 1), true, "wing:" + Heist.ID));
    }

    // ---- The wools won on the land ----------------------------------------------------------------

    /** A wool stand in a glass case with one gate, which opens when the game beside it is won. */
    private static void prize(Site site, Sculpt s, String wing, BlockPos at, Direction front) {
        int x = at.getX(), feet = at.getY(), z = at.getZ();
        Direction side = front.getClockWise();
        for (int a = -3; a <= 5; a++) for (int b = -3; b <= 3; b++) {
            int px = x + front.getStepX() * a + side.getStepX() * b, pz = z + front.getStepZ() * a + side.getStepZ() * b;
            boolean wall = a == -3 || a == 5 || Math.abs(b) == 3;
            s.box(px, feet - 2, pz, px, feet - 1, pz, Mesa.PLANKS);
            s.clear(px, feet, pz, px, feet + 6, pz);
            if (wall) s.box(px, feet, pz, px, feet + 5, pz, Blocks.GLASS);
            s.set(px, feet + 6, pz, Blocks.GLASS);
        }
        WoolStand.build(site, s, wing, x, feet, z, front);
        Halls.gate(site, s, "cage_" + wing, x + front.getStepX() * 5, feet, z + front.getStepZ() * 5, front, true);
    }

    private static void button(Site site, Sculpt s, String id, BlockPos at, Direction signFaces, String sign, java.util.function.BiConsumer<LiveSite, ServerPlayer> press) {
        int x = at.getX(), y = at.getY(), z = at.getZ();
        s.box(x - 1, y - 2, z - 1, x + 1, y - 2, z + 1, Mesa.PLANKS);
        s.clear(x - 1, y - 1, z - 1, x + 1, y + 2, z + 1);
        s.set(x, y - 1, z, Blocks.STRIPPED_SPRUCE_LOG);
        s.set(x, y, z, Sculpt.facing(Blocks.POLISHED_BLACKSTONE_BUTTON, Direction.NORTH).setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR));
        s.sign(x + signFaces.getStepX(), y - 1, z + signFaces.getStepZ(), signFaces, sign, 4);
        site.interacts.add(new Site.Interact(id, at, press));
    }

    // ---- In a run ---------------------------------------------------------------------------------

    /** A new run starts from nothing. One that was saved knows what it had won. */
    private static void setup(LiveSite live) {
        Derby.forget();
        FewShot.forget();
        var facts = live.facts();
        boolean derby = facts.has("progress", DERBY), shot = facts.has("progress", FEW_SHOT);
        Derby.restore(facts.has("progress", "derby_heat_3") ? 3 : facts.has("progress", "derby_heat_2") ? 2 : 1, derby);
        FewShot.restore(facts.has("progress", "few_shot_round_3") ? 3 : facts.has("progress", "few_shot_round_2") ? 2 : 1, shot);
        if (derby) uncage(live, DERBY);
        if (shot) uncage(live, FEW_SHOT);
    }

    private static void uncage(LiveSite live, String wing) {
        live.openDoor("cage_" + wing);
    }

    /** Every tick of a run that is on this land: a horse for everybody, and the cages. */
    static void tick(Run run, List<ServerPlayer> here) {
        LiveSite live = run.hub();
        for (ServerPlayer player : here) {
            FrontierHorse horse = FrontierWalk.horse(live.level, player);
            if (horse.tickCount == 0) {
                Vec3 beside = player.position().add(player.getLookAngle().multiply(1, 0, 1).normalize().scale(3));
                horse.moveTo(beside.x, player.getY() + 0.2, beside.z, player.getYRot(), 0);
            }
        }
        // A heat or a round has its branch's song, from the count to the bell.
        if (Derby.phase() == Derby.Phase.COUNT || Derby.phase() == Derby.Phase.RUN || Derby.phase() == Derby.Phase.DUEL) com.killclaude.sound.Conductor.game(run, DERBY, here);
        if (FewShot.phase() == FewShot.Phase.COUNT || FewShot.phase() == FewShot.Phase.ROUND) com.killclaude.sound.Conductor.game(run, FEW_SHOT, here);
        // A game that is over lets the party go again, back where they came from.
        String in = run.building();
        if (DERBY.equals(in) && (Derby.phase() == Derby.Phase.IDLE || Derby.phase() == Derby.Phase.OVER)
                || FEW_SHOT.equals(in) && (FewShot.phase() == FewShot.Phase.IDLE || FewShot.phase() == FewShot.Phase.OVER)) run.leaveBuilding();
        purses(live, Derby.PURSES);
        purses(live, FewShot.PURSES);
        var facts = live.facts();
        for (int heat = 2; heat <= Derby.openHeat(); heat++) facts.mark("progress", "derby_heat_" + heat);
        for (int round = 2; round <= FewShot.openRound(); round++) facts.mark("progress", "few_shot_round_" + round);
        if (Derby.champion() && facts.mark("progress", DERBY)) won(live, DERBY, DERBY_WOOL);
        if (FewShot.champion() && facts.mark("progress", FEW_SHOT)) won(live, FEW_SHOT, SHOT_WOOL);
    }

    /** What a game pays at the bare marks and at its best, as shares of a branch's pay, and the purse of whoever wins a heat or a round in a party. */
    static final double LEAST = 1, MOST = 1.2;
    static final int PURSE = 10;

    /**
     * A game pays like a branch and a little more for playing it well (README §5): its wool pays a whole branch's pay, as the
     * wool of a branch without fights does, and winning the last heat or round adds up to a fifth of that. Never less than a
     * branch, because {@code Economy.BRANCH_PAY} is what every finished branch pays. A saved run that had won it already pays nothing again.
     */
    private static void pay(LiveSite live, String wing) {
        double quality = wing.equals(DERBY) ? Derby.quality() : FewShot.quality();
        int layer = live.run.layer();
        int whole = (int) Math.round(com.killclaude.director.Economy.pay(com.killclaude.director.Economy.BRANCH_PAY, layer) * (LEAST + (MOST - LEAST) * quality));
        int more = whole - com.killclaude.director.Economy.wool(live.site, wing, layer);
        com.killclaude.KillClaude.LOGGER.info("[frontier] {} won at {} of its best: {} Tokens with its wool, {} of them now", wing, String.format("%.2f", quality), whole, Math.max(0, more));
        if (more > 0) live.run.pay(com.killclaude.run.RunEvent.Pay.BRANCH, more, net.minecraft.network.chat.Component.translatable("killclaude.frontier.pay." + wing));
    }

    /** Whoever won a heat or a round against the others has a small purse, their own. */
    private static void purses(LiveSite live, List<java.util.UUID> owed) {
        for (java.util.UUID id : owed) {
            ServerPlayer winner = live.level.getServer().getPlayerList().getPlayer(id);
            if (winner == null) continue;
            int purse = com.killclaude.director.Economy.pay(PURSE, live.run.layer());
            com.killclaude.items.Tokens.add(winner, purse);
            for (ServerPlayer player : live.run.party()) player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("killclaude.frontier.purse", winner.getGameProfile().getName(), purse).withStyle(net.minecraft.ChatFormatting.GOLD));
        }
        owed.clear();
    }

    private static void won(LiveSite live, String wing, BlockPos at) {
        pay(live, wing);
        uncage(live, wing);
        live.sound(at, SoundEvents.BELL_BLOCK, 3, 1.2f);
    }
}
