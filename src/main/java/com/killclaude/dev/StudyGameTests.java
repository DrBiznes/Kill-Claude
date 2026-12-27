package com.killclaude.dev;

import static com.killclaude.dev.TestKit.fakePlayer;

import com.killclaude.KillClaude;
import com.killclaude.ai.model.Setup;
import com.killclaude.net.StudyPayload;
import com.killclaude.rooms.content.hub.HubStudy;
import com.killclaude.world.hub.study.Study;
import io.netty.buffer.Unpooled;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Claude's study (docs/HUB.md §10). The robot that uses it is {@code runHubSelfTest -Pland=study}. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class StudyGameTests {
    private StudyGameTests() {}

    /** Whoever isn't the host can pull at everything, and nothing changes. */
    @GameTest(template = "empty", batch = "study")
    public static void studyIsTheHosts(GameTestHelper helper) {
        ServerPlayer guest = fakePlayer(helper.getLevel());
        Setup was = Setup.get().copy();
        for (HubStudy.Control c : HubStudy.Control.values()) {
            if (c == HubStudy.Control.BACK) continue;
            Study.use(guest, c, false);
            Study.use(guest, c, true);
        }
        Setup is = Setup.get();
        helper.assertTrue(is.on == was.on && is.provider == was.provider && is.choice == was.choice && is.capRun == was.capRun && is.capMonth == was.capMonth, "a guest changed the host's settings");
        helper.assertTrue(Study.bell() == StudyPayload.Bell.QUIET, "a guest rang the bell");
        helper.assertTrue(!Study.offer(guest), "a guest was asked for a key");
        TestKit.leave(guest);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void studyConsolesStandApart(GameTestHelper helper) {
        Set<BlockPos> taken = new HashSet<>();
        for (HubStudy.Control c : HubStudy.Control.values()) {
            helper.assertTrue(taken.add(c.at) && Study.control(c.at) == c && Study.control(c.at.below()) == c, c + " shares its block");
            if (c.cap()) helper.assertTrue(taken.add(c.glass), c + "'s glass is inside something");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void studyNumbersArriveWhole(GameTestHelper helper) {
        StudyPayload sent = new StudyPayload(true, false, 2, "plans", "talks", StudyPayload.KeyState.THERE, 0.25, 100, 0.1, 2.5, 30, false,
                List.of(0.0, 0.5), List.of(1.0), 12, 3, 4_000_000_000L, 5, 6, StudyPayload.Bell.FAILED, "killclaude.claude.problem.key");
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        StudyPayload.CODEC.encode(buf, sent);
        helper.assertTrue(sent.equals(StudyPayload.CODEC.decode(buf)) && buf.readableBytes() == 0, "something was lost on the way");
        helper.succeed();
    }
}
