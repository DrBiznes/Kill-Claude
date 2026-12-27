package com.killclaude.rooms.hook;

import com.killclaude.layout.Wings;
import com.killclaude.playground.BasicStation;
import com.killclaude.playground.District;
import com.killclaude.playground.PlaygroundStation;
import com.killclaude.playground.StationButton;
import com.killclaude.rooms.content.sandbox.SandboxLayer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/** The Sandbox's hidden Hookshot branches, each from its door or straight at its boss. */
@PlaygroundStation
public final class HookStation extends BasicStation {
    public HookStation() {
        super("hook_branches", "HOOK BRANCHES", District.PLOTS, 26, Blocks.CUT_SANDSTONE);
    }

    @Override
    public List<StationButton> buttons() {
        List<StationButton> out = new ArrayList<>();
        for (Wings.Wing wing : SandboxLayer.HOOKS) {
            String id = wing.id(), boss = wing.boss().getPath(), name = id.equals("garbage_collection") ? "Garbage Coll." : "Pull Request";
            out.add(StationButton.action(id, name, "from the door", player -> HookPlay.fromDoor(id)));
            out.add(StationButton.command(boss, "The " + Character.toUpperCase(boss.charAt(0)) + boss.substring(1), "its boss", "killclaude run boss " + id));
        }
        return out;
    }
}
