package com.github.alexmodguy.alexscaves.citadel.client.render;

import com.github.alexmodguy.alexscaves.client.render.ACRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.tuple.Pair;
import org.joml.Matrix4f;

import java.util.*;

/*
    Lightning bolt effect code used with permission from aidancbrady
 */
public class LightningRender {

    private static final float REFRESH_TIME = 3F;
    private static final double MAX_OWNER_TRACK_TIME = 100;

    private Timestamp refreshTimestamp = new Timestamp();

    private final Random random = new Random();
    private final Minecraft minecraft = Minecraft.getInstance();

    private final Map<Object, BoltOwnerData> boltOwners = new Object2ObjectOpenHashMap<>();

    /**
     * 26.2 submit-pipeline render, and the only draw entry point: the pre-26.2
     * {@code render(float, PoseStack, MultiBufferSource)} is gone with MultiBufferSource itself.
     * Ticks the tracked bolts and submits each as custom geometry with {@link ACRenderTypes#getLightningBolt()}
     * -- vanilla's lightning pipeline with depth write off and the main output target, which is what these
     * long-lived bolts need (see that type for why vanilla's own lightning type erases the water behind them).
     * Callers provide a {@code poseStack} already positioned at the bolt origin; {@code submitCustomGeometry}
     * copies the pose at call time, so the caller may pop it immediately after.
     *
     * <p>A bolt's geometry is only re-randomised on the refresh timer below, but a {@link
     * LightningBoltData.SpawnFunction#isConsecutive() consecutive} bolt is a single continuous arc between two
     * points that the caller re-supplies every frame, so its endpoints are re-read from {@code lastBolt} on
     * every submit and the geometry is stretched onto them. Without that a consecutive bolt stayed frozen at
     * the endpoints it was baked with for its whole lifespan -- a tick for the galena gauntlet -- so walking
     * dragged the arc off the hand and the weapon until the next bake snapped it back. Non-consecutive spawn
     * functions stack up one instance per frame as a fading trail and must keep the endpoints they were spawned
     * at, so they are left alone.</p>
     */
    public void submit(float partialTicks, PoseStack poseStack, SubmitNodeCollector collector) {
        if (minecraft.level == null) {
            return;
        }
        Timestamp timestamp = new Timestamp(minecraft.level.getGameTime(), partialTicks);
        boolean refresh = timestamp.isPassed(refreshTimestamp, (1 / REFRESH_TIME));
        if (refresh) {
            refreshTimestamp = timestamp;
        }
        for (Iterator<Map.Entry<Object, BoltOwnerData>> iter = boltOwners.entrySet().iterator(); iter.hasNext(); ) {
            BoltOwnerData data = iter.next().getValue();
            if (refresh) {
                data.bolts.removeIf(bolt -> bolt.tick(timestamp));
            }
            boolean consecutive = data.lastBolt != null && data.lastBolt.getSpawnFunction().isConsecutive();
            if (data.bolts.isEmpty() && consecutive) {
                data.addBolt(new BoltInstance(data.lastBolt, timestamp, random.nextLong()), timestamp);
            }
            for (BoltInstance bolt : data.bolts) {
                List<LightningBoltData.BoltQuads> quads = consecutive
                        ? bolt.quadsBetween(data.lastBolt.getStart(), data.lastBolt.getEnd())
                        : bolt.getRenderQuads();
                collector.submitCustomGeometry(poseStack, ACRenderTypes.getLightningBolt(),
                        (pose, vertexConsumer) -> bolt.render(quads, pose.pose(), vertexConsumer, timestamp));
            }
            if (data.bolts.isEmpty() && timestamp.isPassed(data.lastUpdateTimestamp, MAX_OWNER_TRACK_TIME)) {
                iter.remove();
            }
        }
    }

