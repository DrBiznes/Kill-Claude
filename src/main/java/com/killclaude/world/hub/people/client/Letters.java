package com.killclaude.world.hub.people.client;

import com.killclaude.lobby.client.InviteLink;
import com.killclaude.world.Playground;
import com.killclaude.world.hub.people.LetterPayloads;
import com.killclaude.world.hub.people.LetterPayloads.News;
import com.killclaude.world.hub.people.Post;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * The host's side of a letter: opens the world through {@link InviteLink}, shows the address while the letter is in hand and copies it
 * when it is used. State and address are asked for each time and never kept, because both can change.
 */
final class Letters {
    private Letters() {}

    /** In the playground nobody is let in: the letter shows this, after a moment as if somebody had answered. */
    private static final String MADE_UP = "not-a-real-address.example";
    private static final int PRETEND = 60;

    private static int sinceOpen, quiet;
    private static @Nullable InviteLink.State told;

    static void init() {
        LetterPayloads.onOpen = Letters::open;
        Post.onUse = () -> Minecraft.getInstance().execute(Letters::use);
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener((ClientTickEvent.Post event) -> tick());
        bus.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> told = null);
        bus.addListener((ItemTooltipEvent event) -> {
            if (event.getItemStack().is(Post.LETTER.get()) && InviteLink.canHost()) event.getToolTip().add(line().copy().withStyle(ChatFormatting.GRAY));
        });
    }

    private static boolean pretend() {
        return Playground.owns(Minecraft.getInstance().getSingleplayerServer()) && InviteLink.state() == InviteLink.State.CLOSED;
    }

    private static InviteLink.State state() {
        return !pretend() ? InviteLink.state() : sinceOpen < PRETEND ? InviteLink.State.OPENING : InviteLink.State.OPEN;
    }

    private static void open() {
        if (!InviteLink.canHost()) return;
        sinceOpen = quiet = 0;
        told = null;
        if (!pretend()) InviteLink.open();
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !InviteLink.canHost() || !mc.player.getInventory().hasAnyMatching(s -> s.is(Post.LETTER.get()))) return;
        sinceOpen++;
        if (quiet > 0) quiet--;
        InviteLink.State now = state();
        if (now != told) {
            told = now;
            if (now == InviteLink.State.OPEN) PacketDistributor.sendToServer(new LetterPayloads.Report(News.READY));
            if (now == InviteLink.State.FAILED) PacketDistributor.sendToServer(new LetterPayloads.Report(News.FAILED));
        }
        // "Copied!" may stay up until the letter has gone.
        if (quiet == 0 && mc.player.getMainHandItem().is(Post.LETTER.get())) mc.gui.setOverlayMessage(line(), false);
    }

    /** What is on the envelope right now. */
    private static Component line() {
        return switch (state()) {
            case OPEN -> Component.translatable("killclaude.people.letter.address", pretend() ? MADE_UP : InviteLink.address());
            case OPENING -> Component.translatable("killclaude.people.letter.blank");
            default -> Component.translatable("killclaude.people.letter.none");
        };
    }

    private static void use() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!InviteLink.canHost()) {
            mc.gui.setOverlayMessage(Component.translatable("killclaude.people.letter.guest"), false);
            return;
        }
        if (state() != InviteLink.State.OPEN) return;
        // The made-up one would only overwrite what somebody has copied.
        if (!pretend()) InviteLink.copyAddress();
        mc.gui.setOverlayMessage(Component.translatable("killclaude.lobby.invite.copied"), false);
        quiet = 40;
        PacketDistributor.sendToServer(new LetterPayloads.Report(News.COPIED));
    }
}
