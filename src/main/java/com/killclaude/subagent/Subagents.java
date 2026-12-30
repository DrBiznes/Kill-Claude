package com.killclaude.subagent;

import com.killclaude.KcIds;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.items.ItemKind;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.run.save.SavePart;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingSwapItemsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Who has which Subagent with them. One each. Server thread only. Which ones a player owns, and which of them comes along,
 * is in their profile ({@link Herd}); the playground lends out others.
 */
public final class Subagents {
    private Subagents() {}

    /** One pet, wherever its body is. */
    static final class Pet {
        final SubagentKind kind;
        SubagentSkin skin;
        Outfit wears = Outfit.NONE;
        float health = SubagentTuning.HEALTH;
        boolean down;
        /** How long until F works again, in ticks, and how long that wait was when it began. */
        int wait, waitOf;
        /** What a Carry has. It counts for nothing until it is taken back. */
        ItemStack held = ItemStack.EMPTY;
        /** What it had when the run began. Nothing comes into a run, and nothing out of it. */
        private ItemStack outside = ItemStack.EMPTY;
        private boolean inRun;
        /** What it shows off with, or null. */
        @Nullable String trick;
        @Nullable SubagentEntity body;

        Pet(SubagentKind kind, SubagentSkin skin) {
            this.kind = kind;
            this.skin = skin;
        }

        /** What is on its tag, or what it is. */
        Component title() {
            return wears.name().isEmpty() ? kind.title() : Component.literal(wears.name());
        }
    }

    private static final Map<UUID, Pet> WITH = new HashMap<>();
    /** What Carry held when the run was left. Its owner gets it with the rest of their pack. */
    private static final Map<UUID, ItemStack> WAITING = new HashMap<>();
    private static boolean hushed;

    static void init(IEventBus bus) {
        bus.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        // Before a run or anything else looks at the pack for the last time.
        bus.addListener(EventPriority.HIGHEST, (PlayerEvent.PlayerLoggedOutEvent event) -> {
            Pet pet = WITH.get(event.getEntity().getUUID());
            if (pet == null || !(event.getEntity() instanceof ServerPlayer player)) return;
            giveBack(player, pet);
            away(pet);
        });
        // F is Minecraft's key for swapping hands. With a Subagent that is equipment it is the key for that, so we add none of our own
        // (docs/SUBAGENTS.md §3). Before PackRules, which only says that there is nothing to swap in a run.
        bus.addListener(EventPriority.HIGHEST, (LivingSwapItemsEvent.Hands event) -> {
            if (event.getEntity() instanceof ServerPlayer player && use(player)) event.setCanceled(true);
        });
        bus.addListener((ServerStoppedEvent event) -> {
            WITH.clear();
            WAITING.clear();
            Fights.clear();
            hushed = false;
        });
        RunEvents.listen((run, event) -> {
            if (event instanceof RunEvent.Began) {
                WAITING.clear();
                run.keep(new InTheBox());
                // A run starts with everybody's ready.
                for (ServerPlayer player : run.party()) ready(player);
            } else if (event instanceof RunEvent.Over) {
                WAITING.clear();
            } else if (event instanceof RunEvent.FightOver fight && fight.won()) {
                // Whoever knows a trick shows it when a fight is won.
                for (ServerPlayer player : run.party()) {
                    Pet pet = of(player);
                    if (pet != null) showOff(pet);
                }
            }
        });
    }

    // ---- Calling one ---------------------------------------------------------------------------------

    /** The one with this player, or null while there is none, or while its body is on the way. */
    public static @Nullable SubagentEntity body(ServerPlayer player) {
        Pet pet = WITH.get(player.getUUID());
        return pet == null || pet.body == null || pet.body.isRemoved() ? null : pet.body;
    }

    static @Nullable Pet of(ServerPlayer player) {
        return WITH.get(player.getUUID());
    }

    /** This one comes along from now on, in place of any other. */
    public static void call(ServerPlayer player, SubagentKind kind, SubagentSkin skin) {
        call(player, kind, skin, Outfit.NONE, null);
    }

    /** @param from where it stands already, or null for right beside the player */
    static void call(ServerPlayer player, SubagentKind kind, SubagentSkin skin, Outfit wears, @Nullable Vec3 from) {
        sendHome(player);
        Pet pet = new Pet(kind, skin);
        pet.wears = wears;
        pet.inRun = inRun(player);
        WITH.put(player.getUUID(), pet);
        if (player.isAlive() && !player.isSpectator()) arrive(player, pet, from == null ? SubagentEntity.beside(player) : from);
        say(player, pet, "hello");
    }

