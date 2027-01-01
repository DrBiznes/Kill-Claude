package com.killclaude.ranch.sewing.client;

import com.killclaude.client.hubscreen.HubScreen;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.Built;
import com.killclaude.ranch.sewing.Sewing;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.ClothesTier;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.GearSet;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Outfit;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.RanchBook;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** The right side of the sewing room's screen, for one of the four things that stand there. */
abstract class SewingPage {
    protected static final int GOLD = 0xFFF2B632, SHADE = 0xB0000000 | Ui.SLATE & 0xFFFFFF;
    private static final Map<GearSet, ItemStack> CLOTH = new EnumMap<>(Map.of(GearSet.GARDENER, new ItemStack(Items.GREEN_WOOL), GearSet.SANDCASTLE, new ItemStack(Items.YELLOW_WOOL),
            GearSet.DEPUTY, new ItemStack(Items.BROWN_WOOL), GearSet.SNOWBOUND, new ItemStack(Items.LIGHT_BLUE_WOOL), GearSet.SCRIBE, new ItemStack(Items.PURPLE_WOOL)));
    private static final Map<GearSet, ItemStack> FIND = new EnumMap<>(Map.of(GearSet.GARDENER, new ItemStack(Items.PINK_PETALS), GearSet.SANDCASTLE, new ItemStack(Items.PRISMARINE_SHARD),
            GearSet.DEPUTY, new ItemStack(Items.RAW_IRON), GearSet.SNOWBOUND, new ItemStack(Items.AMETHYST_SHARD), GearSet.SCRIBE, new ItemStack(Items.GLOWSTONE_DUST)));
    private static final ItemStack CREST = new ItemStack(Items.GOLD_NUGGET);
    private static final int CHIP_GAP = 2, CHIP_HIGH = 22;

    /** The world whose outfit shows, and whose cloth a plain hat or scarf is sewn from. */
    static GearSet world = GearSet.GARDENER;

    protected final SewingScreen screen;
    protected final Font font = Minecraft.getInstance().font;

    SewingPage(SewingScreen screen) {
        this.screen = screen;
    }

    abstract Component line();

    /** For what the mouse is on, it calls {@link SewingScreen#says}, {@code tooltip} and {@code tryOn}. */
    abstract void draw(GuiGraphics g, int mouseX, int mouseY);

    /** @return whether something was clicked, which then makes the sound */
    abstract boolean click(int mouseX, int mouseY);

    // ---- What the player has ---------------------------------------------------------------------------------

    static Gear gear() {
        return MyProfile.get(Gear.PART);
    }

    static int room() {
        return MyProfile.get(Built.PART).level(Building.SEWING_ROOM);
    }

    static boolean owns(Clothes piece) {
        return Ranch.owns(MyProfile.get(Herd.PART), gear(), piece);
    }

    /** How well theirs is sewn; Plain while they have none. */
    static ClothesTier tier(Clothes piece) {
        ClothesTier tier = gear().tier(piece);
        return tier == null ? ClothesTier.PLAIN : tier;
    }

    protected final boolean worn(Clothes piece) {
        Herd.One one = screen.one();
        return one != null && one.outfit().piece(piece.slot()) == piece;
    }

    protected final void wear(Clothes piece) {
        Herd.One one = screen.one();
        if (one != null) PacketDistributor.sendToServer(new RanchBook.Do(RanchBook.Action.WEAR, one.key(), piece.id()));
    }

    protected final void sew(Clothes piece, ClothesTier to) {
        PacketDistributor.sendToServer(Sewing.Do.sew(screen.key(), piece, to, piece.set() == null ? world : null));
    }

    /** The pet with this piece on it, in the colour it has there, or in the one given. */
    protected final void tryOn(Clothes piece, ClothesTier tier) {
        tryOn(piece, tier, gear().dye(screen.key(), piece.slot()));
    }

    protected final void tryOn(Clothes piece, ClothesTier tier, @Nullable DyeColor dye) {
        screen.tryOn(shown -> shown.with(piece.slot(), piece, tier, dye));
    }

    protected final @Nullable Outfit wears() {
        Herd.One one = screen.one();
        return one == null ? null : gear().outfit(one);
    }

    // ---- Parts -----------------------------------------------------------------------------------------------

    protected final int left() {
        return screen.side();
    }

    protected final int right() {
        return screen.sideEnd();
    }

    protected final int top() {
        return screen.pageTop();
    }

    protected static boolean in(int mouseX, int mouseY, int ax, int ay, int wide, int tall) {
        return HubScreen.in(mouseX, mouseY, ax, ay, wide, tall);
    }

    /** What the rancher says to it. */
    static Component says(String what) {
        return Component.translatable("killclaude.sewing.says." + what);
    }

