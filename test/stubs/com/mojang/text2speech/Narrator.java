package com.mojang.text2speech;
/** Test-only stand-in for Mojang's text2speech library (not on Maven Central). */
public interface Narrator {
    static Narrator getNarrator() { return new Narrator() { }; }
    default boolean active() { return false; }
    default void say(String msg, boolean interrupt, float volume) { }
    default void clear() { }
    default void destroy() { }
}
