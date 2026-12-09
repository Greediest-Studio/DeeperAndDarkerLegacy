package com.kyanite.deeperdarker.legacy.entity;

/** Timers are entity-local; renderers must never share an animation clock between mobs. */
public interface AnimatedCreature {
    float attackAge(float renderAge);
}
