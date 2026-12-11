package com.hss.period;

/**
 * How long the lists of a year or decade get; 0 means all. Same defaults as the crawler's former
 * year.json / decade.json export.
 */
public record PeriodLimits(int styles, int typicalStyles, int countries, int cities, int labels, int artists,
                           int highlights) {

    public static final PeriodLimits YEAR = new PeriodLimits(15, 8, 0, 0, 10, 10, 10);
    public static final PeriodLimits DECADE = new PeriodLimits(50, 20, 25, 30, 30, 30, 10);
}
