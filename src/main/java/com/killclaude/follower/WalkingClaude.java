package com.killclaude.follower;

import com.killclaude.KillClaude;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.boss.KeeperEntity;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.run.RunManager;
import com.killclaude.subagent.Fights;
import com.killclaude.talk.Talk;
import com.killclaude.world.hub.ClaudeEntity.Stance;
import com.killclaude.world.hub.opening.Opening;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/**
 * Claude in one layer of a run (docs/FOLLOWER.md). One for the whole party. He walks with somebody, goes to what is wrong and looks at
 * it, keeps out of fights, and runs to a Keeper who has just been freed. There is none in the ending. Nothing about him is saved:
 * he is there again when the run goes on. Server thread only.
 */
public final class WalkingClaude {
    /** What he does with his hands. */
    public enum Gesture { CHEER, COOKIE, POINT, KNOCK }

    /** How he looks while somebody else's words are up in the corner. */
    public enum Face { SMILE, DELIGHTED, WORRIED, SMUG, SAD }

    /** Where he stood when he was taken away. */
    public record Spot(Vec3 at, float yaw) {}

    /** Told what he notices, before he says one of the lines he has for it. True keeps him from saying it. */
    public interface Listener {
        boolean noticed(Run run, String event);
    }

    /** He sets off this far from somebody, and stops this near. In a fight he stays well back. */
    private static final double FROM = 6, TO = 3.8, FIGHT_FROM = 17, FIGHT_TO = 11;
    /** Further than this he doesn't walk it. */
    private static final double LOST = 30;
    /** An enemy nearer than this makes him move. */
    private static final double SHY = 7;
    /** Ticks without getting anywhere before he catches up in his own way. */
    private static final int STUCK = 30;
    /** He goes and looks at what is this near to whoever he walks with, and gives up this far from them. */
    private static final double NOTICES = 16, LETS_GO = 24;
    private static final int WALK_THERE = 20 * 9, LOOKS = 20 * 4;
    private static final List<String> TALK = List.of("claude", "keeper", "claude", "keeper", "claude");
    private static final double WALK = 0.9, BRISK = 1.05, HURRY = 1.25;
    private static final String LINES = "killclaude.follower.";

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, KillClaude.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<FollowerEntity>> FOLLOWER = ENTITIES.register("follower",
            () -> EntityType.Builder.of(FollowerEntity::new, MobCategory.MISC).sized(0.6f, 1.8f).eyeHeight(1.62f).fireImmune().noSave()
                    .clientTrackingRange(8).build("killclaude:follower"));

    private static @Nullable WalkingClaude current;
    private static @Nullable Listener listener;

