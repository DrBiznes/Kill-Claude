package com.killclaude.playground.stations;

import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** Moving platforms, in the yard to the east. */
@PlaygroundStation
public final class PlatformsStation extends BasicStation {
    public PlatformsStation() {
        super("platforms", "PLATFORMS", District.PLATFORMS, 10, Blocks.ORANGE_CONCRETE);
    }

    @Override
    public List<StationButton> buttons() {
        return List.of(
                StationButton.command("shuttle", "Shuttle", "back + forth", "killclaude playground platform shuttle"),
                StationButton.command("lift", "Lift", "up + down", "killclaude playground platform lift"),
                StationButton.command("turntable", "Turntable", "rotates", "killclaude playground platform turntable"),
                StationButton.command("cargo", "Cargo", "3 on shuttle", "killclaude playground platform cargo"),
                StationButton.command("tokens", "Tokens", "3 on shuttle", "killclaude playground platform tokens"),
                StationButton.command("float", "Float test", "crate + iron", "killclaude playground platform float"),
                StationButton.command("stop", "Stop", "platforms", "killclaude playground platform stop"));
    }
}
