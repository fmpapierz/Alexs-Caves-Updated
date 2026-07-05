package com.github.alexmodguy.alexscaves.client.render.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

/**
 * {@code minecraft:special} model renderer that draws Alex's Caves' custom 3D items (raygun, gauntlet, shield,
 * spears, staffs, etc.). One instance per item, selected by the {@code id} field in the item model JSON. The actual
 * per-item geometry/animation lives in {@link ACItemstackRenderer#submit}. Registered via
 * {@code RegisterSpecialModelRendererEvent} under {@code alexscaves:istack}.
 */
public class ACSpecialItemRenderer implements SpecialModelRenderer<ItemStack> {
    private final String id;

    public ACSpecialItemRenderer(String id) {
        this.id = id;
    }

    @Override
    public @Nullable ItemStack extractArgument(ItemStack stack) {
        return stack.copy();
    }

    @Override
    public void submit(@Nullable ItemStack stack, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int lightCoords, int overlayCoords, boolean hasFoil, int outlineColor) {
        if (stack == null) {
            return;
        }
        ACItemstackRenderer.submit(this.id, stack, poseStack, submitNodeCollector, lightCoords, overlayCoords, hasFoil);
    }

    @Override
    public void getExtents(Consumer<Vector3fc> output) {
        // Citadel models render via their own render() with an empty root, so the vanilla getExtentsForGui path is
        // unavailable. Provide a generous unit box so GUI auto-framing has non-degenerate bounds; the item model
        // display.gui block does the real placement.
        output.accept(new Vector3f(-1.0F, -1.0F, -1.0F));
        output.accept(new Vector3f(1.0F, 1.0F, 1.0F));
    }

    public record Unbaked(String id) implements SpecialModelRenderer.Unbaked<ItemStack> {
        public static final MapCodec<Unbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.STRING.fieldOf("id").forGetter(Unbaked::id)
        ).apply(instance, Unbaked::new));

        @Override
        public MapCodec<Unbaked> type() {
            return MAP_CODEC;
        }

        @Override
        public @Nullable SpecialModelRenderer<ItemStack> bake(SpecialModelRenderer.BakingContext context) {
            return new ACSpecialItemRenderer(this.id);
        }
    }
}