    public void update(Object owner, LightningBoltData newBoltData, float partialTicks) {
        if (minecraft.level == null) {
            return;
        }
        BoltOwnerData data = boltOwners.computeIfAbsent(owner, o -> new BoltOwnerData());
        data.lastBolt = newBoltData;
        Timestamp timestamp = new Timestamp(minecraft.level.getGameTime(), partialTicks);
        if ((!data.lastBolt.getSpawnFunction().isConsecutive() || data.bolts.isEmpty()) && timestamp.isPassed(data.lastBoltTimestamp, data.lastBoltDelay)) {
            data.addBolt(new BoltInstance(newBoltData, timestamp, random.nextLong()), timestamp);
        }
        data.lastUpdateTimestamp = timestamp;
    }

    public class BoltOwnerData {

        private final Set<BoltInstance> bolts = new ObjectOpenHashSet<>();
        private LightningBoltData lastBolt;
        private Timestamp lastBoltTimestamp = new Timestamp();
        private Timestamp lastUpdateTimestamp = new Timestamp();
        private double lastBoltDelay;

        private void addBolt(BoltInstance instance, Timestamp timestamp) {
            bolts.add(instance);
            lastBoltDelay = instance.bolt.getSpawnFunction().getSpawnDelay(random);
            lastBoltTimestamp = timestamp;
        }
    }

    public static class BoltInstance {

        private final LightningBoltData bolt;
        /** Fixed for this instance's life, so a rebuild between moved endpoints keeps the same crackle shape. */
        private final long seed;
        private List<LightningBoltData.BoltQuads> renderQuads;
        private Vec3 start;
        private Vec3 end;
        private Timestamp createdTimestamp;

        public BoltInstance(LightningBoltData bolt, Timestamp timestamp, long seed) {
            this.bolt = bolt;
            this.seed = seed;
            this.start = bolt.getStart();
            this.end = bolt.getEnd();
            this.renderQuads = bolt.generate(this.start, this.end, seed);
            this.createdTimestamp = timestamp;
        }

        public List<LightningBoltData.BoltQuads> getRenderQuads() {
            return renderQuads;
        }

        /**
         * The geometry for this bolt stretched between {@code newStart} and {@code newEnd}, rebuilt only when
         * the endpoints actually moved. Shape parameters and the seed stay those the instance was spawned
         * with, so only the ends follow the caller.
         */
        public List<LightningBoltData.BoltQuads> quadsBetween(Vec3 newStart, Vec3 newEnd) {
            if (!newStart.equals(start) || !newEnd.equals(end)) {
                start = newStart;
                end = newEnd;
                renderQuads = bolt.generate(newStart, newEnd, seed);
            }
            return renderQuads;
        }

        public void render(List<LightningBoltData.BoltQuads> quads, Matrix4f matrix, VertexConsumer buffer, Timestamp timestamp) {
            float lifeScale = timestamp.subtract(createdTimestamp).value() / bolt.getLifespan();
            Pair<Integer, Integer> bounds = bolt.getFadeFunction().getRenderBounds(quads.size(), lifeScale);
            for (int i = bounds.getLeft(); i < bounds.getRight(); i++) {
                quads.get(i).getVecs().forEach(v -> buffer.addVertex(matrix, (float) v.x, (float) v.y, (float) v.z)
                        .setColor(bolt.getColor().x(), bolt.getColor().y(), bolt.getColor().z(), bolt.getColor().w()));
            }
        }

        public boolean tick(Timestamp timestamp) {
            return timestamp.isPassed(createdTimestamp, bolt.getLifespan());
        }
    }

    public static class Timestamp {

        private long ticks;
        private float partial;

        public Timestamp() {
            this(0, 0);
        }

        public Timestamp(long ticks, float partial) {
            this.ticks = ticks;
            this.partial = partial;
        }

        public Timestamp subtract(Timestamp other) {
            long newTicks = ticks - other.ticks;
            float newPartial = partial - other.partial;
            if (newPartial < 0) {
                newPartial += 1;
                newTicks -= 1;
            }
            return new Timestamp(newTicks, newPartial);
        }

        public float value() {
            return ticks + partial;
        }

        public boolean isPassed(Timestamp prev, double duration) {
            long ticksPassed = ticks - prev.ticks;
            if (ticksPassed > duration)
                return true;
            duration -= ticksPassed;
            if (duration >= 1)
                return false;
            return (partial - prev.partial) >= duration;
        }
    }
}