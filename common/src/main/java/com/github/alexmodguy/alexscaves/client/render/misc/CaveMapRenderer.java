package com.github.alexmodguy.alexscaves.client.render.misc;

import com.github.alexmodguy.alexscaves.AlexsCaves;
import com.github.alexmodguy.alexscaves.server.item.CaveMapItem;
import com.github.alexmodguy.alexscaves.server.level.biome.ACBiomeRegistry;
import com.github.alexmodguy.alexscaves.server.misc.ACTagRegistry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.datafixers.util.Pair;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class CaveMapRenderer {

    // ItemStack has no equals/hashCode, and ACSpecialItemRenderer#extractArgument hands out a fresh copy() every
    // frame, so an ItemStack-keyed cache missed every single frame in third person: a new DynamicTexture, a new
    // texture id and a new RenderType per frame - the last of which re-randomised draw order and caused the flicker,
    // while nothing was ever released. Key on the map DATA instead, and bound the cache.
    private record CacheKey(CustomData data, boolean transparent) {}

    private static final int MAX_CACHED_MAPS = 8;
    private static int nextTextureIndex = 0;
    private static final Map<CacheKey, CaveMapRenderer> CAVE_MAPS = new LinkedHashMap<>(16, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<CacheKey, CaveMapRenderer> eldest) {
            if (size() > MAX_CACHED_MAPS) {
                eldest.getValue().close();
                return true;
            }
            return false;
        }
    };

    public static final Identifier MAP_BACKGROUND = Identifier.withDefaultNamespace("textures/map/map_background.png");
    public static final RenderType CAVE_MAP_PLAYER_TEXTURE = RenderTypes.text(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/misc/map/cave_map_player.png"));
    public static final RenderType CAVE_MAP_PLAYER_DIRECTION_TEXTURE = RenderTypes.text(Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "textures/misc/map/cave_map_player_direction.png"));

    // Explicit submit order: within a phase, draw order is HashMap-bucket order over RenderType identity
    // (SimpleFeatureRenderPhase#sortFeatureInto), and every layer here writes depth - so back-to-front layering has
    // to be pinned or the loser gets depth-rejected. Vanilla's MapRenderer pins its label order the same way.
    public static final int ORDER_BACKGROUND = 0;   // parchment, z 0
    public static final int ORDER_MAP = 1;          // biome raster, z -0.01
    public static final int ORDER_DETAILS = 2;      // labels (z -0.025) then player marker (z -0.053)

    private final RenderType renderType;

    public BlockPos target;
    private final DynamicTexture texture;
    private final Identifier textureId;
    public List<BiomeLabel> labels = new ArrayList<>();
    public final int[] mapBiomes;

    private final boolean transparent;

    private final Random random = new Random(42L);

    public CaveMapRenderer(BlockPos target, int[] mapBiomes, long seed, boolean transparent, int index) {
        this.transparent = transparent;
        this.target = target;
        this.mapBiomes = mapBiomes;
        this.texture = new DynamicTexture("cave_map/" + index + (transparent ? "" : "_frame"), 128, 128, true);
        Identifier resourcelocation = Identifier.fromNamespaceAndPath(AlexsCaves.MODID, "cave_map/" + index + (transparent ? "" : "_frame"));
        Minecraft.getInstance().getTextureManager().register(resourcelocation, this.texture);
        this.textureId = resourcelocation;
        this.renderType = RenderTypes.text(resourcelocation);
        updateTexture();
        updateLabels();
    }

    public static CaveMapRenderer getMapFor(ItemStack item, boolean transparent) {
        CacheKey key = new CacheKey(item.get(DataComponents.CUSTOM_DATA), transparent);
        CaveMapRenderer cached = CAVE_MAPS.get(key);
        if (cached != null) {
            return cached;
        }
        //index from a running counter, not the map size - with eviction, size-derived ids collide and registering
        //a duplicate id closes the live texture behind it
        CaveMapRenderer mapRenderer = new CaveMapRenderer(CaveMapItem.getBiomeBlockPos(item), CaveMapItem.createBiomeArray(item),
                CaveMapItem.getSeed(item), transparent, nextTextureIndex++);
        CAVE_MAPS.put(key, mapRenderer);
        return mapRenderer;
    }

    /** TextureManager#release drops the registration and closes the DynamicTexture's pixels and GPU texture. */
    public void close() {
        Minecraft.getInstance().getTextureManager().release(this.textureId);
    }

    private void updateTexture() {
        // FastColor.ABGR32 was removed in 26.2; ARGB is used and NativeImage now stores/returns ARGB
        // (getPixel/setPixel). DefaultMapBackgrounds.getMapColor returns NativeImage#getPixel (ARGB).
        Registry<Biome> registry = Minecraft.getInstance().level.registryAccess().lookup(Registries.BIOME).orElse(null);
        if (registry != null && mapBiomes.length >= 128 * 128) {
            for (int i = 0; i < 128; ++i) {
                for (int j = 0; j < 128; ++j) {
                    int k = j + i * 128;
                    int biomeId = mapBiomes[k];
                    Holder<Biome> biome = registry.asHolderIdMap().byId(biomeId);
                    int biomeColor = biome == null ? DefaultMapBackgrounds.DEFAULT.getMapColor(i, j) : biome.is(ACTagRegistry.CAVE_MAP_BORDER_ON) && isBorderBiome(registry, biome, i, j) ? DefaultMapBackgrounds.BORDER.getMapColor(i, j) : getBiomeColor(biome, j, i);
                    int r = ARGB.red(biomeColor);
                    int g = ARGB.green(biomeColor);
                    int b = ARGB.blue(biomeColor);
                    double edge = Math.sqrt((i - 64) * (i - 64) + (j - 64) * (j - 64)) / 128;
                    int alpha = transparent ? Math.max(255 - (int) (255F * (edge * edge)), 10) : 255;
                    this.texture.getPixels().setPixel(j, i, ARGB.color(alpha, r, g, b));
                }
            }
        }
        this.texture.upload();
    }

    private boolean isBorderBiome(Registry<Biome> registry, Holder<Biome> biome, int i, int j) {
        int k = j + i * 128;
        int left = k - 1;
        int right = k + 1;
        int up = j + (i - 1) * 128;
        int down = j + (i + 1) * 128;
        if (left >= 0 && left < mapBiomes.length && left % 128 != 127 && left % 128 != 0 && registry.asHolderIdMap().byId(mapBiomes[left]) != biome) {
            return true;
        }
        if (right >= 0 && right < mapBiomes.length && right % 128 != 127 && right % 128 != 0 && registry.asHolderIdMap().byId(mapBiomes[right]) != biome) {
            return true;
        }
        if (up >= 0 && up < mapBiomes.length && up % 128 != 127 && up % 128 != 0 && registry.asHolderIdMap().byId(mapBiomes[up]) != biome) {
            return true;
        }
        if (down >= 0 && down < mapBiomes.length && down % 128 != 127 && down % 128 != 0 && registry.asHolderIdMap().byId(mapBiomes[down]) != biome) {
            return true;
        }
        return false;
    }

    private void updateLabels() {
        labels.clear();
        int extraBiomes = random.nextInt(3) + 3;
        Registry<Biome> registry = Minecraft.getInstance().level.registryAccess().lookup(Registries.BIOME).orElse(null);
        if (registry != null && mapBiomes.length >= 128 * 128) {
            Pair<Integer, Integer> targetBiomeLoc = centerBiomeCoordinates(64, 64);

            BiomeLabel centerLabel = buildLabelFrom(targetBiomeLoc, registry, (targetBiomeLoc.getFirst() - 64) / 2, true);
            labels.add(centerLabel);
            for (int i = 0; i < extraBiomes; i++) {
                Vec3 randomOffsetFromCenterVec = new Vec3(0, 0, random.nextInt(20) + 40).yRot((float) Math.toRadians((360 / (float) extraBiomes) * i + random.nextFloat() * 40));
                int offsetX = Mth.clamp(centerLabel.x() + (int) randomOffsetFromCenterVec.x, 10, 118);
                int offsetY = Mth.clamp(centerLabel.y() + (int) randomOffsetFromCenterVec.z, 10, 118);

                Pair<Integer, Integer> extraBiomeLoc = centerBiomeCoordinates(offsetX, offsetY);
                BiomeLabel builtLabel = buildLabelFrom(extraBiomeLoc, registry, (extraBiomeLoc.getFirst() - 64) / 2, false);
                if (!labels.stream().anyMatch(biomeLabel -> biomeLabel.conflictsWith(builtLabel))) {
                    labels.add(builtLabel);
                }
            }
        }
    }

    private BiomeLabel buildLabelFrom(Pair<Integer, Integer> targetBiomeLoc, Registry<Biome> registry, int rotation, boolean center) {
        int k = targetBiomeLoc.getFirst() + targetBiomeLoc.getSecond() * 128;
        int biomeId = mapBiomes[k];
        Holder<Biome> holder = registry.asHolderIdMap().byId(biomeId);
        ResourceKey<Biome> biomeResourceKey = holder == null ? Biomes.PLAINS : holder.unwrapKey().orElse(Biomes.PLAINS);
        return new BiomeLabel(biomeResourceKey, targetBiomeLoc.getFirst(), targetBiomeLoc.getSecond(), rotation);
    }

    private Pair<Integer, Integer> centerBiomeCoordinates(int xIn, int yIn) {
        int colorFor = mapBiomes[xIn + yIn * 128];
        int farLeftX = xIn;
        int farRightX = xIn;
        int farUpY = yIn;
        int farDownY = yIn;
        while (farLeftX > 0) {
            if (mapBiomes[farLeftX + yIn * 128] != colorFor) {
                break;
            }
            farLeftX--;
        }
        while (farRightX < 128) {
            if (mapBiomes[farRightX + yIn * 128] != colorFor) {
                break;
            }
            farRightX++;
        }
        while (farDownY > 0) {
            if (mapBiomes[xIn + farDownY * 128] != colorFor) {
                break;
            }
            farDownY--;
        }
        while (farUpY < 128) {
            if (mapBiomes[xIn + farUpY * 128] != colorFor) {
                break;
            }
            farUpY++;
        }
        return new Pair<>(xIn, yIn);
    }

    private int getBiomeColor(Holder<Biome> biome, int u, int v) {
        // Biome#coldEnoughToSnow now requires a sea level argument in 26.2.
        int seaLevel = Minecraft.getInstance().level != null ? Minecraft.getInstance().level.getSeaLevel() : 63;
        if (biome.is(ACBiomeRegistry.MAGNETIC_CAVES)) {
            return DefaultMapBackgrounds.MAGNETIC_CAVES.getMapColor(u, v);
        }
        if (biome.is(ACBiomeRegistry.PRIMORDIAL_CAVES)) {
            return DefaultMapBackgrounds.PRIMORDIAL_CAVES.getMapColor(u, v);
        }
        if (biome.is(ACBiomeRegistry.TOXIC_CAVES)) {
            return DefaultMapBackgrounds.TOXIC_CAVES.getMapColor(u, v);
        }
        if (biome.is(ACBiomeRegistry.ABYSSAL_CHASM)) {
            return DefaultMapBackgrounds.ABYSSAL_CHASM.getMapColor(u, v);
        }
        if (biome.is(ACBiomeRegistry.FORLORN_HOLLOWS)) {
            return DefaultMapBackgrounds.FORLORN_HOLLOWS.getMapColor(u, v);
        }
        if (biome.is(ACBiomeRegistry.CANDY_CAVITY)) {
            return DefaultMapBackgrounds.CANDY_CAVITY.getMapColor(u, v);
        }
        if (biome.is(BiomeTags.IS_OCEAN) && biome.value().coldEnoughToSnow(BlockPos.ZERO, seaLevel)) {
            return DefaultMapBackgrounds.FROZEN_OCEAN.getMapColor(u, v);
        }
        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER)) {
            return DefaultMapBackgrounds.WATER.getMapColor(u, v);
        }
        if (biome.is(Biomes.DESERT)) {
            return DefaultMapBackgrounds.DESERT.getMapColor(u, v);
        }
        if (biome.is(BiomeTags.IS_JUNGLE)) {
            return DefaultMapBackgrounds.JUNGLE.getMapColor(u, v);
        }
        if (biome.is(BiomeTags.IS_BADLANDS)) {
            return DefaultMapBackgrounds.BADLANDS.getMapColor(u, v);
        }
        if (biome.is(BiomeTags.IS_MOUNTAIN) && biome.value().coldEnoughToSnow(BlockPos.ZERO, seaLevel)) {
            return DefaultMapBackgrounds.SNOWY_MOUNTAIN.getMapColor(u, v);
        }
        if (biome.is(BiomeTags.IS_TAIGA) && biome.value().coldEnoughToSnow(BlockPos.ZERO, seaLevel)) {
            return DefaultMapBackgrounds.SNOWY_TAIGA.getMapColor(u, v);
        }
        if (biome.is(BiomeTags.IS_MOUNTAIN)) {
            return DefaultMapBackgrounds.MOUNTAIN.getMapColor(u, v);
        }
        if (biome.is(Biomes.SWAMP) || biome.is(Biomes.MANGROVE_SWAMP)) {
            return DefaultMapBackgrounds.SWAMP.getMapColor(u, v);
        }
        if (biome.is(Biomes.ICE_SPIKES)) {
            return DefaultMapBackgrounds.ICE_SPIKES.getMapColor(u, v);
        }
        if (biome.value().coldEnoughToSnow(BlockPos.ZERO, seaLevel) && !biome.is(BiomeTags.IS_TAIGA)) {
            return DefaultMapBackgrounds.SNOWY.getMapColor(u, v);
        }
        if (biome.is(BiomeTags.IS_TAIGA)) {
            return DefaultMapBackgrounds.TAIGA.getMapColor(u, v);
        }
        if (biome.is(Biomes.MUSHROOM_FIELDS)) {
            return DefaultMapBackgrounds.MUSHROOM.getMapColor(u, v);
        }
        if (biome.is(Biomes.DARK_FOREST)) {
            return DefaultMapBackgrounds.ROOFED_FOREST.getMapColor(u, v);
        }
        if (biome.is(BiomeTags.IS_FOREST)) {
            return DefaultMapBackgrounds.FOREST.getMapColor(u, v);
        }
        if (biome.is(BiomeTags.IS_SAVANNA)) {
            return DefaultMapBackgrounds.SAVANNA.getMapColor(u, v);
        }
        if (biome.is(Biomes.PLAINS) || biome.is(Biomes.SUNFLOWER_PLAINS) || biome.is(Biomes.MEADOW)) {
            return DefaultMapBackgrounds.PLAINS.getMapColor(u, v);
        }
        if (biome.is(Biomes.STONY_SHORE)) {
            return DefaultMapBackgrounds.STONY_SHORE.getMapColor(u, v);
        }
        if (biome.is(BiomeTags.IS_BEACH)) {
            return DefaultMapBackgrounds.BEACH.getMapColor(u, v);
        }
        if (biome.is(Biomes.DRIPSTONE_CAVES)) {
            return DefaultMapBackgrounds.DRIPSTONE_CAVES.getMapColor(u, v);
        }
        if (biome.is(Biomes.LUSH_CAVES)) {
            return DefaultMapBackgrounds.LUSH_CAVES.getMapColor(u, v);
        }
        if (biome.is(Biomes.DEEP_DARK)) {
            return DefaultMapBackgrounds.DEEP_DARK.getMapColor(u, v);
        }
        return DefaultMapBackgrounds.DEFAULT.getMapColor(u, v);
    }

    public void renderLabels(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int light) {
        //1.21.1 drew each label with Font#drawInBatch8xOutline; 26.2 folds the outline into submitText's
        //outlineColor argument. Colours need explicit alpha here, as everywhere else in 26.2.
        for (BiomeLabel label : labels) {
            poseStack.pushPose();
            Font font = Minecraft.getInstance().font;
            Component component = Component.translatable(getBiomeString(label.biome.identifier().toString()));
            int textWidth = font.width(component.getVisualOrderText());
            float distFromCenter = (float) Math.sqrt((label.x() - 64) * (label.x() - 64) + (label.y() - 64) * (label.y() - 64));
            float textScale = (float) Mth.clamp((128 - distFromCenter) / 128, 0.5F, 1F) * Math.min(100F / (float) textWidth, 1F);
            if (label.x() - textWidth * 0.5F < 0) {
                poseStack.translate(textWidth * 0.25F, 0, 0);
            }
            poseStack.translate((float) label.x() - (textWidth * textScale) / 2.0F, (float) label.y(), -0.025F);
            poseStack.scale(textScale, textScale, -1.0F);
            poseStack.mulPose(Axis.ZP.rotationDegrees(label.rotation()));
            poseStack.pushPose();
            poseStack.scale(1.1F, 1.1F, 1.1F);
            submitNodeCollector.order(ORDER_DETAILS).submitText(poseStack, (float) (-textWidth / 4), 0.0F,
                    component.getVisualOrderText(), false, Font.DisplayMode.NORMAL, light,
                    ARGB.opaque(0X87695B), 0, ARGB.opaque(0XEBDCC2));
            poseStack.popPose();
            poseStack.popPose();
        }
    }

    public void render(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, ItemStack map, boolean fullFrame, int light) {
        if (fullFrame) {
            poseStack.translate(-64, -64, 55);
        }
        //the biome raster itself; same quad vanilla MapRenderer submits for a filled_map
        submitNodeCollector.order(ORDER_MAP).submitCustomGeometry(poseStack, this.renderType, (pose, buffer) -> {
            buffer.addVertex(pose, 0.0F, 128.0F, -0.01F).setColor(-1).setUv(0.0F, 1.0F).setLight(light);
            buffer.addVertex(pose, 128.0F, 128.0F, -0.01F).setColor(-1).setUv(1.0F, 1.0F).setLight(light);
            buffer.addVertex(pose, 128.0F, 0.0F, -0.01F).setColor(-1).setUv(1.0F, 0.0F).setLight(light);
            buffer.addVertex(pose, 0.0F, 0.0F, -0.01F).setColor(-1).setUv(0.0F, 0.0F).setLight(light);
        });
        renderLabels(poseStack, submitNodeCollector, light);
        if (!fullFrame && Minecraft.getInstance().player != null) {
            poseStack.pushPose();
            double dimensionScale = Minecraft.getInstance().player.level().dimensionType().coordinateScale();
            double playerX = (Minecraft.getInstance().player.getX() * dimensionScale - (double) this.target.getX()) / (double) CaveMapItem.MAP_SCALE;
            double playerZ = (Minecraft.getInstance().player.getZ() * dimensionScale - (double) this.target.getZ()) / (double) CaveMapItem.MAP_SCALE;
            double renderPlayerX = Mth.clamp(playerX + 64.0F, 0, 128);
            double renderPlayerZ = Mth.clamp(playerZ + 64.0F, 0, 128);
            poseStack.translate(renderPlayerX, renderPlayerZ, -0.05F);
            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(Minecraft.getInstance().player.getYRot() + 180));
            renderDetail(poseStack, submitNodeCollector, CAVE_MAP_PLAYER_TEXTURE, 3, light, 4);
            poseStack.popPose();
            poseStack.popPose();
        }
    }

    private String getBiomeString(String id) {
        return "biome." + id.replace(":", ".");
    }

    private void renderDetail(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, RenderType detailType, int yOffset, int light, float scale) {
        float z = yOffset * -0.001F;
        submitNodeCollector.order(ORDER_DETAILS).submitCustomGeometry(poseStack, detailType, (pose, buffer) -> {
            buffer.addVertex(pose, -scale, scale, z).setColor(-1).setUv(0.0F, 1.0F).setLight(light);
            buffer.addVertex(pose, scale, scale, z).setColor(-1).setUv(1.0F, 1.0F).setLight(light);
            buffer.addVertex(pose, scale, -scale, z).setColor(-1).setUv(1.0F, 0.0F).setLight(light);
            buffer.addVertex(pose, -scale, -scale, z).setColor(-1).setUv(0.0F, 0.0F).setLight(light);
        });
    }

    private record BiomeLabel(ResourceKey<Biome> biome, int x, int y, int rotation) {

        public boolean conflictsWith(BiomeLabel other) {
            int xD = x - other.x;
            int yD = y - other.y;
            return Math.sqrt((xD * xD) + (yD * yD)) <= 40 || biome.equals(other.biome);
        }
    }
}
