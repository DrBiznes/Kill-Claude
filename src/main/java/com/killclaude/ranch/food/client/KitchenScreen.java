package com.killclaude.ranch.food.client;

import com.killclaude.KcIds;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.client.hubscreen.HubScreen;
import com.killclaude.client.hubscreen.Parts;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.Built;
import com.killclaude.ranch.food.Dish;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Kitchen;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.ranch.food.Perk;
import com.killclaude.ranch.food.Plate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * The kitchen (docs/HUD_AND_UI.md §2m): recipes on the left, the picked one with what it needs and what is in the pantry in the middle, and on
 * the right who it is for, the button, what waits for the next run, and what a friend would cook. Built like the rancher's book.
 */
public final class KitchenScreen extends HubScreen {
    private static final ResourceLocation SKIN = KcIds.id("textures/entity/claude/rancher.png");
    private static final int LEFT = 126, MIDDLE = 106, RIGHT = 144, ROW = 14, HEAD = 11, STAGE = 96, SMALL = 14;

    /** What friends offer, as the server last said. */
    static List<Kitchen.Offer> offers = List.of();

    /** Whom one can cook for, oneself first. */
    private record Guest(@Nullable UUID id, Component name) {}

    private Dish picked = Dish.LOAF;
    /** Which page of recipes is up: the home ones, or those made with wild food. */
    private boolean wild;
    private final List<Perk> picks = new ArrayList<>();
    private int guest;
    private boolean still;

    KitchenScreen() {
        super(Component.translatable("killclaude.ranch.building.kitchen"));
        // What can be cooked right now comes up first.
        for (Dish dish : Dish.values()) {
            if (level() < dish.kitchen() || !pantry().affords(dish) || pantry().waiting(dish.treat()).isPresent()) continue;
            picked = dish;
            wild = dish.wild();
            break;
        }
    }

    /** The recipes of the page that is up, meals first. */
    private List<Dish> listed() {
        return Stream.of(Dish.values()).filter(dish -> dish.wild() == wild).toList();
    }

    /** For the robot: that dish, with these picks, as if the mouse were nowhere. */
    public void show(Dish dish, List<Perk> with) {
        picked = dish;
        wild = dish.wild();
        picks.clear();
        picks.addAll(with);
        still = true;
    }

    /** For the robot: a click on the big button. */
    public void cook() {
        clicked(rightX() + 4, cookY() + 4);
    }

    private static Pantry pantry() {
        return MyProfile.get(Pantry.PART);
    }

    /** The player's own kitchen's, wherever they are. */
    private static int level() {
        return MyProfile.get(Built.PART).level(Building.KITCHEN);
    }

    private static Component says(String what, Object... with) {
        return Component.translatable("killclaude.ranch.kitchen.says." + what, with);
    }

    private void voice(Component what) {
        about(Fonts.voice(what));
    }

    private List<Guest> guests() {
        List<Guest> out = new ArrayList<>(List.of(new Guest(null, Component.translatable("killclaude.ranch.kitchen.me"))));
        if (minecraft.getConnection() == null) return out;
        minecraft.getConnection().getOnlinePlayers().stream().map(PlayerInfo::getProfile).filter(one -> !one.getId().equals(minecraft.player.getUUID()))
                .sorted(Comparator.comparing(one -> one.getName())).forEach(one -> out.add(new Guest(one.getId(), Component.literal(one.getName()))));
        return out;
    }

    private Guest guest() {
        List<Guest> all = guests();
        // Somebody may have left.
        if (guest >= all.size()) guest = 0;
        return all.get(guest);
    }

    private boolean enough() {
        return guest().id() == null ? pantry().clear(picked.treat()).affords(picked) : pantry().affords(picked);
    }

    private boolean ready() {
        return level() >= picked.kitchen() && enough() && picks.size() == picked.picks();
    }

    // ---- The frame ----------------------------------------------------------------------------------------

    @Override
    protected ResourceLocation face() {
        return SKIN;
    }

