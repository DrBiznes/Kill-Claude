package com.killclaude.ai;

import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.spell.SpellItems;
import com.killclaude.director.FightRules;
import com.killclaude.director.LootRolls;
import com.killclaude.items.PassiveItem;
import com.killclaude.items.Tokens;
import com.killclaude.net.OfferPayload;
import com.killclaude.physics.SableBridge;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.show.CrateShow;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.save.NotSaved;
import com.killclaude.run.save.Saved;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The card in play (docs/AI_DIRECTOR.md §4): the note floating in front of a player, the bet that is on, or the crate on its way. One at a
 * time. Everything it puts into the world goes when the card ends, whichever way that is. Server thread only.
 */
final class Table {
    /** On every part of the note. */
    static final String TAG = "kc_claude_note";
    /** Ticks a note floats, and a bet waits for a fight. */
    static final int OFFER = 40 * 20, OFFER_ALL = 60 * 20, WAIT = 5 * 60 * 20;
    static final int HURRY = 45 * 20;
    /** Walking away only counts after this: whoever is on the way somewhere has to read it first, and can still say yes in the chat. */
    static final int NOTICE = 25 * 20;
    /** Further from the note than this is walking away. */
    private static final double AWAY = 24;

    private static final String NOTE = "a note that nobody has answered was never there", FIGHT = "nothing is saved in a fight";

    enum End {
        /** Bets. */
        WON, LOST,
        /** A trade was made, or a crate has landed. */
        DONE,
        /** They let it go. */
        LEFT,
        /** It came to nothing, and that is nobody's fault. */
        OFF
    }

    interface Listener {
        void ended(Legal card, End how);
    }

    /** A bet somebody took, and the fight for it is still to come. The only state of a card that a saved run can have. */
    record State(Legal card, UUID who, int since) {}

    @NotSaved("the run itself")
    private final Run run;
    @NotSaved("the director")
    private final Listener listener;

    @Saved(Director.PART)
    private @Nullable Legal card;
    @Saved(Director.PART)
    private UUID who = new UUID(0, 0);
    @Saved(Director.PART)
    private int since;
    /** While the note floats. */
    @NotSaved(NOTE)
    private @Nullable LiveSite noteAt;
    @NotSaved(NOTE)
    private @Nullable Entity box;
    @NotSaved(NOTE)
    private final List<Entity> note = new ArrayList<>();
    @NotSaved(NOTE)
    private Vec3 noteSpot = Vec3.ZERO;
    /** What the note says, for the box in the HUD. */
    @NotSaved(NOTE)
    private Component head = Component.empty(), body = Component.empty();
    /** Who has said yes to what everybody has to say yes to. */
    @NotSaved(NOTE)
    private final Set<UUID> yes = new HashSet<>();
    /** Once a bet was taken: the fight it is about, when that has begun. */
    @Saved(Director.PART)
    private boolean taken;
    @NotSaved(FIGHT)
    private @Nullable LiveSite place;
    @NotSaved(FIGHT)
    private String fight = "";
    @NotSaved(FIGHT)
    private boolean broken;

    Table(Run run, Listener listener) {
        this.run = run;
        this.listener = listener;
    }

    /** @return whether there was room for it. If not, nothing has happened */
    boolean put(Legal legal, ServerPlayer player) {
        LiveSite site = run.siteOf(player);
        if (card != null || site == null) return false;
        if (legal.card() == Card.DARE) {
            bet(legal, player);
            return true;
        }
        boolean crate = legal.card() == Card.DELIVERY;
        Vec3 spot = spot(player, crate);
        if (spot == null) return false;
        if (crate) {
            LootRolls.Kind kind = switch (legal.option()) {
                case "food" -> LootRolls.Kind.FOOD;
                case "bullets" -> LootRolls.Kind.AMMO;
                default -> LootRolls.Kind.HEALING;
            };
            ItemStack inside = LootRolls.one(player, kind, 1, run.seed() ^ run.ticks());
            if (inside.isEmpty()) return false;
            site.play(new CrateShow(site, local(site, spot), List.of(inside), player.getUUID()));
        } else {
            note(site, spot, legal, player);
        }
        card = legal;
        who = player.getUUID();
        since = run.ticks();
        taken = false;
        broken = false;
        place = null;
        yes.clear();
        if (crate) end(End.DONE);
        return true;
    }

