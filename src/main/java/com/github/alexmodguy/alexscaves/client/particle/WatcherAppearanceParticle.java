package com.github.alexmodguy.alexscaves.client.particle;

import net.minecraft.util.RandomSource;
import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.client.model.WatcherModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.Identifier;

public class WatcherAppearanceParticle extends Particle {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/entity/watcher_appearance.png");
    private final WatcherModel model = new WatcherModel();

    private WatcherAppearanceParticle(ClientLevel lvl, double x, double y, double z) {
        super(lvl, x, y, z);
        this.setSize(12, 12);
        this.gravity = 0.0F;
        this.lifetime = 30;
    }

    public ParticleRenderType getGroup() {
        // TODO(26.2-render): custom model-billboard render group removed; suppress draw until reimplemented.
        return ParticleRenderType.NO_RENDER;
    }

    // TODO(26.2-render): this particle billboarded the WatcherModel via a custom
    // render(VertexConsumer, Camera, float) override that used RenderSystem.setShaderFogEnd,
    // PoseStack/Axis camera rotation, ARGB.colorFromFloat, MultiBufferSource and
    // WatcherModel.renderToBuffer(PoseStack, ...). The Particle.render hook and that model render
    // signature were removed in 26.2 (rendering now flows through a ParticleGroup/render state).
    // The model + positionForParticle driver are retained; re-implement against the new API.

    public static class Factory implements ParticleProvider<SimpleParticleType> {
        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            return new WatcherAppearanceParticle(worldIn, x, y, z);
        }
    }
}
