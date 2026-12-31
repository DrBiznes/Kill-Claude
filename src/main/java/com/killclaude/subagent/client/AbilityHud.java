package com.killclaude.subagent.client;

import com.killclaude.KcIds;
import com.killclaude.client.hud.Ui;
import com.killclaude.subagent.SubagentEntity;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.HumanoidArm;
import org.jetbrains.annotations.Nullable;

/**
 * The face of the Subagent that is your equipment, beside the hotbar on the side away from the wool, with the sweep of an item's cooldown
 * over it while F has to wait (docs/SUBAGENTS.md §3). A bright edge says that it is ready.
 */
final class AbilityHud {
    private AbilityHud() {}

    private static final int BOX = 22, GAP = 8, FACE = 2;
    private static final int SWEEP = 0xB0101014;

    private static @Nullable SubagentEntity mine;
    private static int looked = -100;

    static void render(GuiGraphics g) {
        Minecraft game = Minecraft.getInstance();
        if (game.player == null || game.level == null || game.options.hideGui || game.player.isSpectator()) return;
        SubagentEntity pet = mine(game);
        if (pet == null) return;
        // The wool sits where Minecraft draws the off hand, which is left of the hotbar for the right-handed.
        boolean right = game.player.getMainArm() == HumanoidArm.RIGHT;
        int x = g.guiWidth() / 2 + (right ? 91 + GAP : -91 - GAP - BOX), y = g.guiHeight() - BOX;
        float waiting = pet.waiting();
        Ui.panel(g, x, y, BOX, BOX, waiting > 0 ? Ui.PLATE : Ui.HEALTH);
        g.blit(SubagentRenderer.texture(pet.skin()), x + 1, y + 4, 10 * FACE, 7 * FACE, 79, 7, 10, 7, 128, 256);
        if (waiting > 0) g.fill(x + 1, y + 1 + Math.round((BOX - 2) * (1 - waiting)), x + BOX - 1, y + BOX - 1, SWEEP);
        // Its kind, in its colour, over the corner: the face alone is only its skin.
        g.blit(KcIds.id("textures/gui/subagent/" + pet.kind().id() + ".png"), x + BOX - 8, y - 4, 0, 0, 11, 9, 11, 9);
    }

    /** Looked for a few times a second: it is one entity among a room's. */
    private static @Nullable SubagentEntity mine(Minecraft game) {
        if (mine != null && (mine.isRemoved() || mine.level() != game.level || mine.owner() != game.player)) mine = null;
        if (mine == null && Math.abs(game.player.tickCount - looked) >= 5) {
            looked = game.player.tickCount;
            List<SubagentEntity> near = game.level.getEntitiesOfClass(SubagentEntity.class, game.player.getBoundingBox().inflate(32),
                    pet -> pet.owner() == game.player && !(pet instanceof RanchPet));
            mine = near.isEmpty() ? null : near.get(0);
        }
        return mine != null && mine.mode() == SubagentEntity.Mode.FLY ? mine : null;
    }
}
