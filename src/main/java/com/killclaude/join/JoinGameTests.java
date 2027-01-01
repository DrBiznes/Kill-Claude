package com.killclaude.join;

import com.killclaude.KillClaude;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What joining a friend needs of Minecraft's connection, without a network. */
@GameTestHolder(KillClaude.MODID)
@PrefixGameTestTemplate(false)
public final class JoinGameTests {
    private JoinGameTests() {}

    /** e4all's retry sets the same Connection up in a second channel (mixin/ConnectionRetryMixin). */
    @GameTest(template = "empty", batch = "join")
    public static void joinConnectionCanBeTriedAgain(GameTestHelper helper) {
        Connection connection = new Connection(PacketFlow.CLIENTBOUND);
        for (int attempt = 1; attempt <= 2; attempt++) {
            EmbeddedChannel channel = new EmbeddedChannel();
            connection.configurePacketHandler(channel.pipeline());
            // A refusal is caught by the pipeline and kept, not thrown.
            channel.checkException();
            helper.assertTrue(channel.pipeline().get("packet_handler") == connection, "attempt " + attempt + " has no packet handler");
        }
        helper.succeed();
    }
}