    @Override
    protected Component line() {
        Pantry pantry = pantry();
        boolean any = Dish.meals().stream().anyMatch(dish -> level() >= dish.kitchen() && pantry.affords(dish));
        return Fonts.voice(says(!offers.isEmpty() ? "offer" : pantry.meal().isPresent() && pantry.treat().isPresent() ? "ready" : any ? "idle" : "empty"));
    }

    @Override
    protected boolean here() {
        return Kitchen.at(minecraft.player);
    }

    private int leftX() {
        return x + PAD;
    }

    private int middleX() {
        return leftX() + LEFT + GAP + 2;
    }

    private int rightX() {
        return x + WIDE - PAD - RIGHT;
    }

    private int rowY(Dish dish) {
        return bodyY() + HEAD + listed().indexOf(dish) * ROW + (dish.treat() ? HEAD + 3 : 0);
    }

    private static final int TAB = 40;

    private int tabX(boolean of) {
        return leftX() + LEFT - (of ? TAB : 2 * TAB + 2);
    }

    private int forY() {
        return bodyY() + 42;
    }

    private int cookY() {
        return forY() + 17;
    }

    private int tableY() {
        return cookY() + 24;
    }

    private int waitY(boolean forPet) {
        return tableY() + 10 + (forPet ? 20 : 0);
    }

    private int offerY() {
        return tableY() + 53;
    }

    private int perkX(Perk perk) {
        return rightX() + (perk.ordinal() % 2) * (RIGHT / 2 + 1);
    }

    private int perkY(Perk perk) {
        return bodyY() + 11 + perk.ordinal() / 2 * 15;
    }

    // ---- Drawing --------------------------------------------------------------------------------------------

    @Override
    protected void draw(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (still) mouseX = mouseY = -1;
        recipes(g, mouseX, mouseY);
        dish(g, mouseX, mouseY);
        order(g, mouseX, mouseY);
        table(g, mouseX, mouseY);
        offer(g, mouseX, mouseY);
    }

    private void recipes(GuiGraphics g, int mouseX, int mouseY) {
        Parts.heading(g, font, Component.translatable("killclaude.ranch.kitchen.meals"), leftX(), bodyY() + 1);
        if (!wild) Parts.heading(g, font, Component.translatable("killclaude.ranch.kitchen.treats"), leftX(), rowY(Dish.treats().getFirst()) - HEAD + 1);
        for (boolean of : new boolean[] {false, true}) {
            boolean over = in(mouseX, mouseY, tabX(of), bodyY(), TAB, HEAD - 1);
            Parts.press(g, font, Component.translatable(of ? "killclaude.ranch.kitchen.tab.wild" : "killclaude.ranch.kitchen.tab.home"), tabX(of), bodyY(), TAB, HEAD - 1, wild == of, over, wild == of ? Ui.IVORY : Ui.OAT_DARK);
            if (over) voice(says(of ? "wild" : "home"));
        }
        for (Dish dish : listed()) {
            int ry = rowY(dish);
            boolean mine = level() >= dish.kitchen(), can = mine && pantry().affords(dish), over = in(mouseX, mouseY, leftX(), ry, LEFT, ROW - 1);
            g.fill(leftX() + 1, ry + 1, leftX() + LEFT - 1, ry + ROW - 2, dish == picked ? Ui.SLATE_2 : Ui.SLATE);
            Ui.edge(g, leftX(), ry, LEFT, ROW - 1, dish == picked ? Ui.IVORY : over ? Ui.CLAY : Ui.SLATE_2);
            icon(g, dish, leftX() + 3, ry + 1, 11, !mine);
            Ui.fitted(g, font, Fonts.small(dish.title()), leftX() + 18, ry + 3, LEFT - 18 - (mine ? 12 : 40), 1, !mine ? Ui.PLATE : can ? Ui.IVORY : Ui.OAT_DARK, false);
            if (!mine) Ui.fitted(g, font, Fonts.small(Component.translatable("killclaude.ranch.kitchen.locked", dish.kitchen())), leftX() + LEFT - 21, ry + 3, 38, 1, Ui.PLATE, true);
            else if (can) Ui.star(g, leftX() + LEFT - 10, ry + 3, 3, Ui.HEALTH);
            if (!over) continue;
            voice(!mine ? says("locked", dish.kitchen()) : can ? says("can") : says("poor"));
            tip(List.of(dish.title(), gray(dish.gives())));
        }
    }

