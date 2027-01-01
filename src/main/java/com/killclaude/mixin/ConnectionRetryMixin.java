package com.killclaude.mixin;

import io.netty.channel.ChannelHandler;
import net.minecraft.network.Connection;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Lets e4all try a second time (docs/LOBBY.md §2). When its first direct attempt times out it connects again with the same bootstrap, which
 * puts the same {@code Connection} into the new channel. Netty refuses that unless the class says it may be shared, so the retry failed at
 * once, every time (e4all 3.0.0-beta.3). The first channel is closed by then and never became active, so the Connection serves one channel.
 */
@ChannelHandler.Sharable
@Mixin(Connection.class)
public abstract class ConnectionRetryMixin {}
