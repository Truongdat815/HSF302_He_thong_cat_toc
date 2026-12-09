package com.BarbershopAppointmentBooking.mvc.utils;

import com.BarbershopAppointmentBooking.mvc.dto.BarberScheduleDto;
import com.BarbershopAppointmentBooking.mvc.dto.BranchScheduleDto;
import java.time.OffsetDateTime;
import java.util.*;

/** Half-open ranges: a booking ending at 10:00 does not block a 10:00 start. */
public record TimeRange(OffsetDateTime start, OffsetDateTime end) {
    public TimeRange {
        if (start == null || end == null || !start.isBefore(end))
            throw new IllegalArgumentException("Giờ bắt đầu phải trước giờ kết thúc.");
    }

    public boolean overlaps(TimeRange other) {
        return start.isBefore(other.end) && other.start.isBefore(end);
    }

    public boolean contains(TimeRange other) {
        return !start.isAfter(other.start) && !end.isBefore(other.end);
    }

    public static List<TimeRange> merge(List<TimeRange> ranges) {
        var sorted = ranges.stream().sorted(Comparator.comparing(r -> r.start.toInstant())).toList();
        var result = new ArrayList<TimeRange>();
        for (var r : sorted) {
            if (result.isEmpty() || result.getLast().end.isBefore(r.start)) result.add(r);
            else {
                var last = result.removeLast();
                result.add(new TimeRange(last.start, last.end.isAfter(r.end) ? last.end : r.end));
            }
        }
        return result;
    }

    public static List<TimeRange> available(List<TimeRange> open, List<TimeRange> working,
                                          List<TimeRange> blocked) {
        var result = new ArrayList<TimeRange>();
        for (var a : open) for (var b : working) {
            if (a.overlaps(b)) result.add(new TimeRange(a.start.isAfter(b.start) ? a.start : b.start,
                    a.end.isBefore(b.end) ? a.end : b.end));
        }
        for (var block : merge(blocked)) {
            var remaining = new ArrayList<TimeRange>();
            for (var r : result) {
                if (!r.overlaps(block)) remaining.add(r);
                else {
                    if (r.start.isBefore(block.start)) remaining.add(new TimeRange(r.start, block.start));
                    if (r.end.isAfter(block.end)) remaining.add(new TimeRange(block.end, r.end));
                }
            }
            result = remaining;
        }
        return merge(result);
    }

    public static TimeRange from(BarberScheduleDto s) { return new TimeRange(s.getStartsAt(),s.getEndsAt()); }
    public static TimeRange from(BranchScheduleDto s) { return new TimeRange(s.getStartsAt(),s.getEndsAt()); }
}
