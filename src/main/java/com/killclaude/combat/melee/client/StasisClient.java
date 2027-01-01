package com.killclaude.combat.melee.client;

import com.killclaude.combat.melee.StasisPayload;
import com.killclaude.enemy.KcEnemyProjectile;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Draws what the server holds in time ({@code melee/Stasis}) as standing still, in the middle of whatever it did, and what it slows at half its
 * speed, smoothly. The client's own tick of it is skipped, as the server skips its own. Believed for only a moment, so nothing can stay frozen here.
 */
public final class StasisClient {
    private StasisClient() {}

    private static final class Held {
        final boolean slow;
        int until;
        /** For the slow: whether the tick that is shown now is the skipped one, and where it was before the last that ran. */
        boolean second;
        @Nullable Vec3 old;
        float yRotO, xRotO;

        Held(boolean slow) {
            this.slow = slow;
        }
    }

    private static final Map<Integer, Held> HELD = new HashMap<>();
    private static @Nullable ClientLevel level;
    private static int now;

    public static void init() {
        StasisPayload.onClient = StasisClient::receive;
        // First of all, so that this level's ticks see what is true now.
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre e) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != level) {
                level = mc.level;
                HELD.clear();
            }
            if (mc.isPaused()) return;
            now++;
            HELD.values().removeIf(held -> held.until < now);
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> HELD.clear());
        NeoForge.EVENT_BUS.addListener(StasisClient::before);
    }

    private static void receive(StasisPayload p) {
        Map<Integer, Held> old = new HashMap<>(HELD);
        HELD.clear();
        for (int id : p.still()) take(id, old.get(id), false, p.ticks());
        for (int id : p.slow()) take(id, old.get(id), true, p.ticks());
    }

    private static void take(int id, @Nullable Held old, boolean slow, int ticks) {
        Held held = old != null && old.slow == slow ? old : new Held(slow);
        held.until = now + ticks;
        HELD.put(id, held);
    }

    private static void before(EntityTickEvent.Pre event) {
        Entity entity = event.getEntity();
        if (HELD.isEmpty() || !entity.level().isClientSide) return;
        Held held = HELD.get(entity.getId());
        if (held == null) return;
        if (held.slow) {
            held.second = !held.second;
            if (!held.second) {
                held.old = new Vec3(entity.xOld, entity.yOld, entity.zOld);
                held.yRotO = entity.yRotO;
                held.xRotO = entity.xRotO;
                return;
            }
            // Still on its way from where it was: this tick shows the second half of the last one.
            if (held.old != null) {
                entity.xOld = entity.xo = held.old.x;
                entity.yOld = entity.yo = held.old.y;
                entity.zOld = entity.zo = held.old.z;
                entity.yRotO = held.yRotO;
                entity.xRotO = held.xRotO;
            }
        } else if (entity instanceof LivingEntity living && living.hurtTime > 0) {
            // Hit while it stands: it isn't red until it moves again.
            living.hurtTime--;
        }
        // Counted already, and its animations go by it.
        entity.tickCount--;
        event.setCanceled(true);
    }

    /** How far between its last tick and its next something is drawn. */
    public static float partial(Entity entity, float partial) {
        if (HELD.isEmpty()) return partial;
        Held held = HELD.get(entity.getId());
        if (held == null) return partial;
        if (!held.slow) return 1;
        return held.second ? 0.5f + partial * 0.5f : partial * 0.5f;
    }

    /** Every enemy shot that stands still. */
    static void eachShot(ClientLevel in, Consumer<Entity> each) {
        HELD.forEach((id, held) -> {
            if (!held.slow && in.getEntity(id) instanceof Entity entity && entity instanceof KcEnemyProjectile) each.accept(entity);
        });
    }
}
