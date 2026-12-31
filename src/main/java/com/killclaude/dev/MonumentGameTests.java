package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.layout.Layer;
import com.killclaude.layout.Layers;
import com.killclaude.layout.Wings;
import com.killclaude.rooms.block.RoomBlocks;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.show.PlaceShow;
import com.killclaude.rooms.style.Monument;
import com.killclaude.run.Run;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The monuments: one design for each layer, the same work everywhere (docs/layers/onboarding/MONUMENT.md). */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class MonumentGameTests {
    private MonumentGameTests() {}

    private static final String BATCH = "monuments";
    /** Layer 1's sundial as it stood in 0.2.3: every block of it, and what the wools do to which. */
    private static final long SUNDIAL = -9028368999875091450L;

    private static long print(Site site) {
        Site.Dial dial = site.dial;
        int cx = (int) dial.centre().x, feet = (int) Math.floor(dial.centre().y - 4), cz = (int) dial.centre().z;
        long hash = 7;
        for (int y = feet - 1; y <= feet + 9; y++) for (int x = cx - 10; x <= cx + 9; x++) for (int z = cz - 10; z <= cz + 9; z++) {
            hash = hash * 31 + site.authored(new BlockPos(x, y, z)).toString().hashCode();
        }
        for (Site.Socket socket : dial.sockets()) hash = hash * 31 + (socket.cells().toString() + socket.bed() + socket.band()).hashCode();
        hash = hash * 31 + dial.marks().toString().hashCode();
        hash = hash * 31 + dial.sun().toString().hashCode();
        hash = hash * 31 + site.monument.toString().hashCode();
        return hash;
    }

    /** Layer 1's stays as james played it: the blocks, the beds, the hours and the sun. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void theSundialIsAsItWas(GameTestHelper helper) {
        Site site = Levels.get(Layers.ALL.getFirst().maps().getFirst()).join();
        long now = print(site);
        KillClaude.LOGGER.info("[monuments] the sundial's print is {}L", now);
        helper.assertTrue(site.dial.design().equals("sundial") && site.dial.tint() == null, "layer 1 has no sundial");
        helper.assertTrue(now == SUNDIAL, "layer 1's monument changed: its print is " + now + "L, and was " + SUNDIAL + "L");
        helper.succeed();
    }

    /** Every other layer has a monument of its own. */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void everyLayerHasItsOwnMonument(GameTestHelper helper) {
        Set<String> designs = new HashSet<>();
        for (Layer layer : Layers.ALL) {
            Set<String> here = new HashSet<>();
            for (String map : layer.maps()) here.add(Levels.get(map).join().dial.design());
            helper.assertTrue(here.size() == 1, layer.id() + " has " + here);
            helper.assertTrue(designs.add(here.iterator().next()), layer.id() + " has the monument of another layer: " + here);
        }
        helper.succeed();
    }

    /**
     * Each takes the wools: a socket fills with it, something of its own takes the colour, a third of the hours light, the
     * second one wakes the middle, and no two wools change the same block. A player can stand before the middle socket, as
     * the robots do, and every socket is open to the south, where the hand and the name are.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 100)
    public static void everyMonumentTakesTheWools(GameTestHelper helper) {
        List<String> problems = new ArrayList<>();
        for (Layer layer : Layers.ALL) for (String map : layer.maps()) {
            Site site = Levels.get(map).join();
            Site.Dial dial = site.dial;
            int cx = (int) dial.centre().x, feet = (int) Math.floor(dial.centre().y - 4), cz = (int) dial.centre().z;
            Set<BlockPos> changed = new HashSet<>();
            List<Wings.Wing> wings = layer.branches();
            for (int slot = 0; slot < 3; slot++) {
                Wings.Wing wing = wings.get(slot % wings.size());
                Site.Socket socket = dial.sockets().get(slot);
                Map<BlockPos, BlockState> after = PlaceShow.after(dial, slot, wing.id(), slot + 1);
                for (BlockPos cell : socket.cells()) {
                    check(problems, site.authored(cell).is(RoomBlocks.WOOL_SOCKET.get()), map + ": no socket at " + cell.toShortString());
                    check(problems, after.get(cell).is(wing.wool()), map + ": the socket at " + cell.toShortString() + " does not fill with wool");
                }
                BlockPos first = socket.cells().get(0);
                for (int up = 0; up < 2; up++) for (int east = 0; east < 2; east++) {
                    BlockPos front = first.offset(east, up, 2);
                    check(problems, site.volume.isOpen(front.getX(), front.getY(), front.getZ()), map + ": the south of socket " + slot + " is shut at " + front.toShortString());
                }
                int coloured = 0;
                for (BlockPos p : socket.bed()) if (!after.get(p).equals(site.authored(p)) && !after.get(p).isAir()) coloured++;
                check(problems, coloured == socket.bed().size() && coloured > 4, map + ": only " + coloured + " of socket " + slot + "'s bed of " + socket.bed().size() + " take the colour");
                for (BlockPos p : socket.band()) check(problems, !after.get(p).equals(site.authored(p)), map + ": the band at " + p.toShortString() + " stays as it is");
                int lit = 0;
                for (BlockPos mark : dial.marks()) if (dial.lit().equals(after.get(mark))) lit++;
                check(problems, lit == 4, map + ": wool " + (slot + 1) + " lights " + lit + " hours");
                check(problems, after.keySet().containsAll(dial.sun().keySet()) == (slot + 1 == Run.WOOLS_NEEDED), map + ": the middle wakes with the wrong wool");
                for (BlockPos p : after.keySet()) {
                    check(problems, changed.add(p), map + ": two wools change " + p.toShortString());
                    int dx = p.getX() - cx, dz = p.getZ() - cz, h = p.getY() - feet;
                    check(problems, dx >= -Monument.RADIUS && dx < Monument.RADIUS && dz >= -Monument.RADIUS && dz < Monument.RADIUS && h >= -1 && h <= Monument.HEIGHT + 1, map + ": " + p.toShortString() + " is outside what the last fight clears");
                }
            }
            check(problems, !dial.sun().isEmpty(), map + ": nothing wakes with the second wool");
            for (Map.Entry<BlockPos, BlockState> part : dial.sun().entrySet()) check(problems, !part.getValue().equals(site.authored(part.getKey())), map + ": " + part.getKey().toShortString() + " wakes as what it was");
            for (int south = 4; south <= 5; south++) {
                BlockPos stand = site.monument.get(1).offset(0, -1, south);
                check(problems, site.volume.isOpen(stand.getX(), stand.getY(), stand.getZ()) && site.volume.isOpen(stand.getX(), stand.getY() + 1, stand.getZ()) && !site.volume.isOpen(stand.getX(), stand.getY() - 1, stand.getZ()),
                        map + ": nobody can stand before the middle socket at " + stand.toShortString());
            }
        }
        problems.forEach(p -> KillClaude.LOGGER.error("[monuments] {}", p));
        helper.assertTrue(problems.isEmpty(), problems.size() + " problems, first: " + (problems.isEmpty() ? "" : problems.get(0)));
        helper.succeed();
    }

    private static void check(List<String> problems, boolean fine, String otherwise) {
        if (!fine) problems.add(otherwise);
    }
}