    protected static void cell(GuiGraphics g, int x, int y, int wide, int tall, int fill, int edge) {
        g.fill(x + 1, y + 1, x + wide - 1, y + tall - 1, fill);
        Ui.edge(g, x, y, wide, tall, edge);
    }

    protected final void small(GuiGraphics g, Component text, int x, int y, int wide, int colour, boolean centred) {
        Ui.fitted(g, font, Fonts.small(text), x, y, wide, 1, colour, centred);
    }

    /** An item half as big, for a price. */
    private static void sign(GuiGraphics g, ItemStack stack, int x, int y) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(0.5f, 0.5f, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
    }

    /** So much cloth of that world, of its wild find and so many crests, side by side, green for what is there. A number of none is left out. */
    protected final void price(GuiGraphics g, GearSet of, int cloth, int finds, int crests, int x, int y) {
        if (cloth > 0) {
            price(g, CLOTH.get(of), cloth, gear().scraps(of) >= cloth, x, y);
            x += 21;
        }
        if (finds > 0) {
            price(g, FIND.get(of), finds, gear().finds(of) >= finds, x, y);
            x += 21;
        }
        if (crests > 0) price(g, CREST, crests, gear().crests(of) >= crests, x, y);
    }

    private void price(GuiGraphics g, ItemStack what, int n, boolean there, int x, int y) {
        sign(g, what, x, y);
        small(g, Component.literal("" + n), x + 9, y + 1, 11, there ? Ui.HEALTH : Ui.CLAY_LIGHT, false);
    }

    /** What something costs, in words, for a tooltip. */
    protected static List<Component> cost(GearSet of, int cloth, int finds, int crests) {
        List<Component> rows = new ArrayList<>();
        if (cloth > 0) rows.add(cost(cloth, of.scrap(), gear().scraps(of)));
        if (finds > 0) rows.add(cost(finds, of.find(), gear().finds(of)));
        if (crests > 0) rows.add(cost(crests, of.crest(), gear().crests(of)));
        return rows;
    }

    private static Component cost(int n, Component of, int have) {
        return Component.translatable("killclaude.sewing.cost", n, of, have).withStyle(s -> s.withColor((have >= n ? Ui.HEALTH : Ui.CLAY_LIGHT) & 0xFFFFFF));
    }

    protected static Component gray(Component text) {
        return text.copy().withStyle(s -> s.withColor(Ui.OAT_DARK & 0xFFFFFF));
    }

    private int chipWide() {
        return (right() - left() - 4 * CHIP_GAP) / 5;
    }

    /** The five worlds, each with the cloth and the crests there are of it. One is picked. @return where the page goes on below */
    protected final int worlds(GuiGraphics g, int mouseX, int mouseY, String says) {
        int wide = chipWide();
        for (GearSet set : GearSet.values()) {
            int cx = left() + set.ordinal() * (wide + CHIP_GAP), cy = top();
            boolean on = set == world, over = in(mouseX, mouseY, cx, cy, wide, CHIP_HIGH);
            cell(g, cx, cy, wide, CHIP_HIGH, on ? Ui.SLATE_2 : Ui.SLATE, on ? Ui.IVORY : over ? Ui.CLAY : Ui.SLATE_3);
            small(g, Component.translatable("killclaude.gear.world." + set.world()), cx + wide / 2, cy + 3, wide - 4, on ? Ui.IVORY : Ui.OAT_DARK, true);
            int cloth = gear().scraps(set), finds = gear().finds(set), crests = gear().crests(set), third = (wide - 4) / 3;
            count(g, CLOTH.get(set), cloth, cx + 2, cy + 12, third, Ui.IVORY);
            count(g, FIND.get(set), finds, cx + 2 + third, cy + 12, third, Ui.HEALTH);
            count(g, CREST, crests, cx + 2 + 2 * third, cy + 12, third, GOLD);
            if (!over) continue;
            screen.tooltip(List.of(Component.translatable("killclaude.sewing.have", cloth, set.scrap()), Component.translatable("killclaude.sewing.have", finds, set.find()),
                    Component.translatable("killclaude.sewing.have", crests, set.crest())));
            screen.says(says(says));
        }
        return top() + CHIP_HIGH + 4;
    }

    /** One of the three piles on a world's chip. */
    private void count(GuiGraphics g, ItemStack what, int n, int x, int y, int wide, int colour) {
        sign(g, what, x, y);
        small(g, Component.literal("" + n), x + 8, y + 1, wide - 8, n > 0 ? colour : Ui.PLATE, false);
    }

    protected final boolean clickWorlds(int mouseX, int mouseY) {
        for (GearSet set : GearSet.values()) {
            if (!in(mouseX, mouseY, left() + set.ordinal() * (chipWide() + CHIP_GAP), top(), chipWide(), CHIP_HIGH)) continue;
            world = set;
            return true;
        }
        return false;
    }
}
