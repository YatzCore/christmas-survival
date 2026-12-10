package com.christmassurvival.block;

import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** A block entity a garland controller can take over (wall lights, Christmas tree). */
public interface LinkableLights {
    @Nullable
    UUID lightGroup();

    /** Position of this block in its run, for chase effects. */
    int chaseIndex();

    /** Links (or unlinks, with null) this block and pushes the change to clients. */
    void setLightLink(@Nullable UUID group, int chaseIndex);
}
