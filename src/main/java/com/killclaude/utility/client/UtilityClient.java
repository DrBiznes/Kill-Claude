package com.killclaude.utility.client;

import com.killclaude.utility.freetrial.client.FreeTrialClient;
import com.killclaude.utility.grep.client.GrepClient;
import com.killclaude.utility.honeypot.client.HoneypotClient;
import com.killclaude.utility.launchpad.client.LaunchPadClient;
import com.killclaude.utility.logicbomb.client.LogicBombClient;
import com.killclaude.utility.pushtoprod.client.PushToProdClient;
import com.killclaude.utility.safemode.client.SafeModeClient;
import com.killclaude.utility.stopbutton.client.StopButtonClient;
import com.killclaude.utility.sudo.client.SudoClient;
import com.killclaude.utility.thermalpaste.client.ThermalPasteClient;
import net.neoforged.bus.api.IEventBus;

/** The client hooks of the utility items, one each. */
public final class UtilityClient {
    private UtilityClient() {}

    public static void init(IEventBus modBus) {
        StopButtonClient.init(modBus);
        LogicBombClient.init(modBus);
        HoneypotClient.init(modBus);
        GrepClient.init(modBus);
        ThermalPasteClient.init(modBus);
        LaunchPadClient.init(modBus);
        SafeModeClient.init(modBus);
        PushToProdClient.init(modBus);
        FreeTrialClient.init(modBus);
        SudoClient.init(modBus);
    }
}
