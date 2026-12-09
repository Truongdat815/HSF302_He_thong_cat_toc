package com.BarbershopAppointmentBooking.mvc.utils;

import org.junit.jupiter.api.Test;
import java.time.OffsetDateTime;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class TimeRangeTest {
    private TimeRange r(String start, String end) {
        return new TimeRange(OffsetDateTime.parse("2026-12-09T" + start + ":00+07:00"),
                OffsetDateTime.parse("2026-12-09T" + end + ":00+07:00"));
    }
    @Test void subtractsBookingAndLunchFromWorkingHours() {
        assertEquals(List.of(r("09:00", "10:00"), r("11:00", "12:00"), r("13:00", "17:00")),
                TimeRange.available(List.of(r("08:00", "20:00")), List.of(r("09:00", "17:00")),
                        List.of(r("10:00", "11:00"), r("12:00", "13:00"))));
    }
    @Test void touchingIntervalsDoNotOverlap() {
        assertFalse(r("09:00", "10:00").overlaps(r("10:00", "11:00")));
        assertTrue(r("09:00", "10:00").overlaps(r("09:30", "10:30")));
    }
    @Test void closedBranchAndMissingShiftHaveNoAvailability() {
        assertTrue(TimeRange.available(List.of(), List.of(r("09:00", "17:00")), List.of()).isEmpty());
        assertTrue(TimeRange.available(List.of(r("09:00", "17:00")), List.of(), List.of()).isEmpty());
    }
    @Test void overlappingBlocksAndSplitShiftsAreHandled() {
        assertEquals(List.of(r("09:00", "10:00"), r("15:00", "17:00")),
                TimeRange.available(List.of(r("08:00", "18:00")),
                        List.of(r("09:00", "12:00"), r("13:00", "17:00")),
                        List.of(r("10:00", "14:00"), r("11:00", "15:00"))));
    }
}