    private void dish(GuiGraphics g, int mouseX, int mouseY) {
        int mx = middleX(), my = bodyY();
        Parts.stage(g, font, mx, my, MIDDLE, STAGE, false);
        Parts.item(g, mx, my, MIDDLE, STAGE, new ItemStack(picked.icon()), level() < picked.kitchen());
        Parts.captions(g, font, mx, my, MIDDLE, STAGE, picked.title(), Ui.IVORY, picked.treat() ? Component.translatable("killclaude.ranch.kitchen.for.pet") : picked.gives());
        int ny = my + STAGE + 4;
        Parts.heading(g, font, Component.translatable("killclaude.ranch.kitchen.needs"), mx, ny);
        int i = 0;
        for (Map.Entry<Ingredient, Integer> need : picked.needs().entrySet()) {
            int nx = mx + i++ * 26, has = pantry().count(need.getKey());
            g.renderItem(new ItemStack(need.getKey().icon()), nx, ny + 8);
            Ui.fitted(g, font, Fonts.small(has + "/" + need.getValue()), nx + 12, ny + 25, 24, 1, has >= need.getValue() ? Ui.HEALTH : Ui.CLAY, true);
            if (!in(mouseX, mouseY, nx, ny + 8, 24, 24)) continue;
            tip(List.of(need.getKey().title()));
            voice(says(has >= need.getValue() ? "have" : "need." + need.getKey().id()));
        }
        int py = ny + 38;
        Parts.heading(g, font, Component.translatable("killclaude.ranch.book.pantry"), mx, py);
        // What the page's recipes are made of: the garden's, or what the wild gave.
        List<Ingredient> shown = Stream.of(Ingredient.values()).filter(one -> one.wild() == wild).toList();
        for (int at = 0; at < shown.size(); at++) {
            Ingredient one = shown.get(at);
            int ix = mx + at * 21, n = pantry().count(one);
            ItemStack stack = new ItemStack(one.icon());
            g.renderItem(stack, ix, py + 8);
            g.renderItemDecorations(font, stack, ix, py + 8, "" + n);
            if (!in(mouseX, mouseY, ix, py + 8, 18, 17)) continue;
            tip(List.of(one.title()));
            voice(says("need." + one.id()));
        }
    }

    private void order(GuiGraphics g, int mouseX, int mouseY) {
        int rx = rightX();
        if (picked.picks() > 0) {
            Parts.heading(g, font, Component.translatable("killclaude.ranch.kitchen.pick", picked.picks()), rx, bodyY() + 1);
            for (Perk perk : Perk.forFeast()) {
                boolean on = picks.contains(perk), over = in(mouseX, mouseY, perkX(perk), perkY(perk), RIGHT / 2 - 1, SMALL);
                Parts.press(g, font, perk.word(), perkX(perk), perkY(perk), RIGHT / 2 - 1, SMALL, on, over, on ? Ui.IVORY : Ui.OAT_DARK);
                if (over) voice(perk.title());
            }
        } else {
            Parts.heading(g, font, Component.translatable("killclaude.ranch.kitchen.gives"), rx, bodyY() + 1);
            Parts.text(g, font, picked.gives(), rx, bodyY() + 11, RIGHT, 1, Ui.IVORY);
            Parts.text(g, font, Component.translatable(picked.treat() ? "killclaude.ranch.kitchen.lasts.treat" : "killclaude.ranch.kitchen.lasts"), rx, bodyY() + 22, RIGHT, 2, Ui.OAT_DARK);
        }
        Guest guest = guest();
        boolean more = guests().size() > 1, over = in(mouseX, mouseY, rx, forY(), RIGHT, SMALL);
        Parts.press(g, font, Component.translatable("killclaude.ranch.kitchen.for", guest.name()), rx, forY(), RIGHT, SMALL, false, over && more, more ? Ui.IVORY : Ui.OAT_DARK);
        if (more) for (int side = 0; side < 2; side++) g.drawString(font, side == 0 ? "<" : ">", side == 0 ? rx + 5 : rx + RIGHT - 9, forY() + 3, Ui.CLAY_LIGHT, false);
        if (over) voice(says(more ? "for" : "alone"));
        boolean can = ready(), cook = in(mouseX, mouseY, rx, cookY(), RIGHT, 18);
        Component label = level() < picked.kitchen() ? Component.translatable("killclaude.ranch.kitchen.locked.long", picked.kitchen())
                : !enough() ? Component.translatable("killclaude.ranch.kitchen.short") : picks.size() < picked.picks() ? Component.translatable("killclaude.ranch.kitchen.pick", picked.picks())
                : guest.id() == null ? Component.translatable("killclaude.ranch.kitchen.cook") : Component.translatable("killclaude.ranch.kitchen.cook.for", guest.name());
        Parts.press(g, font, label, rx, cookY(), RIGHT, 18, false, cook && can, can ? Ui.HEALTH : Ui.PLATE);
        if (can) Ui.edge(g, rx, cookY(), RIGHT, 18, cook ? Ui.CLAY : Ui.HEALTH);
        if (cook) voice(says(level() < picked.kitchen() ? "level" : !enough() ? "poor" : picks.size() < picked.picks() ? "pick" : guest.id() != null ? "give" : pantry().waiting(picked.treat()).isPresent() ? "swap" : "cook"));
    }

