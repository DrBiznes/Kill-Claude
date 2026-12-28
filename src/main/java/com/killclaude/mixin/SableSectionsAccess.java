package com.killclaude.mixin;

import dev.ryanhcode.sable.sublevel.system.ticket.PhysicsChunkTicket;
import dev.ryanhcode.sable.sublevel.system.ticket.PhysicsChunkTicketManager;
import java.util.Map;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The sections Sable believes it has made colliders for. {@code SableBridge} strikes those of a removed body off it. */
@Mixin(value = PhysicsChunkTicketManager.class, remap = false)
public interface SableSectionsAccess {
    @Accessor("physicsChunks")
    Map<SectionPos, PhysicsChunkTicket> killclaude$sections();
}