    public static void sendHome(ServerPlayer player) {
        Pet pet = WITH.remove(player.getUUID());
        if (pet == null) return;
        giveBack(player, pet);
        away(pet);
    }

    /**
     * F, or the playground's button: the one that is along does its one thing, if it is equipment, in a fight and ready.
     *
     * @return whether the key was this one's, also when it only shook its head. False leaves F to Minecraft.
     */
    public static boolean use(ServerPlayer player) {
        Pet pet = of(player);
        SubagentEntity body = body(player);
        if (pet == null || body == null || !pet.kind.flies() || Ranch.at(player)) return false;
        if (body.using()) return true;
        if (pet.wait > 0) {
            body.no();
            tell(player, Component.translatable("killclaude.subagent.waits", pet.title(), (pet.wait + 19) / 20));
            return true;
        }
        int wait = body.use(player);
        if (wait == 0) {
            body.no();
            tell(player, Component.translatable("killclaude.subagent.nothing", pet.title()));
            return true;
        }
        pet.wait = pet.waitOf = wait;
        body.showWait(wait, wait);
        return true;
    }

    /** For tests and the playground: no more waiting. */
    public static void ready(ServerPlayer player) {
        Pet pet = of(player);
        if (pet == null || pet.wait == 0) return;
        pet.wait = 0;
        if (pet.body != null) {
            pet.body.showWait(0, pet.waitOf);
            pet.body.ready();
        }
    }

    /** How long this player's still waits, in ticks. */
    public static int waits(ServerPlayer player) {
        Pet pet = of(player);
        return pet == null ? 0 : pet.wait;
    }

    /** For tests and the playground: the last hit of ten. */
    public static void knockOut(ServerPlayer player) {
        Pet pet = of(player);
        if (pet == null || pet.body == null) return;
        pet.health = SubagentTuning.HIT;
        pet.body.wound();
    }

    /** What it does when there is something to be glad about, from now on. It does it once to show. */
    static void trick(ServerPlayer player, @Nullable String trick) {
        Pet pet = of(player);
        if (pet == null) return;
        pet.trick = trick;
        showOff(pet);
    }

    private static void showOff(Pet pet) {
        if (pet.trick != null && !pet.down && pet.body != null && !pet.body.isRemoved() && (pet.body.mode() == SubagentEntity.Mode.WALK || pet.body.mode() == SubagentEntity.Mode.FLY && !pet.body.using())) pet.body.play(pet.trick);
    }

    static void paint(ServerPlayer player, SubagentSkin skin) {
        Pet pet = of(player);
        if (pet == null) return;
        pet.skin = skin;
        if (pet.body != null) pet.body.look(pet.kind, skin);
    }

    static void dress(ServerPlayer player, Outfit wears) {
        Pet pet = of(player);
        if (pet == null) return;
        pet.wears = wears;
        if (pet.body != null) pet.body.wear(wears);
    }

    private static boolean inRun(ServerPlayer player) {
        return player.level().dimension() == KcIds.RUN;
    }

    private static void arrive(ServerPlayer player, Pet pet, Vec3 at) {
        SubagentEntity body = new SubagentEntity(SubagentModule.SUBAGENT.get(), player.level());
        body.moveTo(at, player.getYRot(), 0);
        pet.body = body;
        body.bind(pet, player);
        player.level().addFreshEntity(body);
        KitFx.particles(player.serverLevel(), ParticleTypes.POOF, body.position().add(0, 0.35, 0), 6, 0.2, 0.02);
    }

    private static void away(Pet pet) {
        if (pet.body != null) pet.body.discard();
        pet.body = null;
    }

