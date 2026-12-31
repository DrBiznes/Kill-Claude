package com.killclaude.subagent.client;

import com.killclaude.KcIds;
import com.killclaude.subagent.SubagentSkin;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/** The texture of one shape for each skin (textures/entity/subagent/&lt;shape&gt;/, made by {@code art/scripts/subagents.py}). */
final class ShapeSkins {
    private final Map<SubagentSkin, ResourceLocation> textures = new EnumMap<>(SubagentSkin.class);

    ShapeSkins(String shape) {
        for (SubagentSkin skin : SubagentSkin.values()) textures.put(skin, KcIds.id("textures/entity/subagent/" + shape + "/" + skin.id() + ".png"));
    }

    ResourceLocation of(SubagentSkin skin) {
        return textures.get(skin);
    }
}
