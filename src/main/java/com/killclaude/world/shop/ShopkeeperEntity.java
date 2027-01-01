package com.killclaude.world.shop;

import com.killclaude.rooms.level.Site;
import com.killclaude.world.hub.ClaudeEntity;
import com.killclaude.world.shop.ShopLines.Event;
import com.killclaude.world.hub.opening.FirstTimes;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Minds a shop: waves people in, watches what they look at, is delighted when they buy and upset when they hit him.
 * Everything he says is one of {@link ShopLines}, in a bubble over his head. He stays behind his counter, can't be hurt,
 * and has no say in what is sold or what it costs.
 */
public class ShopkeeperEntity extends ClaudeEntity implements Vendor {
    /** Something on his counter. World coordinates. */
    public record Ware(Vec3 at, ItemStack stack) {}

    private static final EntityDataAccessor<Component> SAYS = SynchedEntityData.defineId(ShopkeeperEntity.class, EntityDataSerializers.COMPONENT);
    /** The {@link Mood}, plus eight for every time one started, so that the same one twice in a row shows twice. */
    private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(ShopkeeperEntity.class, EntityDataSerializers.INT);

    /** Someone this near is in the shop, and out of it only when they are this far. */
    private static final double IN = 7, OUT = 10;
    /** Whoever comes back sooner than this is not greeted again. */
    private static final int AWAY = 20 * 20;
    /** How long you look at something before he has a word to say about it. */
    private static final int STARE = 14;
    private static final double SIDESTEP = 0.09;
    /** This far to the side of what you look at, he is near it and not hidden by it. */
    private static final double BESIDE = 1.8;

    private static final class Guest {
        int since, left = -AWAY, stare, looked;
        boolean in, met;
        Ware watched;
        final Set<Vec3> named = new HashSet<>();
    }

    private Stage stage = Stage.PATCHED;
    private Site.Trade trade = Site.Trade.SHOP;
    private Vec3 post = Vec3.ZERO;
    private Direction faces = Direction.SOUTH;
    private int reach;
    private Supplier<List<Ware>> wares = List::of;
    private Vec3 aside;
    private UUID asideFor;
    private final Deque<Component> extra = new ArrayDeque<>();
    private Event theme;
    private final Set<UUID> toldTheme = new HashSet<>();

    private final Map<UUID, Guest> guests = new HashMap<>();
    private final Map<Event, String> last = new EnumMap<>(Event.class);
    /** What the line in the bubble was about, or null if it was written for this party. */
    private Event said;
    private int quietAt, moodUntil, hitAt = -100;
    /** Client side: when the line and the mood began. */
    private int saysSince, moodSince;

    public ShopkeeperEntity(EntityType<? extends ShopkeeperEntity> type, Level level) {
        super(type, level);
    }

