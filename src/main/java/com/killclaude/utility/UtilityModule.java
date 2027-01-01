package com.killclaude.utility;

import com.killclaude.KillClaude;
import com.killclaude.director.LootRolls;
import com.killclaude.items.Tier;
import com.killclaude.utility.freetrial.FreeTrialItem;
import com.killclaude.utility.grep.GrepItem;
import com.killclaude.utility.honeypot.HoneypotItem;
import com.killclaude.utility.launchpad.LaunchPadItem;
import com.killclaude.utility.logicbomb.LogicBombItem;
import com.killclaude.utility.pushtoprod.PushToProdItem;
import com.killclaude.utility.safemode.SafeModeItem;
import com.killclaude.utility.stopbutton.StopButtonItem;
import com.killclaude.utility.sudo.SudoItem;
import com.killclaude.utility.thermalpaste.ThermalPasteItem;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The ten utility items (docs/UTILITIES.md): their registry and what a supply chest can roll. */
public final class UtilityModule {
    private UtilityModule() {}

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);
    private static final List<DeferredItem<? extends UtilityItem>> ALL = new ArrayList<>();

    public static final DeferredItem<StopButtonItem> STOP_BUTTON = utility("stop_button", StopButtonItem::new, Tier.COMMON, 40);
    public static final DeferredItem<LogicBombItem> LOGIC_BOMB = utility("logic_bomb", LogicBombItem::new, Tier.COMMON, 30);
    public static final DeferredItem<HoneypotItem> HONEYPOT = utility("honeypot", HoneypotItem::new, Tier.COMMON, 30);
    public static final DeferredItem<GrepItem> GREP = utility("grep", GrepItem::new, Tier.COMMON, 25);
    public static final DeferredItem<ThermalPasteItem> THERMAL_PASTE = utility("thermal_paste", ThermalPasteItem::new, Tier.UNCOMMON, 30);
    public static final DeferredItem<LaunchPadItem> LAUNCH_PAD = utility("launch_pad", LaunchPadItem::new, Tier.UNCOMMON, 30);
    public static final DeferredItem<SafeModeItem> SAFE_MODE = utility("safe_mode", SafeModeItem::new, Tier.UNCOMMON, 30);
    public static final DeferredItem<PushToProdItem> PUSH_TO_PROD = utility("push_to_prod", PushToProdItem::new, Tier.RARE, 30);
    public static final DeferredItem<FreeTrialItem> FREE_TRIAL = utility("free_trial", FreeTrialItem::new, Tier.RARE, 30);
    public static final DeferredItem<SudoItem> SUDO = utility("sudo", SudoItem::new, Tier.LEGENDARY, 30);

    /** How many of one fit in a slot: the rarer, the fewer. */
    public static int stackOf(Tier tier) {
        return switch (tier) {
            case COMMON -> 5;
            case UNCOMMON -> 4;
            case RARE -> 3;
            case LEGENDARY -> 2;
        };
    }

    /** @param weight against the others of its tier */
    private static <T extends UtilityItem> DeferredItem<T> utility(String id, Function<Item.Properties, T> make, Tier tier, double weight) {
        DeferredItem<T> item = ITEMS.register(id, () -> make.apply(new Item.Properties().stacksTo(stackOf(tier)).rarity(tier.rarity())));
        ALL.add(item);
        LootRolls.register(new LootRolls.Entry("utility/" + id, LootRolls.Kind.UTILITY, LootRolls.MIN_GRADE, LootRolls.MAX_GRADE, weight, EnumSet.allOf(LootRolls.Source.class),
                (player, random) -> new ItemStack(item.get()), false, tier, player -> true, Set.of()));
        return item;
    }

    public static void init(IEventBus modBus) {
        ITEMS.register(modBus);
        StopButtonItem.init(modBus);
        LogicBombItem.init(modBus);
        HoneypotItem.init(modBus);
        GrepItem.init(modBus);
        ThermalPasteItem.init(modBus);
        LaunchPadItem.init(modBus);
        SafeModeItem.init(modBus);
        PushToProdItem.init(modBus);
        FreeTrialItem.init(modBus);
        SudoItem.init(modBus);
    }

    /** All of them, commonest first. */
    public static List<Item> all() {
        return ALL.stream().<Item>map(DeferredItem::get).toList();
    }
}