    public static void init(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(FOLLOWER.get(),
                Mob.createMobAttributes().add(Attributes.MOVEMENT_SPEED, 0.32).add(Attributes.FOLLOW_RANGE, 48).add(Attributes.STEP_HEIGHT, 1.1).build()));
        RunEvents.listen((run, event) -> {
            WalkingClaude claude = of(run);
            if (claude != null) claude.heard(event);
        });
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener((ServerTickEvent.Post event) -> {
            Run run = RunManager.current();
            if (current != null && current.run != run) {
                current.vanish();
                current = null;
            }
            if (run == null || run.stage()) return;
            if (current == null) current = new WalkingClaude(run);
            current.tick();
        });
        bus.addListener((ServerStoppedEvent event) -> current = null);
    }

    /** He, in this run, or null: in the ending, and once he has been taken away. */
    public static @Nullable WalkingClaude of(Run run) {
        return current != null && current.run == run && !current.gone ? current : null;
    }

    /** One for all runs: the director, who knows better words. */
    public static void listen(Listener to) {
        listener = to;
    }

    // ---- One layer --------------------------------------------------------------------------------

    private final Run run;
    private @Nullable FollowerEntity body;
    /** Whom he walks with, for as long as they are up. */
    private @Nullable UUID with;
    private boolean gone, arrived, told, following;
    private int now, stuck, firm, sidestep;
    private Vec3 last = Vec3.ZERO;
    private final Map<LiveSite, List<Sight>> sights = new HashMap<>();
    /** What he has looked at, or couldn't get to. */
    private final Set<String> seen = new HashSet<>();
    private @Nullable Errand errand;
    private int nextErrand = 20 * 8;
    private @Nullable KeeperEntity keeper;
    /** How many lines he and the Keeper have said, and when the next one may come. */
    private int talk, talkGoesOn;
    private String scene;
    private int flickers = 20 * 30, flickerEnds;
    private int handsFull;
    /** Until when the director speaks through him. */
    private int busy;
    private final Map<String, Integer> said = new HashMap<>();

    private static final class Errand {
        final Sight sight;
        final Vec3 at;
        final int until;
        /** When he got there, or 0. */
        int there;

        Errand(Sight sight, Vec3 at, int until) {
            this.sight = sight;
            this.at = at;
            this.until = until;
        }
    }

    private WalkingClaude(Run run) {
        this.run = run;
    }

    // ---- For others ---------------------------------------------------------------------------------

    public @Nullable FollowerEntity body() {
        return body != null && body.isAlive() ? body : null;
    }

    /** For about two seconds. */
    public void lookAt(Vec3 at) {
        if (body() != null) body.face(at, 40);
    }

    public void lookAt(Entity at) {
        lookAt(at.getEyePosition());
    }

    public void gesture(Gesture gesture) {
        if (body() == null) return;
        switch (gesture) {
            case CHEER -> {
                body.getJumpControl().jump();
                body.swing(InteractionHand.MAIN_HAND, true);
                body.swing(InteractionHand.OFF_HAND, true);
            }
            case COOKIE -> holds(new ItemStack(Items.COOKIE), 50);
            case POINT, KNOCK -> body.swing(InteractionHand.MAIN_HAND, true);
        }
    }

    /** Says this over his head, unless a fight is on. */
    public void say(Component line) {
        if (body() != null && !fighting()) body.speak(line);
    }

    /**
     * The director speaks through him, in the corner or the chat, for so many ticks: he turns to whoever he walks with, and says nothing
     * of his own. Smug isn't him, and shows it.
     */
    public void talking(int ticks, Face face) {
        ServerPlayer leader = leader();
        if (body() == null || leader == null) return;
        busy = now + ticks;
        // Eyes on the ground when he doesn't feel well.
        boolean low = face == Face.WORRIED || face == Face.SAD;
        body.face(low ? body.position().add(leader.position().subtract(body.position()).multiply(0.3, 0, 0.3)) : leader.getEyePosition(), ticks);
        if (face == Face.DELIGHTED) gesture(Gesture.CHEER);
        if (face == Face.SMUG) {
            flickerEnds = busy;
            body.wrongFace(true);
        }
    }

    /**
     * Somebody talks with him, for so many ticks: he looks at them, goes to look at nothing else, and says only what {@link #say}
     * gives him. He still walks with his player, so whoever leaves takes him along.
     */
    public void attend(Entity who, int ticks) {
        if (body() == null) return;
        drop();
        busy = Math.max(busy, now + ticks);
        nextErrand = Math.max(nextErrand, now + ticks + 20 * 3);
        body.face(who.getEyePosition(), ticks);
    }

    /** Stops in the middle of a line. */
    public void hush() {
        if (body() != null) body.hush();
    }

    /** The Keeper he runs to, from when they are out, or null. They answer him in a bubble of their own ({@link KeeperEntity#say}). */
    public @Nullable KeeperEntity keeper() {
        return keeper;
    }

    /** Whether he keeps quiet: somebody is fighting where he is. */
    public boolean fighting() {
        ServerPlayer leader = leader();
        return leader != null && Fights.on(leader);
    }

    /** He is gone for the rest of this layer. @return where he stood, or null if he wasn't there */
    public @Nullable Spot takeAway() {
        Spot spot = body() == null ? null : new Spot(body.position(), body.getYRot());
        gone = true;
        vanish();
        return spot;
    }

    /** Whether he runs to a Keeper who has just come out, or still talks with them. */
    public boolean talking() {
        if (body() == null || run.keeperSceneExpired()) return false;
        if (keeper != null) return keeper.isAlive() && !talked();
        return !body.level().getEntitiesOfClass(KeeperEntity.class, body.getBoundingBox().inflate(48)).isEmpty();
    }

    /** The final line has had its full reading time. False also while he has yet to arrive. */
    public boolean talked() {
        return talk == TALK.size() && now >= talkGoesOn;
    }

    private void vanish() {
        if (body != null) body.discard();
        body = null;
    }

    // ---- Every tick -----------------------------------------------------------------------------------

    private void tick() {
        now++;
        if (gone) return;
        ServerPlayer leader = leader();
        if (leader == null) {
            if (body() != null) body.getNavigation().stop();
            return;
        }
        firm = leader.onGround() && !leader.isPassenger() ? firm + 1 : 0;
        if (body() == null) {
            appear(leader);
            return;
        }
        if (handsFull > 0 && --handsFull == 0) body.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        flicker();
        if (!arrived && now > 60 && !Fights.on(leader)) {
            arrived = true;
            // Somebody new is told about this place by the opening.
            if (run.party().stream().noneMatch(Opening::running)) notice("arrive." + run.world().id());
        }
        boolean fight = Fights.on(leader);
        if (fight) drop();
        if (greetKeeper()) return;
        if (!fight && errand == null && now >= nextErrand && now % 10 == 0) look(leader);
        if (errand != null) goAndSee(leader);
        else follow(leader, fight);
    }

    /** Whoever he walked with, while they are up and here; otherwise whoever is nearest. */
    private @Nullable ServerPlayer leader() {
        ServerPlayer best = null;
        for (ServerPlayer player : run.party()) {
            if (!player.isAlive() || player.isSpectator()) continue;
            if (player.getUUID().equals(with)) return player;
            if (best == null || body != null && player.distanceToSqr(body) < best.distanceToSqr(body)) best = player;
        }
        with = best == null ? null : best.getUUID();
        return best;
    }

    private void appear(ServerPlayer leader) {
        if (firm < 20) return;
        FollowerEntity made = FOLLOWER.get().create(leader.serverLevel());
        if (made == null) return;
        Vec3 at = beside(leader);
        made.appear(at, yaw(at, leader.position()));
        made.addTag(Site.RUN_TAG);
        leader.serverLevel().addFreshEntity(made);
        body = made;
        stuck = 0;
    }

    private static float yaw(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Math.atan2(from.x - to.x, to.z - from.z));
    }

    // ---- Coming along ---------------------------------------------------------------------------------

    private void follow(ServerPlayer leader, boolean fight) {
        double far = body.distanceTo(leader);
        if (far > LOST || body.getY() < leader.getY() - 24) {
            catchUp(leader);
            return;
        }
        if (now % 5 == 0 && outOfTheWay(leader, fight)) {
            sidestep = now + 15;
            stuck = 0;
        }
        if (now < sidestep) return;
        following = far > (following ? fight ? FIGHT_TO : TO : fight ? FIGHT_FROM : FROM);
        if (!following) {
            stuck = 0;
            if (now % 5 == 0) body.getNavigation().stop();
            // Standing about, he takes notes.
            if (now % 20 == 0) {
                if (!fight && firm > 100 && leader.getDeltaMovement().horizontalDistanceSqr() < 0.001) body.stance(Stance.READ);
                else body.stance(Stance.NONE);
            }
            return;
        }
        body.stance(Stance.NONE);
        if (now % 5 == 0) walk(leader.position(), far > 14 ? HURRY : far > 8 ? BRISK : WALK);
        progress(leader);
    }

    private void walk(Vec3 to, double speed) {
        body.getNavigation().moveTo(to.x, to.y, to.z, 1, speed);
    }

    /** Over a jump, up a wall or behind a door he can't follow. He is simply there, once they stand on something. */
    private void progress(ServerPlayer leader) {
        stuck = body.position().distanceToSqr(last) < 0.0025 ? stuck + 1 : Math.max(0, stuck - 1);
        last = body.position();
        if (stuck > STUCK) catchUp(leader);
    }

    private void catchUp(ServerPlayer leader) {
        if (firm < 6) return;
        puff();
        Vec3 at = beside(leader);
        body.getNavigation().stop();
        body.teleportTo(at.x, at.y, at.z);
        body.setDeltaMovement(Vec3.ZERO);
        body.resetFallDistance();
        stuck = 0;
        following = false;
        puff();
    }

    private void puff() {
        ((ServerLevel) body.level()).sendParticles(ParticleTypes.POOF, body.getX(), body.getY() + 1, body.getZ(), 8, 0.3, 0.4, 0.3, 0);
    }

    /** Room to stand near a player, best behind them, on ground and with nothing in between. Where they stand if there is none. */
    static Vec3 beside(ServerPlayer player) {
        for (double far : new double[] {4.5, 3, 1.6}) {
            for (int turn : new int[] {180, 145, -145, 110, -110, 75, -75}) {
                double yaw = Math.toRadians(player.getYRot() + turn);
                Vec3 flat = player.position().add(-Math.sin(yaw) * far, 0, Math.cos(yaw) * far);
                for (int up : new int[] {0, 1, -1}) {
                    Vec3 at = flat.add(0, up + 0.02, 0);
                    AABB box = FOLLOWER.get().getDimensions().makeBoundingBox(at);
                    if (!player.level().noCollision(box) || player.level().noCollision(box.move(0, -0.6, 0)) || player.level().containsAnyLiquid(box)) continue;
                    if (player.level().clip(new ClipContext(player.getEyePosition(), at.add(0, 1, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) return at;
                }
            }
        }
        return player.position();
    }

    /** Away from enemies, and out of whatever anybody looks at in a fight. @return whether he had to move */
    private boolean outOfTheWay(ServerPlayer leader, boolean fight) {
        Vec3 here = body.position();
        if (fight) {
            LivingEntity near = null;
            for (LivingEntity enemy : body.level().getEntitiesOfClass(LivingEntity.class, body.getBoundingBox().inflate(SHY), e -> e instanceof KcEnemy && e.isAlive()))
                if (near == null || enemy.distanceToSqr(body) < near.distanceToSqr(body)) near = enemy;
            if (near != null) {
                Vec3 away = here.subtract(near.position()).multiply(1, 0, 1);
                if (away.lengthSqr() < 0.01) away = new Vec3(1, 0, 0);
                walk(here.add(away.normalize().scale(6)), HURRY);
                return true;
            }
        }
        for (ServerPlayer player : run.party()) {
            if (player.isSpectator() || !player.isAlive()) continue;
            Vec3 to = here.add(0, 1, 0).subtract(player.getEyePosition()), looks = player.getLookAngle();
            double far = to.length();
            if (far > (fight ? 14 : 2.5) || far < 0.1 || to.normalize().dot(looks) < (fight ? 0.965 : 0.8)) continue;
            // To the side he already is on.
            Vec3 side = new Vec3(-looks.z, 0, looks.x).normalize();
            if (side.dot(to) < 0) side = side.scale(-1);
            walk(here.add(side.scale(3.5)), BRISK);
            return true;
        }
        return false;
    }

    // ---- What is wrong here -----------------------------------------------------------------------------

    private void look(ServerPlayer leader) {
        LiveSite live = run.siteOf(leader);
        if (live == null || body.talking() || run.outcome() != null) return;
        for (Sight sight : sights.computeIfAbsent(live, l -> Sight.in(l.site))) {
            Vec3 at = live.site.world(sight.at());
            if (seen.contains(key(live, sight)) || at.distanceTo(leader.position()) > NOTICES || Math.abs(at.y - leader.getY()) > 4) continue;
            // From the side they are on, so that they see what he sees.
            Vec3 side = leader.position().subtract(at).multiply(1, 0, 1);
            Vec3 stand = side.length() < 2.2 ? leader.position() : at.add(side.normalize().scale(2.2));
            errand = new Errand(sight, stand, now + WALK_THERE);
            seen.add(key(live, sight));
            body.stance(Stance.NONE);
            return;
        }
    }

    private static String key(LiveSite live, Sight sight) {
        return live.site.id + "/" + sight.id();
    }

    private void goAndSee(ServerPlayer leader) {
        Vec3 what = errand.at;
        LiveSite live = run.siteOf(leader);
        if (body.distanceTo(leader) > LETS_GO || live == null || now > errand.until && errand.there == 0) {
            drop();
            return;
        }
        if (errand.there == 0) {
            if (now % 5 == 0) walk(what, BRISK);
            if (body.position().distanceTo(what) > 1.6) return;
            errand.there = now;
            body.getNavigation().stop();
            body.stance(Stance.READ);
            notice("sees." + errand.sight.id());
        }
        Vec3 at = live.site.world(errand.sight.at()).add(0, 1.3, 0);
        body.face(at, 5);
        if (now - errand.there > LOOKS) {
            gesture(Gesture.KNOCK);
            drop();
        }
    }

    private void drop() {
        if (errand == null) return;
        errand = null;
        nextErrand = now + 20 * 12;
        body.stance(Stance.NONE);
        body.getNavigation().stop();
    }

    // ---- The Keeper -------------------------------------------------------------------------------------

    /** @return whether that is what he is busy with */
    private boolean greetKeeper() {
        if (keeper == null) {
            if (now % 10 != 0) return false;
            keeper = run.guide();
            if (keeper == null) keeper = body.level().getEntitiesOfClass(KeeperEntity.class, body.getBoundingBox().inflate(48)).stream().findFirst().orElse(null);
            if (keeper == null) return false;
            // Pick a whole conversation. The playground can replay either with an even or odd seed.
            scene = "keeper." + run.world().id() + ((run.seed() & 1) == 0 ? ".a." : ".b.");
            if (!Language.getInstance().has(LINES + scene + "1.claude")) scene = "keeper.any.a.";
            drop();
            body.hush();
        }
        // All said: he comes along again.
        if (!keeper.isAlive() || talked() || run.keeperSceneExpired()) return false;
        body.stance(Stance.NONE);
        double far = body.distanceTo(keeper);
        if (far > 2.6) {
            if (now % 5 == 0) walk(keeper.position(), HURRY);
            stuck = body.position().distanceToSqr(last) < 0.0025 ? stuck + 1 : 0;
            last = body.position();
            if (stuck > STUCK) {
                // Out of a stand or over a wall: to the Keeper, whatever is in between.
                puff();
                body.teleportTo(keeper.getX() + 1.8, keeper.getY(), keeper.getZ());
                stuck = 0;
            }
            if (talk == 0) return true;
        } else {
            body.getNavigation().stop();
        }
        body.face(keeper.getEyePosition(), 10);
        if (talk == 0 && !run.readyForKeeper()) return true;
        if (talk < TALK.size() && now >= talkGoesOn) {
            if (talk == 0) gesture(Gesture.CHEER);
            String speaker = TALK.get(talk);
            String event = scene + (talk + 1) + "." + speaker;
            if (listener != null) listener.noticed(run, event);
            int readingTicks = Talk.say(speaker.equals("keeper") ? keeper : body, Component.translatable(LINES + event));
            talkGoesOn = now + readingTicks;
            run.keeperSpoke(readingTicks);
            talk++;
        }
        return true;
    }

    // ---- What he hears -----------------------------------------------------------------------------------

    private void heard(RunEvent event) {
        if (event instanceof RunEvent.FightBegan && !told && run.layer() == 1 && body() != null) {
            told = true;
            notice("no_fighting");
        } else if (event instanceof RunEvent.FightOver over && over.won() && !over.boss() && body() != null && body.getRandom().nextInt(4) == 0) {
            notice("after_fight");
        }
    }

    /** He is being hacked, more in every layer. Only how he looks, and never while something is said. */
    private void flicker() {
        if (flickerEnds > 0) {
            if (now < flickerEnds) return;
            flickerEnds = 0;
            body.wrongFace(false);
            return;
        }
        if (now < flickers || body.talking()) return;
        int layer = run.layer();
        // Once in the first layer, near its end.
        if (layer == 1 && run.woolsPlaced() < Run.WOOLS_NEEDED) return;
        flickers = layer == 1 ? Integer.MAX_VALUE : now + 20 * (layer == 2 ? 50 : 20) + body.getRandom().nextInt(20 * 30);
        flickerEnds = now + (layer < 3 ? 8 : 40 + body.getRandom().nextInt(40));
        body.wrongFace(true);
        body.level().playSound(null, body.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.NEUTRAL, 0.5f, 0.5f);
    }

    private void holds(ItemStack what, int ticks) {
        body.setItemInHand(InteractionHand.MAIN_HAND, what);
        handsFull = ticks;
    }

    /** For the robot. */
    @Override
    public String toString() {
        return "looked at " + seen + (keeper == null ? "" : ", said " + talk + " of " + TALK.size() + " lines with the Keeper") + (errand == null ? "" : ", on the way to " + errand.sight.id());
    }

    // ---- Words --------------------------------------------------------------------------------------------

    /** Something to talk about: the listener's words, or a set line. */
    private void notice(String event) {
        if (listener != null && listener.noticed(run, event)) return;
        if (now < busy) return;
        Component line = pick(event);
        if (body() != null && !line.getString().isEmpty()) body.speak(line);
    }

    /** One of the lines for this event, or for the event it is a kind of. Never the same twice in a row. */
    private Component pick(String event) {
        for (String key = event; ; key = key.substring(0, key.lastIndexOf('.'))) {
            int n = lines(key);
            if (n > 0) {
                int which = 1 + body.getRandom().nextInt(n);
                if (n > 1 && Integer.valueOf(which).equals(said.get(key))) which = 1 + which % n;
                said.put(key, which);
                return Component.translatable(LINES + key + "." + which);
            }
            if (key.indexOf('.') < 0) return Component.empty();
        }
    }

    private static int lines(String event) {
        int n = 0;
        while (Language.getInstance().has(LINES + event + "." + (n + 1))) n++;
        return n;
    }
}