    /** What waits for the next run. */
    private void table(GuiGraphics g, int mouseX, int mouseY) {
        int rx = rightX();
        Parts.heading(g, font, Component.translatable("killclaude.ranch.kitchen.table"), rx, tableY());
        for (boolean forPet : new boolean[] {false, true}) {
            int ty = waitY(forPet);
            Plate plate = pantry().waiting(forPet).orElse(null);
            Dish dish = plate == null ? null : plate.isA();
            Ui.edge(g, rx, ty, RIGHT, 19, dish == null ? Ui.SLATE_2 : Ui.SLATE_3);
            if (dish == null) {
                Ui.fitted(g, font, Fonts.small(Component.translatable(forPet ? "killclaude.ranch.kitchen.none.treat" : "killclaude.ranch.kitchen.none")), rx + 6, ty + 6, RIGHT - 12, 1, Ui.PLATE, false);
                continue;
            }
            icon(g, dish, rx + 2, ty + 2, 15, false);
            Ui.fitted(g, font, Fonts.small(plate.title()), rx + 21, ty + 2, RIGHT - 42, 1, Ui.IVORY, false);
            Ui.fitted(g, font, Fonts.small(plate.brief()), rx + 21, ty + 10, RIGHT - 42, 1, Ui.OAT_DARK, false);
            boolean over = in(mouseX, mouseY, clearX(), ty + 3, 13, 13);
            Parts.press(g, font, Component.literal("x"), clearX(), ty + 3, 13, 13, false, over, Ui.OAT);
            if (over) voice(says("clear"));
            else if (in(mouseX, mouseY, rx, ty, RIGHT, 19)) {
                voice(says(forPet ? "waits.treat" : "waits"));
                tip(List.of(plate.title(), gray(plate.gives())));
            }
        }
    }

    private int clearX() {
        return rightX() + RIGHT - 16;
    }

    private void offer(GuiGraphics g, int mouseX, int mouseY) {
        if (offers.isEmpty()) return;
        Kitchen.Offer offer = offers.getFirst();
        int rx = rightX(), oy = offerY(), half = RIGHT / 2 - 4;
        g.fill(rx + 1, oy + 1, rx + RIGHT - 1, oy + 28, Ui.SLATE_2);
        Ui.edge(g, rx, oy, RIGHT, 29, 0xFFF2B632);
        Ui.fitted(g, font, Fonts.small(Component.translatable("killclaude.ranch.kitchen.from", offer.name(), offer.plate().title())), rx + 4, oy + 4, RIGHT - 8, 1, Ui.IVORY, false);
        for (boolean take : new boolean[] {true, false}) {
            boolean over = in(mouseX, mouseY, offerX(take), oy + 14, half, 12);
            Parts.press(g, font, Component.translatable(take ? "killclaude.ranch.kitchen.take" : "killclaude.ranch.kitchen.keep"), offerX(take), oy + 14, half, 12, false, over, take ? Ui.HEALTH : Ui.OAT);
            if (over) voice(says(take ? "take" : "keep"));
        }
        if (in(mouseX, mouseY, rx, oy, RIGHT, 13)) tip(List.of(offer.plate().title(), gray(offer.plate().gives())));
    }

