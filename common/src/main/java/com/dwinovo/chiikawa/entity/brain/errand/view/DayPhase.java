package com.dwinovo.chiikawa.entity.brain.errand.view;

import com.mojang.serialization.Codec;
import net.minecraft.SharedConstants;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;

/**
 * Part of the Minecraft day, from the time of day in ticks (0 is sunrise). Serialized
 * by constant name, as in the {@code routine} of a pet personality.
 */
public enum DayPhase implements StringRepresentable {
    /** 23000 to 3000: dawn and the early morning. */
    MORNING,
    /** 3000 to 12000. */
    DAY,
    /** 12000 to 13000: sunset. */
    EVENING,
    /** 13000 to 23000: dark enough for hostile mobs. */
    NIGHT;

    public static final Codec<DayPhase> CODEC = StringRepresentable.fromEnum(DayPhase::values);

    private static final int DAY_START = 3000;
    private static final int EVENING_START = 12000;
    private static final int NIGHT_START = 13000;
    private static final int MORNING_START = 23000;

    /**
     * @return the part of the day in this level: the clock it keeps; a level without a day cycle has no
     *         time of day of its own, so a day's routine goes by the world's clock there, as villagers' schedules do
     */
    public static DayPhase in(Level level) {
        return of(clockTime(level));
    }

    /** @return the ticks on the clock that level's days go by, which {@link #in} reads */
    public static long clockTime(Level level) {
        boolean keepsOwnClock = level.dimensionType().defaultClock().isPresent();
        return keepsOwnClock ? level.getDefaultClockTime() : level.getOverworldClockTime();
    }

    /**
     * @param dayTime time of day in ticks; any value, taken modulo a day
     * @return the phase of the day at that time
     */
    public static DayPhase of(long dayTime) {
        int time = Math.floorMod(dayTime, SharedConstants.TICKS_PER_GAME_DAY);
        if (time >= MORNING_START || time < DAY_START) {
            return MORNING;
        }
        if (time < EVENING_START) {
            return DAY;
        }
        return time < NIGHT_START ? EVENING : NIGHT;
    }

    @Override
    public String getSerializedName() {
        return name();
    }
}
