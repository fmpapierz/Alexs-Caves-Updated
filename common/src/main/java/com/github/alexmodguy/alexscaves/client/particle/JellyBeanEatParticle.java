package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.item.BiomeTreatItem;
import com.github.alexmodguy.alexscaves.server.item.JellyBeanItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.BreakingItemParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.world.item.ItemStack;

public class JellyBeanEatParticle extends BreakingItemParticle {

    protected JellyBeanEatParticle(ClientLevel clientLevel, double x, double y, double z, double xd, double yd, double zd, ItemStack stack, TextureAtlasSprite sprite) {
        super(clientLevel, x, y, z, sprite);
        this.xd *= (double)0.1F;
        this.yd *= (double)0.1F;
        this.zd *= (double)0.1F;
        this.xd += xd;
        this.yd += yd;
        this.zd += zd;
        // The original asked Minecraft#getItemColors().getColor(stack, 0) for tint layer 0. ItemColors is gone
        // in 26.2 and its replacement is not readable from here: item tints became data-driven, resolved into
        // ItemStackRenderState.LayerRenderState#tintLayers, and a caller can only reach a LayerRenderState
        // through newLayer() -- there is no getter for the layers a resolve just filled in.
        //
        // It does not need to be readable, because the lookup was never generic in practice. Only two items
        // ever emit this particle (JellyBeanItem and BiomeTreatItem), AC registered exactly one tint at layer 0
        // (JELLY_BEAN -> getBeanColor; BIOME_TREAT's is at layer 1, so layer 0 returned -1 there and the
        // special case below supplied the colour), and the two functions are still right here in :common. So
        // this asks them directly, which is what the old lambdas did anyway.
        int colorizer = -1;
        if(stack.getItem() == ACItemRegistry.JELLY_BEAN.get()){
            colorizer = JellyBeanItem.getBeanColor(stack);
        }
        if(stack.getItem() == ACItemRegistry.BIOME_TREAT.get()){
            colorizer = BiomeTreatItem.getBiomeTreatColorOf(Minecraft.getInstance().level, stack);
        }
        if(colorizer != -1){
            float f = (float)(colorizer >> 16 & 255) / 255.0F;
            float f1 = (float)(colorizer >> 8 & 255) / 255.0F;
            float f2 = (float)(colorizer & 255) / 255.0F;
            this.setColor(f, f1, f2);
        }
    }

    public static class Factory extends BreakingItemParticle.ItemParticleProvider<ItemParticleOption> {
        public Particle createParticle(ItemParticleOption itemParticleOption, ClientLevel clientLevel, double x, double y, double z, double xd, double yd, double zd, RandomSource random) {
            ItemStack stack = itemParticleOption.getItem().create();
            TextureAtlasSprite sprite = this.getSprite(itemParticleOption.getItem(), clientLevel, random);
            return new JellyBeanEatParticle(clientLevel, x, y, z, xd, yd, zd, stack, sprite);
        }
    }

}