    /** Losing one costs nothing and it makes nothing harder, so nobody is asked: it is on. */
    private void bet(Legal legal, ServerPlayer player) {
        card = legal;
        who = player.getUUID();
        since = run.ticks();
        taken = true;
        broken = false;
        place = null;
        yes.clear();
        player.playNotifySound(SoundEvents.BOOK_PUT, SoundSource.PLAYERS, 1, 1);
        player.displayClientMessage(Component.translatable("killclaude.director.dare." + legal.option(), legal.pays()).withStyle(ChatFormatting.GOLD), true);
    }

    private static Vec3 local(LiveSite site, Vec3 world) {
        return world.subtract(Vec3.atLowerCornerOf(site.site.origin));
    }

    /** A free place near the player: at their eyes for a note, on the ground for a crate. Straight ahead first. */
    private static @Nullable Vec3 spot(ServerPlayer player, boolean ground) {
        var level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        for (double far = 2.6; far >= 1.4; far -= 0.6) {
            for (int turn : new int[] {0, 30, -30, 60, -60, 90, -90, 135, -135, 180}) {
                Vec3 to = eye.add(Vec3.directionFromRotation(0, player.getYRot() + turn).scale(far));
                // Half a block more than needed, so that it doesn't stick in a wall.
                Vec3 behind = to.add(to.subtract(eye).normalize().scale(0.5));
                if (level.clip(new ClipContext(eye, behind, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player)).getType() != HitResult.Type.MISS) continue;
                if (!ground) return to;
                var floor = level.clip(new ClipContext(to, to.add(0, -3, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
                // Not over an edge, not into water, not on a physics object that moves on without it, and somewhere it can be walked to.
                if (floor.getType() == HitResult.Type.BLOCK && level.getFluidState(floor.getBlockPos()).isEmpty() && SableBridge.bodyAt(level, floor.getBlockPos()) == null
                        && Math.abs(floor.getLocation().y - player.getY()) < 1.2) return floor.getLocation();
            }
        }
        return null;
    }

    // ---- The note --------------------------------------------------------------------------------

    private int house(Legal legal) {
        House house = House.byId(legal.option());
        return house == null ? 0 : house.pays(run.layer());
    }

    private void note(LiveSite site, Vec3 spot, Legal legal, ServerPlayer player) {
        boolean all = legal.card().asksEveryone();
        Vec3 at = local(site, spot);
        Component head = Component.translatable("killclaude.director.note." + legal.card().id() + ".head", player.getDisplayName()).withStyle(ChatFormatting.GOLD);
        Component body = switch (legal.card()) {
            case SWAP -> Trade.of(legal.option()).text();
            case RIVAL -> Component.translatable("killclaude.director.note.rival", rivalName(legal), Component.translatable("entity.killclaude." + legal.option()));
            case HOUSE_RULE -> Component.translatable("killclaude.director.house." + legal.option(), house(legal));
            default -> Component.translatable("killclaude.director.note.last_bet");
        };
        ItemStack show = switch (legal.card()) {
            case SWAP -> Trade.of(legal.option()).picture();
            case RIVAL -> new ItemStack(Items.NAME_TAG);
            case LAST_BET -> new ItemStack(Items.BELL);
            default -> new ItemStack(Items.PAPER);
        };
        this.head = head;
        this.body = body;
        Component how = Component.translatable(all && living().size() > 1 ? "killclaude.director.note.how_all" : "killclaude.director.note.how").withStyle(ChatFormatting.GRAY);
        CompoundTag text = new CompoundTag();
        text.putString("id", "minecraft:text_display");
        text.putString("text", Component.Serializer.toJson(Component.empty().withColor(0xFAF9F5).append(head).append("\n").append(body).append("\n").append(how), site.level.registryAccess()));
        text.putInt("line_width", 170);
        text.putInt("background", 0xE6141413);
        paper(site, text, at.add(0, -0.1, 0), 0.5f);
        CompoundTag picture = new CompoundTag();
        picture.putString("id", "minecraft:item_display");
        picture.put("item", show.save(site.level.registryAccess()));
        picture.putString("item_display", "gui");
        paper(site, picture, at.add(0, -0.4, 0), 0.45f);
        CompoundTag tag = new CompoundTag();
        tag.putString("id", "minecraft:interaction");
        tag.putFloat("width", 1.4f);
        tag.putFloat("height", 1.7f);
        tag.putBoolean("response", true);
        box = site.spawnDisplay(tag, TAG, at.add(0, -0.7, 0));
        noteAt = site;
        noteSpot = spot;
        site.sound(BlockPos.containing(at), SoundEvents.BOOK_PAGE_TURN, 1, 1.1f);
    }

    /** One part of the note, at its size and always turned to whoever looks. */
    private void paper(LiveSite site, CompoundTag tag, Vec3 at, float size) {
        tag.putString("billboard", "center");
        // Readable in the dark.
        CompoundTag light = new CompoundTag();
        light.putInt("sky", 15);
        light.putInt("block", 15);
        tag.put("brightness", light);
        CompoundTag shape = new CompoundTag();
        shape.put("translation", floats(0, 0, 0));
        shape.put("scale", floats(size, size, size));
        shape.put("left_rotation", floats(0, 0, 0, 1));
        shape.put("right_rotation", floats(0, 0, 0, 1));
        tag.put("transformation", shape);
        Entity part = site.spawnDisplay(tag, TAG, at);
        if (part != null) note.add(part);
    }

    private static ListTag floats(float... values) {
        ListTag out = new ListTag();
        for (float v : values) out.add(FloatTag.valueOf(v));
        return out;
    }

    private void takeNoteAway() {
        note.forEach(Entity::discard);
        note.clear();
        if (box != null) box.discard();
        noteAt = null;
        box = null;
    }

    boolean isNote(Entity entity) {
        return entity == box;
    }

    /** What this player can click to say yes, or null if nothing waits for their answer. */
    @Nullable Entity note(ServerPlayer player) {
        return card != null && card.card().asksEveryone() ? player.isSpectator() || yes.contains(player.getUUID()) ? null : box : who.equals(player.getUUID()) ? box : null;
    }

    /** The note as this player's HUD shows it, with the time it has left, or null if nothing waits for their answer. */
    @Nullable OfferPayload offer(ServerPlayer player) {
        if (card == null || noteAt == null || note(player) == null) return null;
        boolean all = card.card().asksEveryone();
        int total = all ? OFFER_ALL : OFFER;
        List<ServerPlayer> living = living();
        return new OfferPayload(true, head, body, Math.max(0, total - (run.ticks() - since)), total, all && living.size() > 1 ? (int) living.stream().filter(p -> yes.contains(p.getUUID())).count() : 0,
                all && living.size() > 1 ? living.size() : 0);
    }

    private List<ServerPlayer> living() {
        return run.party().stream().filter(p -> !p.isSpectator()).toList();
    }

    private void tellAll(Component text) {
        run.party().forEach(p -> p.displayClientMessage(text, true));
    }

    /** Somebody used the note. */
    void use(ServerPlayer player) {
        if (card == null || noteAt == null || player.isSpectator()) return;
        if (card.card().asksEveryone()) {
            if (!yes.add(player.getUUID())) return;
            player.playNotifySound(SoundEvents.BOOK_PUT, SoundSource.PLAYERS, 1, 1);
            List<ServerPlayer> all = living();
            long said = all.stream().filter(p -> yes.contains(p.getUUID())).count();
            if (said == all.size()) agreed();
            else tellAll(Component.translatable("killclaude.director.note.said_yes", player.getDisplayName(), said, all.size()));
            return;
        }
        if (!who.equals(player.getUUID())) {
            player.displayClientMessage(Component.translatable("killclaude.director.note.not_yours"), true);
            return;
        }
        boolean made = Trade.of(card.option()).make(player);
        player.playNotifySound(made ? SoundEvents.VILLAGER_YES : SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8f, 1.2f);
        if (!made) player.displayClientMessage(Component.translatable("killclaude.director.note.not_there"), true);
        end(made ? End.DONE : End.OFF);
    }

    /** Somebody it asks said no. One no is enough for what everybody has to agree to. */
    void refuse(ServerPlayer player) {
        if (card != null && noteAt != null && note(player) != null) end(End.LEFT);
    }

    // ---- What everybody has to say yes to --------------------------------------------------------

    private void agreed() {
        if (card.card() == Card.LAST_BET) {
            end(run.raiseMountain() ? End.DONE : End.OFF);
            return;
        }
        FightRules rules = rules(card);
        if (rules == null) {
            end(End.OFF);
            return;
        }
        takeNoteAway();
        taken = true;
        since = run.ticks();
        arm(rules);
        tellAll(Component.translatable("killclaude.director.note.agreed"));
    }

    private void arm(FightRules rules) {
        run.nextFight(rules, (site, id) -> {
            place = site;
            fight = id;
        });
    }

    private @Nullable FightRules rules(Legal legal) {
        if (legal.card() == Card.RIVAL) {
            Component name = Component.translatable("killclaude.director.rival.name", rivalName(legal), Component.translatable("entity.killclaude." + legal.option()));
            return new FightRules(1, 1, 1, false, new FightRules.Rival(legal.option(), name));
        }
        House house = House.byId(legal.option());
        return house == null ? null : house.rules;
    }

    private String rivalName(Legal legal) {
        return Moves.rivalName(run.seed(), legal.option());
    }

    private void tickAll(int gone) {
        if (run.outcome() != null) {
            end(End.OFF);
        } else if (!taken) {
            List<ServerPlayer> all = living();
            if (all.isEmpty()) end(End.OFF);
            // Whoever hadn't answered went down or left the game.
            else if (all.stream().allMatch(p -> yes.contains(p.getUUID()))) agreed();
            else if (gone >= OFFER_ALL || gone >= NOTICE && all.stream().allMatch(this::away)) end(End.LEFT);
        } else if (place == null) {
            if (run.finaleStarted() || gone >= WAIT) end(End.OFF);
        } else if (!place.fighting(fight)) {
            end(place.isCleared(fight) ? End.WON : End.OFF);
        }
    }

    private boolean away(ServerPlayer player) {
        return run.siteOf(player) != noteAt || player.position().distanceToSqr(noteSpot) > AWAY * AWAY;
    }

    // ---- The bet ---------------------------------------------------------------------------------

    void tick() {
        if (card == null) return;
        ServerPlayer player = run.party().stream().filter(p -> p.getUUID().equals(who)).findFirst().orElse(null);
        int gone = run.ticks() - since;
        if (card.card().asksEveryone()) {
            tickAll(gone);
            return;
        }
        // Whoever lost the connection, or isn't back in a run that goes on, still has the bet they took.
        if (run.outcome() != null || player == null && (!taken || place != null || gone >= WAIT)) {
            end(End.OFF);
            return;
        }
        if (player == null) return;
        if (!taken) {
            if (player.isSpectator()) end(End.OFF);
            else if (gone >= OFFER || gone >= NOTICE && away(player)) end(End.LEFT);
            return;
        }
        if (place == null) {
            if (player.isSpectator() || run.finaleStarted() || gone >= WAIT) {
                end(End.OFF);
                return;
            }
            LiveSite site = run.siteOf(player);
            if (site == null) return;
            // A boss is no "next fight": the bet stays on for after it.
            String next = site.fightsAround(player.position()).stream().filter(id -> !site.site.bosses.containsKey(id)).sorted().findFirst().orElse(null);
            if (next == null) return;
            place = site;
            fight = next;
            since = run.ticks();
            gone = 0;
        }
        boolean hurry = card.option().equals("hurry");
        if (!place.fighting(fight)) {
            // Called off without a winner: nobody owes anything.
            end(!place.isCleared(fight) ? End.OFF : broken || player.isSpectator() ? End.LOST : End.WON);
        } else if (broken || player.isSpectator() || hurry && gone >= HURRY) {
            end(End.LOST);
        } else if (gone % 10 == 0) {
            Component left = hurry ? Component.translatable("killclaude.director.dare.left", (HURRY - gone + 19) / 20) : Component.translatable("killclaude.director.dare." + card.option() + ".short");
            player.displayClientMessage(left.copy().withStyle(ChatFormatting.GOLD), true);
        }
    }

    private boolean fightingFor(Entity player, String option) {
        return card != null && taken && place != null && who.equals(player.getUUID()) && card.option().equals(option);
    }

    void hurt(ServerPlayer player) {
        if (fightingFor(player, "unhurt")) broken = true;
    }

    /** What an item or an old burn does by itself doesn't count. */
    void hit(TriggerContext ctx) {
        DamageEvent damage = ctx.damage();
        if (damage == null || ctx.procDepth() > 0 || damage.kind == DamageEvent.Kind.STATUS || !fightingFor(ctx.owner(), "wands_only")) return;
        Item with = BuiltInRegistries.ITEM.get(damage.sourceId);
        if (!(with instanceof SpellItems.WandItem) && !(with instanceof PassiveItem)) broken = true;
    }

    // ---- The end ---------------------------------------------------------------------------------

    private void end(End how) {
        Legal was = card;
        takeNoteAway();
        card = null;
        place = null;
        if (was == null) return;
        if (was.card().asksEveryone()) {
            House house = House.byId(was.option());
            run.nextFight(null, null);
            if (how == End.WON && house != null && house.pays(run.layer()) > 0) run.pay(RunEvent.Pay.CLAUDE, house.pays(run.layer()), Component.translatable("killclaude.director.house.why"));
            listener.ended(was, how);
            return;
        }
        ServerPlayer player = run.party().stream().filter(p -> p.getUUID().equals(who)).findFirst().orElse(null);
        if (player != null && how == End.WON) {
            Tokens.add(player, was.pays(), "bet");
            player.sendSystemMessage(Component.translatable("killclaude.loot.pay", was.pays(), Component.translatable("killclaude.director.dare.why")).withStyle(ChatFormatting.GOLD));
            player.playNotifySound(SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 0.8f);
        } else if (player != null && how == End.LOST) {
            player.displayClientMessage(Component.translatable("killclaude.director.dare.lost"), true);
            player.playNotifySound(SoundEvents.NOTE_BLOCK_DIDGERIDOO.value(), SoundSource.PLAYERS, 0.8f, 0.7f);
        }
        listener.ended(was, how);
    }

    /** The run is over. */
    void clear() {
        takeNoteAway();
        card = null;
        run.nextFight(null, null);
    }

    /** Whether a note waits for an answer. */
    boolean open() {
        return card != null && !taken;
    }

    @Nullable State saved() {
        return card == null || !taken ? null : new State(card, who, since);
    }

    void load(@Nullable State saved) {
        if (saved == null) return;
        card = saved.card;
        who = saved.who;
        since = saved.since;
        taken = true;
        if (!card.card().asksEveryone()) return;
        FightRules rules = rules(card);
        if (rules != null) arm(rules);
    }
}