    private int offerX(boolean take) {
        return rightX() + (take ? 3 : RIGHT / 2 + 1);
    }

    /** The dish as an item, in a square of any size. */
    private static void icon(GuiGraphics g, Dish dish, int ix, int iy, int side, boolean gray) {
        g.pose().pushPose();
        g.pose().translate(ix, iy, 0);
        g.pose().scale(side / 16f, side / 16f, 1);
        if (gray) g.setColor(0.3f, 0.3f, 0.3f, 1);
        g.renderItem(new ItemStack(dish.icon()), 0, 0);
        g.flush();
        g.setColor(1, 1, 1, 1);
        g.pose().popPose();
    }

    private static Component gray(Component text) {
        return text.copy().withStyle(s -> s.withColor(Ui.OAT_DARK & 0xFFFFFF));
    }

    // ---- Clicks ---------------------------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && clicked((int) mouseX, (int) mouseY)) {
            click();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean clicked(int mouseX, int mouseY) {
        for (boolean of : new boolean[] {false, true}) {
            if (!in(mouseX, mouseY, tabX(of), bodyY(), TAB, HEAD - 1)) continue;
            if (wild != of) {
                wild = of;
                picked = listed().getFirst();
                picks.clear();
            }
            return true;
        }
        for (Dish dish : listed()) {
            if (!in(mouseX, mouseY, leftX(), rowY(dish), LEFT, ROW - 1)) continue;
            if (dish != picked) picks.clear();
            picked = dish;
            return true;
        }
        if (picked.picks() > 0) for (Perk perk : Perk.forFeast()) {
            if (!in(mouseX, mouseY, perkX(perk), perkY(perk), RIGHT / 2 - 1, SMALL)) continue;
            if (!picks.remove(perk)) {
                // One more than it can have: the first one makes room.
                if (picks.size() >= picked.picks()) picks.removeFirst();
                picks.add(perk);
            }
            return true;
        }
        if (in(mouseX, mouseY, rightX(), forY(), RIGHT, SMALL) && guests().size() > 1) {
            guest = Math.floorMod(guest + (mouseX < rightX() + RIGHT / 2 ? -1 : 1), guests().size());
            return true;
        }
        if (in(mouseX, mouseY, rightX(), cookY(), RIGHT, 18) && ready()) {
            send(Kitchen.Action.COOK, picked, picks.stream().map(Perk::id).toList(), guest().id());
            return true;
        }
        for (boolean forPet : new boolean[] {false, true}) {
            Dish waits = pantry().waiting(forPet).map(Plate::isA).orElse(null);
            if (waits == null || !in(mouseX, mouseY, clearX(), waitY(forPet) + 3, 13, 13)) continue;
            send(Kitchen.Action.CLEAR, waits, List.of(), null);
            return true;
        }
        if (!offers.isEmpty()) for (boolean take : new boolean[] {true, false}) {
            Kitchen.Offer offer = offers.getFirst();
            if (!in(mouseX, mouseY, offerX(take), offerY() + 14, RIGHT / 2 - 4, 12) || offer.plate().isA() == null) continue;
            send(take ? Kitchen.Action.TAKE : Kitchen.Action.DECLINE, offer.plate().isA(), List.of(), offer.from());
            return true;
        }
        return false;
    }

    private static void send(Kitchen.Action action, Dish dish, List<String> with, @Nullable UUID who) {
        PacketDistributor.sendToServer(new Kitchen.Do(action, dish.id(), List.copyOf(with), Optional.ofNullable(who)));
    }
}
