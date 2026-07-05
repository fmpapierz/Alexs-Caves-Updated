package com.github.alexmodguy.alexscaves.citadel.server.entity.pathfinding.raycoms;

import net.minecraft.world.level.pathfinder.NodeEvaluator;

import java.lang.reflect.Field;

/**
 * Sets NodeEvaluator's protected entityWidth/Height/Depth for custom-sized pathfinding. Real Citadel widened
 * these via a mixin/AT; in the loader-neutral vendored copy we reflect (dev classpath has MC on the unnamed
 * module, so setAccessible succeeds on both loaders).
 */
public final class NodeEvaluatorAccess {
    private static final Field WIDTH = field("entityWidth");
    private static final Field HEIGHT = field("entityHeight");
    private static final Field DEPTH = field("entityDepth");

    private NodeEvaluatorAccess() {
    }

    private static Field field(String name) {
        try {
            Field f = NodeEvaluator.class.getDeclaredField(name);
            f.setAccessible(true);
            return f;
        } catch (NoSuchFieldException e) {
            throw new RuntimeException("Vendored pathfinding: NodeEvaluator." + name + " missing", e);
        }
    }

    public static void setWidth(NodeEvaluator ne, int v) {
        set(WIDTH, ne, v);
    }

    public static void setHeight(NodeEvaluator ne, int v) {
        set(HEIGHT, ne, v);
    }

    public static void setDepth(NodeEvaluator ne, int v) {
        set(DEPTH, ne, v);
    }

    private static void set(Field f, NodeEvaluator ne, int v) {
        try {
            f.setInt(ne, v);
        } catch (IllegalAccessException e) {
            throw new RuntimeException(e);
        }
    }
}