    /** Its body is wherever its owner is and plays, and nowhere else. */
    private static void tick(MinecraftServer server) {
        for (Map.Entry<UUID, Pet> entry : WITH.entrySet()) {
            ServerPlayer owner = server.getPlayerList().getPlayer(entry.getKey());
            Pet pet = entry.getValue();
            // The wait runs wherever its owner is, also while they are down or away.
            if (pet.wait > 0) {
                pet.wait--;
                boolean there = pet.body != null && !pet.body.isRemoved();
                if (there && pet.wait % 10 == 0) pet.body.showWait(pet.wait, pet.waitOf);
                if (there && pet.wait == 0) pet.body.ready();
            }
            if (owner == null) {
                away(pet);
                continue;
            }
            if (inRun(owner) != pet.inRun) {
                pet.inRun = !pet.inRun;
                if (pet.inRun) pet.outside = pet.held;
                hold(pet, pet.inRun ? ItemStack.EMPTY : pet.outside);
                if (!pet.inRun) pet.outside = ItemStack.EMPTY;
            }
            boolean here = owner.isAlive() && !owner.isSpectator() && CombatZones.isCombatZone(owner);
            if (pet.body != null && (!here || pet.body.isRemoved() || pet.body.level() != owner.level() || pet.body.owner() != owner)) away(pet);
            if (here && pet.body == null) arrive(owner, pet, SubagentEntity.beside(owner));
        }
        if (WAITING.isEmpty()) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (inRun(player) && WAITING.containsKey(player.getUUID())) player.getInventory().placeItemBackInInventory(WAITING.remove(player.getUUID()));
        }
    }

    // ---- What Carry holds ------------------------------------------------------------------------------

    private static void hold(Pet pet, ItemStack stack) {
        pet.held = stack;
        if (pet.body != null) pet.body.showHeld(stack);
    }

    private static void giveBack(ServerPlayer player, Pet pet) {
        if (pet.held.isEmpty()) return;
        ItemStack back = pet.held;
        hold(pet, ItemStack.EMPTY);
        player.getInventory().placeItemBackInInventory(back);
    }

    /** What is in the hand and what is in the box change places. */
    static void swap(ServerPlayer player, Pet pet) {
        ItemStack hand = player.getMainHandItem();
        if (hand.isEmpty() && pet.held.isEmpty()) {
            tell(player, Component.translatable("killclaude.subagent.carry.empty"));
            return;
        }
        // Wool and cards are nobody's to put away, and some things never leave whoever has them.
        if (!hand.isEmpty() && (ItemKind.of(hand) == ItemKind.OTHER || hand.getItem() instanceof ItemKind.Bound)) {
            tell(player, Component.translatable("killclaude.subagent.carry.no", hand.getHoverName()));
            return;
        }
        ItemStack back = pet.held;
        hold(pet, hand.copy());
        player.setItemInHand(InteractionHand.MAIN_HAND, back);
        tell(player, pet.held.isEmpty() ? Component.translatable("killclaude.subagent.carry.back", back.getHoverName())
                : Component.translatable("killclaude.subagent.carry.has", pet.held.getHoverName()));
        if (pet.body != null) {
            pet.body.play("give");
            pet.body.chirp(back.isEmpty() ? 1.4f : 1.7f);
        }
    }

    /** What is in the boxes, in a run's save. */
    private static final class InTheBox implements SavePart {
        @Override
        public String id() {
            return "subagents";
        }

        @Override
        public CompoundTag save(HolderLookup.Provider registries) {
            Map<UUID, ItemStack> all = new HashMap<>(WAITING);
            WITH.forEach((id, pet) -> {
                if (pet.inRun && !pet.held.isEmpty()) all.put(id, pet.held);
            });
            ListTag list = new ListTag();
            all.forEach((id, stack) -> {
                CompoundTag one = new CompoundTag();
                one.putUUID("Player", id);
                one.put("Item", stack.save(registries));
                list.add(one);
            });
            CompoundTag tag = new CompoundTag();
            tag.put("Held", list);
            return tag;
        }

        @Override
        public void load(CompoundTag tag, int version, HolderLookup.Provider registries) {
            Map<UUID, ItemStack> all = new HashMap<>();
            for (Tag one : tag.getList("Held", Tag.TAG_COMPOUND)) {
                CompoundTag held = (CompoundTag) one;
                ItemStack stack = ItemStack.parseOptional(registries, held.getCompound("Item"));
                if (!stack.isEmpty()) all.put(held.getUUID("Player"), stack);
            }
            WAITING.putAll(all);
        }
    }

    // ---- Talking ------------------------------------------------------------------------------------------

    static boolean hushed() {
        return hushed;
    }

    static void hush(boolean quiet) {
        hushed = quiet;
    }

    /** One of its few lines, over the hotbar: {@code hello}, {@code down}, {@code up} or {@code home}. */
    static void say(ServerPlayer owner, Pet pet, String line) {
        if (!hushed) tell(owner, Component.translatable("killclaude.subagent.says", pet.title(), Component.translatable("killclaude.subagent.line." + line)));
    }

    private static void tell(ServerPlayer player, Component text) {
        player.displayClientMessage(text, true);
    }
}
