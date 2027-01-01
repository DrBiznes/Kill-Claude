package com.killclaude.ranch.sewing;

import com.killclaude.meta.Profiles;
import com.killclaude.playground.StationButton;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.Built;
import com.killclaude.ranch.food.Ingredient;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.subagent.Clothes;
import com.killclaude.subagent.ClothesTier;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.GearSet;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Outfit;
import com.killclaude.subagent.RanchBook;
import com.killclaude.subagent.RanchStation;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.SubagentKind;
import com.killclaude.subagent.SubagentModule;
import com.killclaude.subagent.SubagentSkin;
import com.killclaude.world.hub.OddPlaces;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** The sewing room's buttons on the ranch's board. */
public final class SewingStation {
    private SewingStation() {}

    /** The pets that stand there to show the pieces. */
    private static final List<SubagentEntity> RACK = new ArrayList<>();

    static List<StationButton> buttons() {
        List<StationButton> all = new ArrayList<>();
        all.add(StationButton.action("sew", "The sewing room", "3 pets, and all it takes", player -> {
            RanchStation.fill(player, 3, true);
            Profiles.change(player, Gear.PART, old -> Gear.NONE);
            stock(player);
            OddPlaces.visit(player, "ranch", true, there -> Sewing.open(there, SewingSpot.MACHINE));
        }));
        all.add(StationButton.action("cloth", "Cloth for everything", "crests, dye flowers", player -> {
            stock(player);
            tell(player, "40 cloth and 9 crests of each world, and 20 dye flowers more.");
        }));
        all.add(StationButton.action("step_sew", "Step: sew", "first visit, cloth for one", player -> {
            RanchStation.fill(player, 3, false);
            Profiles.change(player, Gear.PART, old -> Gear.NONE.carved(GearSet.GARDENER, GearSet.SHOP * 2, 0));
            RanchBook.upTo(player, RanchBook.Step.SEW);
            RanchStation.beside(player);
        }));
        all.add(StationButton.action("step_dye", "Step: dye", "first visit, a straw hat on", player -> {
            RanchStation.fill(player, 3, false);
            Profiles.change(player, Gear.PART, old -> Gear.NONE.given(Clothes.STRAW, ClothesTier.PLAIN));
            Herd.dress(player, Profiles.get(player, Herd.PART).all().getFirst().key(), Clothes.STRAW);
            Profiles.change(player, Pantry.PART, pantry -> pantry.plus(Ingredient.DYE_FLOWER, 3));
            RanchBook.upTo(player, RanchBook.Step.DYE);
            RanchStation.beside(player);
        }));
        for (int level = 1; level <= Building.TOP; level++) {
            int to = level;
            all.add(StationButton.action("sewing_" + to, "Sewing room " + to, "at once, for nothing", player -> {
                Profiles.change(player, Built.PART, built -> built.at(Building.SEWING_ROOM, to));
                tell(player, "Your sewing room is at level " + to + " now.");
            }));
        }
        for (GearSet set : GearSet.values()) {
            all.add(StationButton.action("grand_" + set.id(), "All Grand: " + set.title().getString(), "ten pets, F at the dummy", player -> grand(player, set)));
        }
        all.add(StationButton.action("rack", "The clothes rack", "every tier, again: gone", player -> {
            if (!clear()) OddPlaces.visit(player, "ranch", true, SewingStation::rack);
        }));
        return all;
    }

    private static void stock(ServerPlayer player) {
        for (GearSet set : GearSet.values()) Profiles.change(player, Gear.PART, gear -> gear.carved(set, 40, 9));
        Profiles.change(player, Pantry.PART, pantry -> pantry.plus(Ingredient.DYE_FLOWER, 20));
    }

    /** One of each kind, all in this outfit, and the first of them along. */
    private static void grand(ServerPlayer player, GearSet set) {
        RanchStation.fill(player, SubagentKind.values().length, false);
        for (Clothes piece : set.pieces()) {
            Profiles.change(player, Gear.PART, gear -> gear.given(piece, ClothesTier.GRAND));
            for (Herd.One one : Profiles.get(player, Herd.PART).all()) Herd.dress(player, one.key(), piece);
        }
        OddPlaces.visit(player, "ranch", true, there -> {
            Vec3 dummy = HubLayout.LAND.world(HubRanch.DUMMY);
            there.teleportTo(there.serverLevel(), dummy.x + 6, dummy.y, dummy.z, Set.of(), 90, 5);
            RanchBook.did(there, new RanchBook.Do(RanchBook.Action.TAKE, Profiles.get(there, Herd.PART).all().getFirst().key(), ""));
            tell(there, "Take any of the others along to see its ability in this outfit.");
        });
    }

    /** A row for each tier, Plain in front, and the five outfits side by side. */
    private static void rack(ServerPlayer player) {
        clear();
        Vec3 front = HubLayout.LAND.world(HubRanch.MIDDLE);
        for (ClothesTier tier : ClothesTier.values()) row(player, front.add(0, 0, -tier.ordinal() * 1.8), Stream.of(GearSet.values()).map(set -> Outfit.of(set, tier)).toList());
        player.teleportTo(player.serverLevel(), front.x, front.y, front.z + 3.5, Set.of(), 180, 20);
    }

    /** So many side by side, each in one of these, looking south. Gone with the rack. */
    public static void row(ServerPlayer player, Vec3 middle, List<Outfit> outfits) {
        for (int i = 0; i < outfits.size(); i++) {
            SubagentEntity pet = new SubagentEntity(SubagentModule.SUBAGENT.get(), player.serverLevel());
            pet.look(SubagentKind.STORM, SubagentSkin.CLAY);
            pet.wear(outfits.get(i));
            pet.setNoAi(true);
            pet.moveTo(middle.x + (i - (outfits.size() - 1) / 2.0) * 1.8, middle.y, middle.z, 0, 0);
            pet.yBodyRot = pet.yHeadRot = 0;
            player.serverLevel().addFreshEntity(pet);
            RACK.add(pet);
        }
    }

    /** @return whether there was one */
    public static boolean clear() {
        boolean any = RACK.stream().anyMatch(pet -> !pet.isRemoved());
        RACK.forEach(SubagentEntity::discard);
        RACK.clear();
        return any;
    }

    private static void tell(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal(text));
    }
}
