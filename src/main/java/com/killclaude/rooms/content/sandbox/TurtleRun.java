package com.killclaude.rooms.content.sandbox;

import com.killclaude.physics.PhysicsRegistry;
import com.killclaude.physics.SableBridge;
import com.killclaude.physics.turtle.Turtle;
import com.killclaude.physics.yacht.Rut;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.Show;
import com.killclaude.run.RunEvent;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The sand turtle in a run: a hill until the first wool is in, from then on awake and on its way with the big chest on its back, and
 * at its bed again for the finale. Only that it is awake is in the save: a run that is opened again finds it at its bed.
 */
public final class TurtleRun extends Show {
    /** Of its bodies. */
    public static final String OWNER = "site/sandbox/turtle";
    private static final String MEMORY = "turtle";
    /** Facts of the run: it is awake, and who has ridden it. */
    private static final String PROGRESS = "progress", AWAKE = "turtle", TURTLE = "turtle", RODE = "rode";
    /** Nobody in the main area for so many ticks, and it is taken out. It is back at its bed when somebody comes. */
    private static final int EMPTY = 100;

    private final Rut way;
    private final Function<BlockPos, BlockState> ground;
    private final Turtle.Keeper keeper = new Turtle.Keeper() {
        @Override
        public void up(Turtle turtle) {
            site.loot().bigChestAt(turtle.chest(), turtle.chestLooks());
        }
    };
    private int empty;
    private boolean touched, home;

    private TurtleRun(LiveSite live, Function<BlockPos, BlockState> ground) {
        super(live);
        way = TurtleWay.WAY.moved(Vec3.atLowerCornerOf(live.site.origin));
        this.ground = at -> ground.apply(at.subtract(live.site.origin));
        if (isAwake()) chestAtBed();
        else bells(Turtle.inHill(live.level, way, OWNER, this.ground, keeper));
    }

    /** @param ground the level as it is without the turtle, in its own coordinates */
    static void wire(Site site, Function<BlockPos, BlockState> ground) {
        // A run that is opened again counts its wools before the level's own things are set up, and then nobody sees it wake.
        site.onWool = (live, count) -> {
            if (live.memory().get(MEMORY) instanceof TurtleRun turtle) turtle.wake();
            else live.facts().mark(PROGRESS, AWAKE);
        };
        site.onSetup.add(live -> {
            TurtleRun turtle = new TurtleRun(live, ground);
            live.memory().put(MEMORY, turtle);
            live.play(turtle);
        });
        Consumer<LiveSite> finale = site.onExamStart;
        site.onExamStart = live -> {
            if (live.memory().get(MEMORY) instanceof TurtleRun turtle) turtle.home();
            if (finale != null) finale.accept(live);
        };
    }

    /** The one of this run, asleep or awake, or null while nobody is in the main area. */
    public static @Nullable Turtle turtle(LiveSite live) {
        return Turtle.of(live.level, OWNER);
    }

    private boolean isAwake() {
        return site.facts().has(PROGRESS, AWAKE);
    }

    /** What it does to the ground at its bed is undone when the run ends. */
    private void touch() {
        if (touched) return;
        touched = true;
        for (BlockPos at : Turtle.places(way, ground)) site.touch(at.subtract(site.site.origin));
    }

    /** The first wool is in. */
    private void wake() {
        if (!site.facts().mark(PROGRESS, AWAKE)) return;
        site.run.tell(new RunEvent.TurtleWoke());
        Turtle turtle = turtle(site);
        if (turtle == null) return;
        touch();
        turtle.wake(site.level);
    }

    /** The last fight begins: it goes to its bed and lies there, whatever bell is rung. */
    private void home() {
        home = true;
        Turtle turtle = turtle(site);
        if (turtle != null) turtle.crawl().home();
    }

    private void bells(Turtle turtle) {
        for (int i = 0; i < way.landings(); i++) turtle.bell(site.site.world(TurtleWay.bell(i)), i);
    }

    /** While it isn't there its chest is still known, so that whoever joins then gets what is in it. */
    private void chestAtBed() {
        site.loot().bigChestAt(site.site.world(site.site.bigChest), Turtle.chestLooks(way));
    }

    @Override
    protected boolean play() {
        if (t % 10 != 0) return false;
        SableBridge.removeStrays(site.level, Turtle.name(OWNER), Set.copyOf(PhysicsRegistry.bodies(site.level, OWNER)));
        if (!isAwake()) return false;
        Turtle turtle = turtle(site);
        empty = site.playersHere().isEmpty() ? empty + 10 : 0;
        if (turtle == null) {
            chestAtBed();
            if (empty > 0 || !Turtle.load(site.level, way)) return false;
            touch();
            turtle = Turtle.awake(site.level, way, OWNER, ground, keeper);
            bells(turtle);
            if (home) turtle.crawl().home();
        } else if (empty >= EMPTY) {
            turtle.remove(site.level);
            chestAtBed();
        } else if (turtle.crawls()) {
            for (ServerPlayer rider : turtle.riders(site.level)) if (site.run.siteOf(rider) == site && site.facts().mark(TURTLE, RODE, rider)) site.run.tell(new RunEvent.Rode(rider.getUUID()));
        }
        return false;
    }

    @Override
    public void end() {
        super.end();
        Turtle turtle = turtle(site);
        if (turtle == null) return;
        // One that never woke is part of the level, and stays.
        if (turtle.sleeps()) Turtle.forget(site.level, OWNER);
        else turtle.remove(site.level);
    }
}
