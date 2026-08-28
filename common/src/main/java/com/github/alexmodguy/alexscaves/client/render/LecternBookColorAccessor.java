package com.github.alexmodguy.alexscaves.client.render;

/**
 * Duck typed onto vanilla's {@code LecternRenderState} so the extract pass can hand the submit pass the binding /
 * page colours of an Alex's Caves book resting on a lectern. The two passes are decoupled in 26.2 (extract runs
 * over every block entity, submit replays the states later), so the colours have to travel on the state itself.
 */
public interface LecternBookColorAccessor {

    /** True when the lectern holds a book registered in {@code LecternBooks}. */
    boolean acHasCustomBookColors();

    void acSetCustomBookColors(boolean custom, int bindingColor, int pageColor);

    int acGetBookBindingColor();

    int acGetBookPageColor();
}
