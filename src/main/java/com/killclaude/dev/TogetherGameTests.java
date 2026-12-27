package com.killclaude.dev;

import com.killclaude.KillClaude;
import com.killclaude.run.together.Gather;
import com.killclaude.run.together.Gather.Member;
import com.killclaude.run.together.Gather.State;
import java.util.List;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The party's countdowns (docs/PLAYING_TOGETHER.md). */
@GameTestHolder(KillClaude.MODID)
public final class TogetherGameTests {
    private TogetherGameTests() {}

    private static final UUID HOST = new UUID(0, 1), BEN = new UUID(0, 2), CAT = new UUID(0, 3);

    private static Member at(UUID id) {
        return new Member(id, true, true, false);
    }

    private static Member away(UUID id) {
        return new Member(id, false, true, false);
    }

    private static Member ghost(UUID id) {
        return new Member(id, false, false, false);
    }

    private static Member idle(UUID id) {
        return new Member(id, false, true, true);
    }

    /** Ticks until it goes, or -1 if it never does. */
    private static int goes(Gather gather, Member... party) {
        for (int i = 0; i < 1000; i++) if (gather.tick(List.of(party), HOST) == State.GO) return i;
        return -1;
    }

    private static void expect(GameTestHelper helper, Object got, Object want, String what) {
        helper.assertTrue(want.equals(got), what + ": " + got + ", expected " + want);
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "together")
    public static void gatherTimes(GameTestHelper helper) {
        expect(helper, goes(new Gather(Gather.Kind.DOOR), at(HOST)), 15, "alone at a door");
        expect(helper, goes(new Gather(Gather.Kind.FIGHT), at(HOST)), 0, "alone in a room");
        expect(helper, goes(new Gather(Gather.Kind.DOOR), at(HOST), at(BEN)), 60, "everyone at a door");
        expect(helper, goes(new Gather(Gather.Kind.DOOR), at(HOST), away(BEN)), 200, "one missing at a door");
        expect(helper, goes(new Gather(Gather.Kind.FIGHT), at(HOST), at(BEN)), 0, "everyone in a room");
        expect(helper, goes(new Gather(Gather.Kind.FIGHT), at(HOST), away(BEN)), 100, "one missing from a room");
        expect(helper, goes(new Gather(Gather.Kind.DOOR), at(HOST), ghost(BEN), idle(CAT)), 60, "nobody waits for a ghost or someone idle");
        helper.succeed();
    }

    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "together")
    public static void gatherHostLeads(GameTestHelper helper) {
        Gather gather = new Gather(Gather.Kind.DOOR);
        expect(helper, goes(gather, away(HOST), at(BEN), at(CAT)), -1, "friends without the host");
        expect(helper, gather.tick(List.of(away(HOST), at(BEN)), HOST), State.NEEDS_LEADER, "friends without the host");
        for (int i = 0; i < 150; i++) gather.tick(List.of(at(HOST), away(BEN)), HOST);
        expect(helper, gather.seconds(), 3, "seconds shown");
        expect(helper, gather.tick(List.of(away(HOST), at(BEN)), HOST), State.CALLED_OFF, "the host stepped away");
        expect(helper, gather.tick(List.of(away(HOST), away(BEN)), HOST), State.EMPTY, "nobody here");
        expect(helper, goes(gather, at(HOST), away(BEN)), 200, "a new countdown starts from the top");
        // The last one arriving shortens it, and leaving again doesn't stretch it.
        for (int i = 0; i < 20; i++) gather.tick(List.of(at(HOST), away(BEN)), HOST);
        gather.tick(List.of(at(HOST), at(BEN)), HOST);
        expect(helper, gather.seconds(), 3, "everyone came");
        expect(helper, goes(gather, at(HOST), away(BEN)), 59, "somebody left again");
        helper.succeed();
    }

    /** A host who is a ghost, idle or gone never blocks the others. */
    @PrefixGameTestTemplate(false)
    @GameTest(template = "empty", batch = "together")
    public static void gatherWithoutHost(GameTestHelper helper) {
        for (Member host : List.of(ghost(HOST), idle(HOST))) {
            Gather gather = new Gather(Gather.Kind.DOOR);
            expect(helper, goes(gather, host, at(BEN), away(CAT)), 200, "Ben leads");
            gather.tick(List.of(host, at(BEN), away(CAT)), HOST);
            expect(helper, gather.tick(List.of(host, away(BEN), at(CAT)), HOST), State.CALLED_OFF, "Ben stepped away");
            expect(helper, gather.tick(List.of(host, away(BEN), at(CAT)), HOST), State.COUNTING, "Cat leads now");
        }
        expect(helper, goes(new Gather(Gather.Kind.DOOR), at(BEN), at(CAT)), 60, "a server without a host");
        helper.succeed();
    }
}
