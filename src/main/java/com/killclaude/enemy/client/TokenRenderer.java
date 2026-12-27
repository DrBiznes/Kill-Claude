package com.killclaude.enemy.client;

import com.killclaude.KcIds;
import com.killclaude.enemy.TokenEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * A Token is a letter block, and each one shows one of five letters. The letter follows from the entity id,
 * so it stays the same for a Token's whole life. Every texture has its own glowmask beside it.
 */
public class TokenRenderer extends KcEnemyRenderer<TokenEntity> {
    private static final ResourceLocation[] LETTERS = {
            letter("token"), letter("token_e"), letter("token_and"), letter("token_what"), letter("token_bang")};

    public TokenRenderer(EntityRendererProvider.Context context) {
        super(context, KcIds.TOKEN, 0.3f);
    }

    @Override
    public ResourceLocation getTextureLocation(TokenEntity token) {
        return LETTERS[Math.floorMod(token.getId(), LETTERS.length)];
    }

    private static ResourceLocation letter(String name) {
        return KcIds.TOKEN.withPath("textures/entity/" + name + ".png");
    }
}
