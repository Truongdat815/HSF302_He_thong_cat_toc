package com.BarbershopAppointmentBooking.mvc.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.List;

public final class ScheduleRequests {
    public record DailyRoster(@NotNull Long branchId, @NotNull LocalDate from, @NotNull LocalDate to) {}
    public record DutyReplacement(@NotNull Long branchId, @NotNull LocalDate date,
                                  @NotNull Long outgoingBarberId, @NotNull Long replacementBarberId) {}
    private ScheduleRequests() {}
    public record WeeklyHours(@NotNull Long branchId, @NotEmpty List<@NotNull @Min(1) @Max(7) Integer> daysOfWeek,
                              @NotNull LocalTime opensAt, @NotNull LocalTime closesAt, @NotNull LocalDate effectiveFrom) {}
    public record Hours(@NotNull Long branchId, @NotNull LocalDateTime start,
                        @NotNull LocalDateTime end, @Pattern(regexp="OPEN|CLOSED") @NotNull String type,
                        @Size(max=1000) String note) {}
    public record Shift(@Min(1) @Max(7) int dayOfWeek, @NotNull LocalTime start, @NotNull LocalTime end,
                        @NotNull @Pattern(regexp="WORKING|BREAK") String type) {}
    public record Roster(@NotNull Long barberId, @NotNull LocalDate effectiveFrom,
                         @NotNull LocalDate effectiveTo, @NotNull List<@NotNull @Valid Shift> shifts) {}
    public record Leave(@NotNull LocalDateTime start, @NotNull LocalDateTime end,
                        @NotBlank @Size(max=1000) String reason) {}
    public record Personal(@NotNull Long barberId, @NotNull LocalDateTime start,
                           @NotNull LocalDateTime end, @NotBlank @Size(max=1000) String note) {}
    public record Decision(@NotBlank @Pattern(regexp="APPROVED|REJECTED|CANCELLED") String status,
                           @Size(max=1000) String note) {}
    public record BranchStatus(@NotBlank @Pattern(regexp="ACTIVE|INACTIVE") String status) {}
    public record AvailabilityCheck(@NotNull Long branchId, @NotNull Long barberId,
                                    @NotNull OffsetDateTime start, @NotNull OffsetDateTime end,
                                    Long excludingDetailId) {}
    public record SlotQuery(@NotNull Long branchId, @NotNull Long barberId, @NotNull LocalDate date,
                            @Min(1) int durationMinutes, Long excludingDetailId) {}
    public record BranchInput(@NotBlank @Size(max=150) String name, @NotBlank @Size(max=500) String address,
                              @NotBlank @Size(max=20) String phone, @Email @Size(max=254) String email,
                              @NotBlank String timezone, @Min(0) int cancellationNoticeMinutes) {}
}
