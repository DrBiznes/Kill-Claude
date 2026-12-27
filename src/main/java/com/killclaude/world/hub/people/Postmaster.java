package com.killclaude.world.hub.people;

import com.killclaude.lobby.Lobby;
import com.killclaude.net.KcNetwork;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubPeople;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.entity.SkullBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RotationSegment;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Inviting a friend by hand (docs/HUB_PEOPLE.md §4): ask, take an envelope, and the host's own game writes the address on it.
 * Taking the envelope is the yes: from then on the world is open to friends.
 */
public final class Postmaster {
    private Postmaster() {}

    /** Who has heard today what this counter is for. */
    private static final Set<UUID> ASKED = new HashSet<>();
    /** Everybody who was in the game when somebody last looked, so that a new face is noticed. */
    private static final Set<UUID> KNOWN = new HashSet<>();

    static void init(IEventBus bus) {
        // Before the hub's own rule that furniture is only for looking at.
        bus.addListener(EventPriority.HIGH, Postmaster::onUseBlock);
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) takeLetters(player);
        });
        bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) takeLetters(player);
        });
    }

    static void forget() {
        ASKED.clear();
        KNOWN.clear();
    }

    /** Friends join the host's own game, so nobody else can invite. */
    static boolean isHost(ServerPlayer player) {
        return !player.server.isDedicatedServer() && player.server.isSingleplayerOwner(player.getGameProfile());
    }

    private static boolean full(ServerPlayer player) {
        return player.server.getPlayerCount() >= Lobby.MAX_PARTY;
    }

    /** A click on the postmaster, or the bell. @return false if there is nothing to say about letters, so that they chat */
    static boolean talk(ServerPlayer player, ResidentEntity postmaster) {
        if (!ASKED.add(player.getUUID())) return false;
        postmaster.say(!isHost(player) ? "guest" : full(player) ? "full" : "invite");
        return true;
    }

    private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (HubLayout.of(event.getLevel()) != HubLayout.LAND) return;
        boolean bell = event.getPos().equals(HubLayout.LAND.world(HubPeople.BELL)), letters = event.getPos().equals(HubLayout.LAND.world(HubPeople.LETTERS));
        if (!bell && !letters) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() != InteractionHand.MAIN_HAND || !(event.getEntity() instanceof ServerPlayer player)) return;
        if (letters) takeOne(player);
        else ring(player, event.getPos());
    }

    private static void ring(ServerPlayer player, BlockPos at) {
        if (player.level().getBlockState(at).getBlock() instanceof BellBlock block) block.attemptToRing(player.level(), at, null);
        ResidentEntity postmaster = at(player.serverLevel());
        if (postmaster == null) return;
        postmaster.face(player.getEyePosition(), 80);
        postmaster.say(!isHost(player) ? "guest" : full(player) ? "full" : "invite");
        ASKED.add(player.getUUID());
    }

    /** The yes. With a letter in the bag already it only tries again. */
    static void takeOne(ServerPlayer player) {
        ResidentEntity postmaster = at(player.serverLevel());
        if (postmaster != null) postmaster.face(player.getEyePosition(), 80);
        ASKED.add(player.getUUID());
        if (!isHost(player) || full(player)) {
            if (postmaster != null) postmaster.say(isHost(player) ? "full" : "guest");
            return;
        }
        if (!hasLetter(player) && !give(player)) return;
        player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1, 1);
        if (postmaster != null) postmaster.say("writing");
        KcNetwork.sendToPlayer(player, new LetterPayloads.Open());
    }

    private static boolean give(ServerPlayer player) {
        Inventory inv = player.getInventory();
        int slot = inv.getFreeSlot();
        if (slot < 0) return false;
        inv.setItem(slot, new ItemStack(Post.LETTER.get()));
        if (Inventory.isHotbarSlot(slot)) {
            inv.selected = slot;
            player.connection.send(new ClientboundSetCarriedItemPacket(slot));
        }
        player.inventoryMenu.broadcastChanges();
        return true;
    }

    /** What the host's own game says about the address. */
    static void report(ServerPlayer player, LetterPayloads.News news) {
        if (!isHost(player) || !hasLetter(player) || HubLayout.of(player.level()) != HubLayout.LAND) return;
        ResidentEntity postmaster = at(player.serverLevel());
        if (postmaster != null) postmaster.say(news.name().toLowerCase(java.util.Locale.ROOT));
        if (news != LetterPayloads.News.COPIED) return;
        takeLetters(player);
        player.serverLevel().sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 1.4, player.getZ(), 6, 0.1, 0.3, 0.1, 0.02);
        player.level().playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.BLOCKS, 0.4f, 1.8f);
    }

    static boolean hasLetter(ServerPlayer player) {
        return player.getInventory().hasAnyMatching(stack -> stack.is(Post.LETTER.get()));
    }

    private static void takeLetters(ServerPlayer player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(Post.LETTER.get())) inv.setItem(i, ItemStack.EMPTY);
    }

    private static ResidentEntity at(ServerLevel level) {
        return People.find(level, Resident.POSTMASTER, Vec3.atCenterOf(HubLayout.LAND.world(HubPeople.LETTERS)));
    }

    // ---- The party over the pigeonholes ---------------------------------------------------------

    /** A head for everybody who is here and an empty pot for everybody who could still come. Calls out whoever is new. */
    static void stock(ServerLevel level) {
        List<ServerPlayer> party = level.getServer().getPlayerList().getPlayers();
        List<BlockPos> slots = HubPeople.HEADS.stream().map(HubLayout.LAND::world).toList();
        if (!level.isPositionEntityTicking(slots.getFirst())) return;
        ResidentEntity postmaster = at(level);
        if (postmaster != null) {
            for (ServerPlayer player : party) {
                if (KNOWN.isEmpty() || !KNOWN.add(player.getUUID())) continue;
                postmaster.say("joined", player.getGameProfile().getName());
            }
            KNOWN.retainAll(party.stream().map(ServerPlayer::getUUID).toList());
            party.forEach(p -> KNOWN.add(p.getUUID()));
        }
        for (int i = 0; i < slots.size(); i++) {
            BlockPos at = slots.get(i);
            ServerPlayer player = i < party.size() ? party.get(i) : null;
            // A head looks at whoever put it down.
            BlockState want = player == null ? Blocks.FLOWER_POT.defaultBlockState()
                    : Blocks.PLAYER_HEAD.defaultBlockState().setValue(SkullBlock.ROTATION, RotationSegment.convertToSegment(Direction.WEST));
            if (level.getBlockState(at) != want) level.setBlockAndUpdate(at, want);
            if (player == null || !(level.getBlockEntity(at) instanceof SkullBlockEntity head)) continue;
            ResolvableProfile owner = head.getOwnerProfile();
            if (owner == null || !owner.gameProfile().getId().equals(player.getUUID())) {
                head.setOwner(new ResolvableProfile(player.getGameProfile()));
                level.sendBlockUpdated(at, want, want, 2);
            }
        }
    }
}
