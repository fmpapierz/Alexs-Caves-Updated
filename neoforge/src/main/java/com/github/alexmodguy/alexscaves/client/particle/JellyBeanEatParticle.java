package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.server.item.ACItemRegistry;
import com.github.alexmodguy.alexscaves.server.item.BiomeTreatItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.BreakingItemParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class JellyBeanEatParticle extends BreakingItemParticle {

    protected JellyBeanEatParticle(ClientLevel clientLevel, double x, double y, double z, double xd, double yd, double zd, ItemStack stack, TextureAtlasSprite sprite) {
        super(clientLevel, x, y, z, sprite);
        this.xd *= (double)0.1F;
        this.yd *= (double)0.1F;
        this.zd *= (double)0.1F;
        this.xd += xd;
        this.yd += yd;
        this.zd += zd;
        // TODO(26.2-render): Minecraft#getItemColors() / ItemColors were removed in 26.2; the generic
        // per-item tint lookup now goes through the item-model resolver. Compile-first keeps only the
        // biome-treat special case (which computes its own color). Restore the generic colorizer when
        // the new item-color API is wired up.
        int colorizer = -1;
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

    @OnlyIn(Dist.CLIENT)
    public static class Factory extends BreakingItemParticle.ItemParticleProvider<ItemParticleOption> {
        public Particle createParticle(ItemParticleOption itemParticleOption, ClientLevel clientLevel, double x, double y, double z, double xd, double yd, double zd, RandomSource random) {
            ItemStack stack = itemParticleOption.getItem().create();
            TextureAtlasSprite sprite = this.getSprite(itemParticleOption.getItem(), clientLevel, random);
            return new JellyBeanEatParticle(clientLevel, x, y, z, xd, yd, zd, stack, sprite);
        }
    }

}
