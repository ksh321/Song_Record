package com.ksh321.songrecord.api.charts;

import java.time.Instant;
import java.time.ZoneId;

/** Application collection policy, not the provider's publishing timetable. */
public final class ChartRefreshSchedule {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final int COLLECTION_HOUR = 13;
    static final String CRON = "0 0 " + COLLECTION_HOUR + " * * *";

    private ChartRefreshSchedule() {}

    public static Instant last(Instant now) {
        var local = now.atZone(SEOUL);
        var scheduled = local.toLocalDate().atTime(COLLECTION_HOUR, 0).atZone(SEOUL);
        return (local.isBefore(scheduled) ? scheduled.minusDays(1) : scheduled).toInstant();
    }

    public static Instant next(Instant now) {
        var local = now.atZone(SEOUL);
        var scheduled = local.toLocalDate().atTime(COLLECTION_HOUR, 0).atZone(SEOUL);
        return (local.isBefore(scheduled) ? scheduled : scheduled.plusDays(1)).toInstant();
    }
}