    /** He decides for himself where to look and go, below. */
    @Override
    protected void registerGoals() {}

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SAYS, Component.empty());
        builder.define(MOOD, 0);
    }

    /**
     * @param reach how far he may step to either side of his post
     * @param wares what is on sale right now
     */
    public void employ(String role, Stage stage, Site.Trade trade, Vec3 post, Direction faces, int reach, Supplier<List<Ware>> wares) {
        this.stage = stage;
        this.trade = trade;
        this.post = post;
        this.faces = faces;
        this.reach = reach;
        this.wares = wares;
        cast(role, (trade == Site.Trade.FOOD ? "cook_" : "shop_") + stage.number(), post, faces.toYRot(), 0, false);
        setCustomName(Component.translatable("killclaude.hub.name.host"));
        setCustomNameVisible(true);
    }

    /** What was settled before the layer began: what he may say about his shelves, whose thing is put aside, and lines written for this party. */
    public void brief(Event theme, Vec3 aside, UUID asideFor, List<Component> lines) {
        this.theme = theme;
        this.aside = aside;
        this.asideFor = asideFor;
        extra.clear();
        extra.addAll(lines);
    }

    public Stage stage() {
        return stage;
    }

    // ---- What he notices ------------------------------------------------------------------------

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 2 != 0) return;
        if (tickCount >= quietAt && !entityData.get(SAYS).getString().isEmpty()) entityData.set(SAYS, Component.empty());
        if (tickCount >= moodUntil && entityData.get(MOOD) % 8 != 0) entityData.set(MOOD, entityData.get(MOOD) / 8 * 8);
        List<Ware> shelf = wares.get();
        ServerPlayer nearest = null;
        for (ServerPlayer player : ((ServerLevel) level()).players()) {
            Guest guest = guests.computeIfAbsent(player.getUUID(), id -> new Guest());
            Vec3 from = player.position().subtract(post);
            double far = from.horizontalDistance();
            // From behind the wall it is not a visit.
            boolean front = from.x * faces.getStepX() + from.z * faces.getStepZ() > 0.5;
            boolean here = player.isAlive() && !player.isSpectator() && Math.abs(from.y) < 3.5 && far < (guest.in ? OUT : IN) && (front || guest.in);
            if (here && trade == Site.Trade.SHOP && tickCount % 10 == 0) FirstTimes.consider(player, FirstTimes.Card.SHOP);
            if (here != guest.in) {
                guest.in = here;
                if (here) enter(player, guest);
                else leave(player, guest, far);
            }
            if (!here) continue;
            watch(player, guest, shelf);
            if (nearest == null || player.distanceToSqr(this) < nearest.distanceToSqr(this)) nearest = player;
        }
        mind(nearest == null ? null : guests.get(nearest.getUUID()), nearest);
    }

    private void enter(ServerPlayer player, Guest guest) {
        guest.since = tickCount;
        guest.stare = 0;
        if (tickCount - guest.left < AWAY) return;
        mood(Mood.WAVE);
        if (guest.met) say(Event.BACK);
        else if (!extra.isEmpty()) say(extra.poll());
        else say(Event.GREET);
        guest.met = true;
    }

    private void leave(ServerPlayer player, Guest guest, double far) {
        guest.left = tickCount;
        // Not to someone who died or was taken elsewhere, and not to someone who only passed by.
        if (tickCount - guest.since < 60 || far > OUT + 6 || !player.isAlive() || player.isSpectator()) return;
        mood(Mood.WAVE);
        if (tickCount >= quietAt) say(Event.BYE);
    }

    private void watch(ServerPlayer player, Guest guest, List<Ware> shelf) {
        Ware ware = lookedAt(player, shelf);
        if (ware == null || guest.watched == null || !ware.at().equals(guest.watched.at())) guest.stare = 0;
        guest.watched = ware;
        if (ware == null) return;
        guest.stare += 2;
        if (guest.stare < STARE || tickCount < quietAt || tickCount - guest.looked < 50 || !guest.named.add(ware.at())) return;
        guest.looked = tickCount;
        mood(Mood.POINT);
        say(player.getUUID().equals(asideFor) && ware.at().equals(aside) ? Event.ASIDE : Event.LOOK, ware.stack().getHoverName());
    }

    /** What is closest to the middle of their view, within reach. */
    private static Ware lookedAt(ServerPlayer player, List<Ware> shelf) {
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        Ware best = null;
        double off = 0.55;
        for (Ware ware : shelf) {
            Vec3 to = ware.at().subtract(eye);
            double along = to.dot(look);
            if (along < 0.3 || along > 5) continue;
            double miss = to.subtract(look.scale(along)).length();
            if (miss >= off) continue;
            off = miss;
            best = ware;
        }
        return best;
    }

    /** Where he looks, and where behind his counter he stands. */
    private void mind(Guest guest, ServerPlayer player) {
        Vec3 want = post;
        if (player != null) {
            boolean busy = guest.watched != null && guest.stare >= 6;
            Vec3 at = busy ? guest.watched.at() : player.getEyePosition();
            getLookControl().setLookAt(at.x, at.y, at.z, 30, 40);
            Direction side = faces.getClockWise();
            // He only moves for things on the shelf: following every step you take would be odd.
            want = busy ? post.add(Vec3.atLowerCornerOf(side.getNormal()).scale(beside(player, guest.watched, side))) : position();
        } else {
            if (tickCount % 120 == 0) {
                double turn = Math.toRadians(faces.toYRot() + (getRandom().nextInt(3) - 1) * 40);
                getLookControl().setLookAt(getX() - Math.sin(turn) * 4, getEyeY() - getRandom().nextInt(2), getZ() + Math.cos(turn) * 4);
            }
            guests.values().forEach(g -> g.stare = 0);
        }
        Vec3 way = want.subtract(position()).multiply(1, 0, 1);
        if (way.lengthSqr() > 0.02) {
            Vec3 step = way.length() > SIDESTEP * 2 ? way.normalize().scale(SIDESTEP * 2) : way;
            setPos(getX() + step.x, getY(), getZ() + step.z);
        }
        setYRot(faces.toYRot());
    }

    /** How far along his counter he can be seen next to the thing and not behind it. */
    private double beside(ServerPlayer player, Ware ware, Direction side) {
        Vec3 out = Vec3.atLowerCornerOf(faces.getNormal()), along = Vec3.atLowerCornerOf(side.getNormal());
        Vec3 eye = player.position().subtract(post), thing = ware.at().subtract(post);
        double depth = eye.dot(out) - thing.dot(out), now = position().subtract(post).dot(along);
        double behind = depth < 0.3 ? thing.dot(along) : eye.dot(along) + (thing.dot(along) - eye.dot(along)) * eye.dot(out) / depth;
        double best = now;
        for (double at = -reach; at <= reach; at += 0.25) {
            double off = Math.abs(Math.abs(at - behind) - BESIDE), bestOff = Math.abs(Math.abs(best - behind) - BESIDE);
            if (off < bestOff - 0.13 || off < bestOff + 0.13 && Math.abs(at - now) < Math.abs(best - now)) best = at;
        }
        return best;
    }

    // ---- What happens at his counter ------------------------------------------------------------

    @Override
    public void bought() {
        mood(Mood.CHEER);
        ((ServerLevel) level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 1.6, getZ(), 8, 0.4, 0.4, 0.4, 0);
        // Someone buying three breads in a row gets one thank you.
        if (trade == Site.Trade.SHOP || tickCount >= quietAt || said != Event.BUY) say(Event.BUY);
    }

    @Override
    public void tooPoor(int missing) {
        mood(Mood.SHRUG);
        say(Event.POOR, missing);
    }

    @Override
    public void alreadyHad() {
        mood(Mood.SHRUG);
        say(Event.HAD);
    }

    private void upset(ServerPlayer player) {
        if (tickCount - hitAt < 12) return;
        hitAt = tickCount;
        mood(Mood.FLINCH);
        playSound(SoundEvents.PLAYER_HURT, 0.6f, stage.pitch);
        getLookControl().setLookAt(player);
        say(Event.HIT);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer && tickCount - (quietAt - 60) > 8) {
            if (theme != null && toldTheme.add(player.getUUID())) say(theme);
            else if (!extra.isEmpty()) say(extra.poll());
            else say(Event.CHAT);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof ServerPlayer player) upset(player);
        return false;
    }

    /** A left click on him with anything in hand. {@link Shopkeepers} hears of it from the client, because our weapons send no attack. */
    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        if (attacker instanceof ServerPlayer player) upset(player);
        return true;
    }

    // ---- Talking --------------------------------------------------------------------------------

    private void say(Event event, Object... with) {
        List<String> lines = new ArrayList<>(ShopLines.of(stage, trade, event));
        if (lines.isEmpty()) return;
        if (lines.size() > 1) lines.remove(last.get(event));
        String line = lines.get(getRandom().nextInt(lines.size()));
        last.put(event, line);
        say(Component.translatable(line, with));
        said = event;
    }

    private void say(Component line) {
        said = null;
        entityData.set(SAYS, line, true);
        quietAt = tickCount + 60 + line.getString().length();
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.7f, stage.pitch);
        if (stage == Stage.MACHINE) playSound(SoundEvents.NOTE_BLOCK_BIT.value(), 0.35f, 0.6f);
    }

    private void mood(Mood mood) {
        moodUntil = tickCount + mood.ticks;
        entityData.set(MOOD, (entityData.get(MOOD) / 8 + 1) % 1000 * 8 + mood.ordinal());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SAYS.equals(key)) saysSince = tickCount;
        if (MOOD.equals(key)) moodSince = tickCount;
    }

    /** Empty while he is quiet. */
    public Component says() {
        return entityData.get(SAYS);
    }

    public int saysFor() {
        return tickCount - saysSince;
    }

    public Mood mood() {
        return Mood.values()[entityData.get(MOOD) % 8];
    }

    public int moodFor() {
        return tickCount - moodSince;
    }
}
