package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.*;
import com.BarbershopAppointmentBooking.mvc.dto.request.ScheduleRequests;
import com.BarbershopAppointmentBooking.mvc.dto.response.ScheduleViews.*;
import com.BarbershopAppointmentBooking.mvc.exception.ScheduleException;
import com.BarbershopAppointmentBooking.mvc.entity.*;
import com.BarbershopAppointmentBooking.mvc.repository.BranchDailyRosterRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AccountRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AdminRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentDetailRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentScheduleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentServiceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberLeaveRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberScheduleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberServiceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BookingHoldRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BranchOpeningHourRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BranchRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BranchScheduleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.PaymentRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ScheduleTemplateRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceStageRepository;
import com.BarbershopAppointmentBooking.mvc.service.ScheduleService;
import com.BarbershopAppointmentBooking.mvc.utils.TimeRange;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Scheduling use cases share one service and one transaction boundary per public operation. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ScheduleServiceImpl implements ScheduleService {
    private final EntityManager entityManager;
    private final AccountRepository accountRepository;
    private final AdminRepository adminRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentDetailRepository appointmentDetailRepository;
    private final AppointmentScheduleRepository appointmentScheduleRepository;
    private final AppointmentServiceRepository appointmentServiceRepository;
    private final BarberRepository barberRepository;
    private final BarberLeaveRepository barberLeaveRepository;
    private final BarberScheduleRepository barberScheduleRepository;
    private final BarberServiceRepository barberServiceRepository;
    private final BookingHoldRepository bookingHoldRepository;
    private final BranchRepository branchRepository;
    private final BranchOpeningHourRepository branchOpeningHourRepository;
    private final BranchScheduleRepository branchScheduleRepository;
    private final PaymentRepository paymentRepository;
    private final ScheduleTemplateRepository scheduleTemplateRepository;
    private final ServiceRepository serviceRepository;
    private final ServiceStageRepository serviceStageRepository;

    private static final int BOOKING_DAYS = 14;
    private static final int HOLD_MINUTES = 15;
    private static final int SLOT_MINUTES = 30;

    private final Clock clock;
    private final BranchDailyRosterRepository dailyRosterRepository;

    @Transactional
    @Override
    public ScheduleAvailabilityDto getAvailableSlots(Long branchId, Long barberId, LocalDate date, int durationMinutes) {
        return getAvailableSlots(new ScheduleRequests.SlotQuery(branchId,barberId,date,durationMinutes,null));
    }

    @Transactional
    @Override
    public ScheduleAvailabilityDto getAvailableSlots(ScheduleRequests.SlotQuery input) {
        Long branchId=input.branchId(),barberId=input.barberId();
        LocalDate date=input.date();int durationMinutes=input.durationMinutes();
        if (date==null || durationMinutes<=0) throw new ScheduleException("Ngày và thời lượng phải hợp lệ.");
        var barber=lockBarberDto(barberId);
        var branch=getBranchDto(barber.getBranchId());
        if (!branch.getId().equals(branchId)) throw new ScheduleException("Thợ không thuộc chi nhánh đã chọn.");
        ZoneId zone=ZoneId.of(branch.getTimezone());
        var now=OffsetDateTime.now(clock);
        var last=now.plusDays(BOOKING_DAYS);
        if (date.isBefore(now.atZoneSameInstant(zone).toLocalDate()) || date.isAfter(last.atZoneSameInstant(zone).toLocalDate()))
            throw new ScheduleException("Chỉ được đặt trước tối đa 14 ngày và không chọn ngày đã qua.");
        if (!active(barber)) return new ScheduleAvailabilityDto(barberId,zone.getId(),"INACTIVE",List.of());
        expireBookingHolds(branchId);
        materialize(barber,date,date);
        var day=new TimeRange(date.atStartOfDay(zone).toOffsetDateTime(),date.plusDays(1).atStartOfDay(zone).toOffsetDateTime());
        var free=free(barber,day,input.excludingDetailId());
        var slots=new ArrayList<ScheduleAvailabilityDto.Slot>();
        // Grid anchored to local midnight: 09:00, 09:30, ...; duration need not be a multiple of 30.
        for (var local=date.atStartOfDay();local.toLocalDate().equals(date);local=local.plusMinutes(SLOT_MINUTES)) {
            var start=local.atZone(zone).toOffsetDateTime();
            if (start.isBefore(now) || start.isAfter(last)) continue;
            var range=new TimeRange(start,start.plusMinutes(durationMinutes));
            if (free.stream().anyMatch(r -> r.contains(range))) slots.add(new ScheduleAvailabilityDto.Slot(range.start(),range.end()));
        }
        String reason=slots.isEmpty() ? (barberScheduleRepository.findActiveInRange(barberId, day.start(), day.end()).stream().map(BarberScheduleDto::convertToDto).noneMatch(s -> "WORKING".equals(s.getType()))
                ? "DAY_OFF" : "NO_SLOTS") : "AVAILABLE";
        return new ScheduleAvailabilityDto(barberId,zone.getId(),reason,List.copyOf(slots));
    }

    @Override
    @Transactional
    public boolean isBookingIntervalAvailable(ScheduleRequests.AvailabilityCheck input) {
        return isBookingIntervalAvailable(input, false);
    }

    @Override
    @Transactional
    public boolean isBookingIntervalAvailable(ScheduleRequests.AvailabilityCheck input, boolean dutySubstitution) {
        var barber=lockBarberDto(input.barberId());
        if (!barber.getBranchId().equals(input.branchId())) return false;
        // A normal unavailable slot must not mark the caller's booking transaction rollback-only.
        try {
            requireAvailable(input.barberId(),new TimeRange(input.start(),input.end()),input.excludingDetailId(),true,dutySubstitution);
            return true;
        } catch (ScheduleException ex) {
            return false;
        }
    }

    private void requireAvailable(Long barberId, TimeRange desired, Long excludingDetailId, boolean requireGrid,
                                  boolean dutySubstitution) {
        var barber=lockBarberDto(barberId);
        var now=OffsetDateTime.now(clock);
        var local=desired.start().atZoneSameInstant(ZoneId.of(getBranchDto(barber.getBranchId()).getTimezone()));
        if (!active(barber) || desired.start().isBefore(now) || desired.start().isAfter(now.plusDays(BOOKING_DAYS)))
            throw new ScheduleException("Thợ ngừng hoạt động hoặc thời gian ngoài khoảng đặt trước 14 ngày.");
        if ((requireGrid && local.getMinute()%SLOT_MINUTES!=0) || local.getSecond()!=0 || local.getNano()!=0)
            throw new ScheduleException("Giờ bắt đầu phải theo bước 30 phút.");
        expireBookingHolds(barber.getBranchId());
        materialize(barber,local.toLocalDate(),desired.end().atZoneSameInstant(local.getZone()).toLocalDate());
        if (free(barber,desired,excludingDetailId,dutySubstitution).stream().noneMatch(r -> r.contains(desired)))
            throw new ScheduleException("Khoảng giờ không còn khả dụng. Vui lòng chọn lại.");
    }

    private List<TimeRange> free(BarberDto barber, TimeRange query, Long excludingDetailId) {
        return free(barber, query, excludingDetailId, false);
    }

    private List<TimeRange> free(BarberDto barber, TimeRange query, Long excludingDetailId, boolean dutySubstitution) {
        var hours=effectiveHours(barber.getBranchId(),query);
        var calendar=barberScheduleRepository.findActiveInRange(barber.getId(), query.start(), query.end()).stream().map(BarberScheduleDto::convertToDto).toList();
        var open=hours.stream().filter(s -> "OPEN".equals(s.getType())).map(TimeRange::from).toList();
        var working=calendar.stream().filter(s -> "WORKING".equals(s.getType())).map(TimeRange::from).toList();
        var blocked=new ArrayList<>(hours.stream().filter(s -> "CLOSED".equals(s.getType())).map(TimeRange::from).toList());
        calendar.stream().filter(s -> !"WORKING".equals(s.getType()))
                .filter(s -> excludingDetailId==null || s.getAppointmentDetailId()==null || !excludingDetailId.equals(s.getAppointmentDetailId()))
                .map(TimeRange::from).forEach(blocked::add);
        var zone = ZoneId.of(getBranchDto(barber.getBranchId()).getTimezone());
        var from = query.start().atZoneSameInstant(zone).toLocalDate();
        var to = query.end().minusNanos(1).atZoneSameInstant(zone).toLocalDate();
        if (!dutySubstitution) {
            dailyRosters(barber.getBranchId(), from, to).stream().filter(roster -> !roster.includes(barber.getId()))
                    .map(roster -> days(roster.getDate(), roster.getDate(), zone.getId())).forEach(blocked::add);
        }
        return TimeRange.available(open,working,blocked);
    }

    @Override
    @Transactional
    public List<DailyRosterView> assignDailyRosters(ScheduleRequests.DailyRoster request) {
        var branch = branchRepository.findByIdForUpdate(request.branchId()).orElseThrow(() -> new ScheduleException("Không tìm thấy chi nhánh."));
        days(request.from(), request.to(), branch.getTimezone());
        var now = OffsetDateTime.now(clock);
        var today = now.atZoneSameInstant(ZoneId.of(branch.getTimezone())).toLocalDate();
        if (!"ACTIVE".equals(branch.getStatus()) || request.from().isBefore(today)) {
            throw new ScheduleException("Chỉ phân trực từ hôm nay tại chi nhánh đang hoạt động.");
        }
        expireBookingHolds(branch.getId());
        var barbers = barberRepository.findByBranchIdAndStatusOrderByIdAsc(branch.getId(), "ACTIVE").stream()
                .filter(b -> "ACTIVE".equals(b.getAccount().getStatus())).toList();
        var existing = dailyRosters(branch.getId(), request.from(), request.to()).stream()
                .collect(Collectors.toMap(BranchDailyRoster::getDate, Function.identity()));
        Map<Long, Integer> shiftCounts = new HashMap<>();
        var result = new ArrayList<DailyRosterView>();

        for (var day = request.from(); !day.isAfter(request.to()); day = day.plusDays(1)) {
            var range = days(day, day, branch.getTimezone());
            var hours = effectiveHours(branch.getId(), range);
            var open = hours.stream().filter(h -> "OPEN".equals(h.getType())).map(TimeRange::from).toList();
            var closed = hours.stream().filter(h -> "CLOSED".equals(h.getType())).map(TimeRange::from).toList();
            var bookings = barberScheduleRepository.findActiveBookingsForBranch(branch.getId(), range.start(), range.end());
            var bookedBarberIds = bookings.stream().map(b -> b.getBarber().getId()).collect(Collectors.toSet());
            var eligible = new ArrayList<Barber>();
            for (var barber : barbers) {
                materialize(BarberDto.convertToDto(barber), day, day);
                var calendar = barberScheduleRepository.findActiveInRange(barber.getId(), range.start(), range.end()).stream().map(BarberScheduleDto::convertToDto).toList();
                var working = calendar.stream().filter(s -> "WORKING".equals(s.getType())).map(TimeRange::from).toList();
                var blocked = new ArrayList<>(closed);
                calendar.stream().filter(s -> !Set.of("WORKING", "BOOKING").contains(s.getType()))
                        .map(TimeRange::from).forEach(blocked::add);
                var available = TimeRange.available(open, working, blocked);
                if (available.stream().anyMatch(slot -> slot.end().isAfter(now)) || bookedBarberIds.contains(barber.getId())) {
                    eligible.add(barber);
                }
            }
            if (bookedBarberIds.size() > 2 || eligible.stream().filter(b -> bookedBarberIds.contains(b.getId())).count() < bookedBarberIds.size()) {
                throw new ScheduleException("Lịch hẹn ngày " + day + " cần được điều phối trước khi phân trực.",
                        bookings.stream().map(s -> s.getAppointmentDetail().getId()).distinct().toList());
            }
            if (eligible.size() < 2) throw new ScheduleException("Ngày " + day + " không đủ 2 thợ có ca làm khả dụng.");

            var roster = existing.get(day);
            eligible.sort(Comparator.comparing((Barber b) -> !bookedBarberIds.contains(b.getId()))
                    .thenComparing(b -> roster == null || !roster.includes(b.getId()))
                    .thenComparingInt(b -> shiftCounts.getOrDefault(b.getId(), 0))
                    .thenComparing(Barber::getId));
            var assignment = roster == null ? new BranchDailyRoster() : roster;
            assignment.setBranch(branch);
            assignment.setDate(day);
            assignment.setFirstBarber(eligible.get(0));
            assignment.setSecondBarber(eligible.get(1));
            if (roster == null) dailyRosterRepository.save(assignment);
            eligible.subList(0, 2).forEach(b -> shiftCounts.merge(b.getId(), 1, Integer::sum));
            result.add(dailyRosterView(assignment));
        }
        return result;
    }

    @Override
    public List<DailyRosterView> getDailyRosters(Long branchId, LocalDate from, LocalDate to) {
        days(from, to, getBranchDto(branchId).getTimezone());
        return dailyRosters(branchId, from, to).stream().map(this::dailyRosterView).toList();
    }

    @Override
    public boolean isDutySubstitution(Long branchId, LocalDate date, Long outgoingId, Long replacementId) {
        return dailyRosters(branchId, date, date).stream()
                .anyMatch(roster -> roster.includes(outgoingId) && !roster.includes(replacementId));
    }

    @Override
    @Transactional
    public DailyRosterView replaceDailyRosterBarber(ScheduleRequests.DutyReplacement request) {
        var branch = branchRepository.findByIdForUpdate(request.branchId())
                .orElseThrow(() -> new ScheduleException("Không tìm thấy chi nhánh."));
        var now = OffsetDateTime.now(clock);
        var day = request.date();
        if (!"ACTIVE".equals(branch.getStatus())
                || day.isBefore(now.atZoneSameInstant(ZoneId.of(branch.getTimezone())).toLocalDate())) {
            throw new ScheduleException("Chỉ thay thợ trực từ hôm nay tại chi nhánh đang hoạt động.");
        }
        var roster = dailyRosters(branch.getId(), day, day).stream().findFirst()
                .orElseThrow(() -> new ScheduleException("Ngày này chưa phân hai thợ trực."));
        if (!roster.includes(request.outgoingBarberId()) || roster.includes(request.replacementBarberId())) {
            throw new ScheduleException("Chọn một thợ đang trực và một thợ thay thế ngoài danh sách.");
        }
        var replacement = lockBarberDto(request.replacementBarberId());
        if (!branch.getId().equals(replacement.getBranchId()) || !active(replacement)) {
            throw new ScheduleException("Thợ thay thế phải đang hoạt động tại cùng chi nhánh.");
        }
        expireBookingHolds(branch.getId());
        var range = days(day, day, branch.getTimezone());
        var conflicts = barberScheduleRepository.findActiveBookingsForBranch(branch.getId(), range.start(), range.end())
                .stream().filter(s -> List.of("PENDING", "CONFIRMED", "IN_PROGRESS").contains(s.getAppointmentDetail().getStatus()))
                .filter(s -> s.getBarber().getId().equals(request.outgoingBarberId())
                        || (!roster.includes(s.getBarber().getId()) && !s.getBarber().getId().equals(replacement.getId())))
                .map(s -> s.getAppointmentDetail().getId()).distinct().toList();
        if (!conflicts.isEmpty()) {
            throw new ScheduleException("Cần xử lý hết lịch còn hiệu lực của thợ rời ca và lịch giao cho thợ dự phòng khác.", conflicts);
        }
        materialize(replacement, day, day);
        if (free(replacement, range, null, true).stream().noneMatch(slot -> slot.end().isAfter(now))) {
            // Existing appointments can fill the replacement's entire working window.
            var bookings = barberScheduleRepository.findActiveBookingsForBranch(branch.getId(), range.start(), range.end());
            if (bookings.stream().noneMatch(s -> s.getBarber().getId().equals(replacement.getId())
                    && s.getEndsAt().isAfter(now) && List.of("PENDING", "CONFIRMED", "IN_PROGRESS").contains(s.getAppointmentDetail().getStatus()))) {
                throw new ScheduleException("Thợ thay thế không còn ca làm khả dụng trong ngày này.");
            }
        }
        var barber = barberRepository.getReferenceById(replacement.getId());
        if (roster.getFirstBarber().getId().equals(request.outgoingBarberId())) {
            roster.setFirstBarber(barber);
        } else {
            roster.setSecondBarber(barber);
        }
        return dailyRosterView(roster);
    }

    private List<BranchDailyRoster> dailyRosters(Long branchId, LocalDate from, LocalDate to) {
        return dailyRosterRepository.findByBranchIdAndDateBetweenOrderByDate(branchId, from, to);
    }

    private DailyRosterView dailyRosterView(BranchDailyRoster roster) {
        return new DailyRosterView(roster.getDate(), List.of(roster.getFirstBarber().getAccount().getFullName(),
                roster.getSecondBarber().getAccount().getFullName()),
                List.of(roster.getFirstBarber().getId(), roster.getSecondBarber().getId()));
    }

    /** Caller holds branch/barber locks. Expands only the dates actually requested. */
    private void materialize(BarberDto barber, LocalDate from, LocalDate to) {
        ZoneId zone=ZoneId.of(getBranchDto(barber.getBranchId()).getTimezone());
        var templates=scheduleTemplateRepository.findActiveInRange(barber.getId(), from, to).stream().map(ScheduleTemplateDto::convertToDto).toList();
        for (var date=from;!date.isAfter(to);date=date.plusDays(1)) for (var t:templates) {
            if (t.getDayOfWeek()!=date.getDayOfWeek().getValue() || date.isBefore(t.getEffectiveFrom())
                    || (t.getEffectiveTo()!=null && date.isAfter(t.getEffectiveTo()))) continue;
            var start=date.atTime(t.getStartsLocal()).atZone(zone).toOffsetDateTime();
            var end=date.atTime(t.getEndsLocal()).atZone(zone).toOffsetDateTime();
            if (!barberScheduleRepository.findByTemplateAndStart(t.getId(), start).stream().map(BarberScheduleDto::convertToDto).toList().isEmpty()) continue;
            var entry=new BarberScheduleDto(); entry.setBarberId(barber.getId()); entry.setScheduleTemplateId(t.getId());
            entry.setStartsAt(start); entry.setEndsAt(end); entry.setType(t.getType()); entry.setStatus("ACTIVE");
            entry.setCreatedAt(OffsetDateTime.now(clock)); entry.setUpdatedAt(entry.getCreatedAt()); BarberScheduleDto.convertToDto(barberScheduleRepository.save(entry.convertToEntity(entityManager)));
        }
        entityManager.flush();
    }

    private boolean active(BarberDto b) {
        return "ACTIVE".equals(b.getStatus()) && "ACTIVE".equals(getAccountDto(b.getId()).getStatus())
                && "ACTIVE".equals(getBranchDto(b.getBranchId()).getStatus());
    }

    @Transactional
    @Override
    public BranchDto saveBranch(Long id, ScheduleRequests.BranchInput input) {
        ZoneId.of(input.timezone());
        var now=OffsetDateTime.now(clock);
        var b=id==null ? new BranchDto() : BranchDto.convertToDto(branchRepository.findByIdForUpdate(id).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")));
        if (id!=null && !b.getTimezone().equals(input.timezone()))
            throw new ScheduleException("Không đổi timezone chi nhánh hiện có để bảo toàn lịch sử; hãy tạo chi nhánh với timezone đúng.");
        b.setName(input.name()); b.setAddress(input.address()); b.setPhone(input.phone()); b.setEmail(input.email());
        b.setTimezone(input.timezone()); b.setCancellationNoticeMinutes(input.cancellationNoticeMinutes()); b.setUpdatedAt(now);
        if (id==null) { b.setStatus("ACTIVE"); b.setCreatedAt(now); }
        return BranchDto.convertToDto(branchRepository.save(b.convertToEntity()));
    }
    @Transactional
    @Override
    public BranchDto changeBranchStatus(Long id, ScheduleRequests.BranchStatus input) {
        if (input==null || input.status()==null || !List.of("ACTIVE","INACTIVE").contains(input.status()))
            throw new ScheduleException("Trạng thái chi nhánh không hợp lệ.");
        var branch=BranchDto.convertToDto(branchRepository.findByIdForUpdate(id).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")));
        if ("INACTIVE".equals(input.status())) {
            expireBookingHolds(id);
            var affected=appointmentDetailRepository.findLiveForBranch(id, OffsetDateTime.now(clock)).stream().map(AppointmentDetailDto::convertToDto).toList();
            if (!affected.isEmpty()) throw new ScheduleException("Cần điều phối các lịch hẹn trước khi ngừng hoạt động chi nhánh.",
                    affected.stream().map(AppointmentDetailDto::getId).toList());
        }
        branch.setStatus(input.status()); branch.setUpdatedAt(OffsetDateTime.now(clock));
        return BranchDto.convertToDto(branchRepository.save(branch.convertToEntity()));
    }

    @Override
    public List<BranchOpeningHourDto> getWeeklyHours(Long branchId) {
        return branchOpeningHourRepository.findHistoryByBranch(branchId).stream().map(BranchOpeningHourDto::convertToDto).toList();
    }

    @Override
    @Transactional
    public void saveWeeklyHours(ScheduleRequests.WeeklyHours input) {
        var branch=BranchDto.convertToDto(branchRepository.findByIdForUpdate(input.branchId()).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")));
        var zone=ZoneId.of(branch.getTimezone());var now=OffsetDateTime.now(clock);
        var selected=new HashSet<>(input.daysOfWeek());
        if (selected.isEmpty() || selected.stream().anyMatch(d->d==null || d<1 || d>7)
                || !input.opensAt().isBefore(input.closesAt()))
            throw new ScheduleException("Chọn ít nhất một thứ và giờ mở cửa phải trước giờ đóng cửa.");
        if (input.effectiveFrom().isBefore(now.atZoneSameInstant(zone).toLocalDate())
                || selected.contains(input.effectiveFrom().getDayOfWeek().getValue())
                && input.effectiveFrom().atTime(input.opensAt()).atZone(zone).toInstant().isBefore(now.toInstant()))
            throw new ScheduleException("Không thay giờ đã qua. Hãy chọn ngày hiệu lực trong tương lai.");
        for (var old:getWeeklyHours(branch.getId())) {
            if (!"ACTIVE".equals(old.getStatus()) || !selected.contains(old.getDayOfWeek())
                    || old.getEffectiveTo()!=null && old.getEffectiveTo().isBefore(input.effectiveFrom())) continue;
            if (!old.getEffectiveFrom().isBefore(input.effectiveFrom())) old.setStatus("CANCELLED");
            else old.setEffectiveTo(input.effectiveFrom().minusDays(1));
            BranchOpeningHourDto.convertToDto(branchOpeningHourRepository.save(old.convertToEntity(entityManager)));
        }
        for (int weekday:selected) {
            var rule=new BranchOpeningHourDto();rule.setBranchId(branch.getId());rule.setDayOfWeek(weekday);
            rule.setOpensAt(input.opensAt());rule.setClosesAt(input.closesAt());rule.setEffectiveFrom(input.effectiveFrom());
            rule.setStatus("ACTIVE");rule.setCreatedAt(now);
            BranchOpeningHourDto.convertToDto(branchOpeningHourRepository.save(rule.convertToEntity(entityManager)));
        }
        entityManager.flush();
        // Weekly patterns are constant between these boundaries; inspect one week at every change.
        var boundaries=new TreeSet<LocalDate>();boundaries.add(input.effectiveFrom());
        for (var rule:getWeeklyHours(branch.getId())) if ("ACTIVE".equals(rule.getStatus())) {
            boundaries.add(rule.getEffectiveFrom());
            if (rule.getEffectiveTo()!=null) boundaries.add(rule.getEffectiveTo().plusDays(1));
        }
        for (var template:scheduleTemplateRepository.findActiveForBranch(branch.getId()).stream().map(ScheduleTemplateDto::convertToDto).toList()) {
            boundaries.add(template.getEffectiveFrom());
            if (template.getEffectiveTo()!=null) boundaries.add(template.getEffectiveTo().plusDays(1));
        }
        var cutoff=input.effectiveFrom().atStartOfDay(zone).toOffsetDateTime();
        for (var entry:branchScheduleRepository.findActiveAfter(branch.getId(), cutoff).stream().map(BranchScheduleDto::convertToDto).toList()) {
            boundaries.add(entry.getStartsAt().atZoneSameInstant(zone).toLocalDate());
            boundaries.add(entry.getEndsAt().atZoneSameInstant(zone).toLocalDate());
        }
        for (var entry:barberScheduleRepository.findActiveWorkingAndBookingsForBranchAfter(branch.getId(), cutoff).stream().map(BarberScheduleDto::convertToDto).toList()) {
            boundaries.add(entry.getStartsAt().atZoneSameInstant(zone).toLocalDate());
            boundaries.add(entry.getEndsAt().atZoneSameInstant(zone).toLocalDate());
        }
        var checked=new HashSet<LocalDate>();
        for (var boundary:boundaries) {
            var start=boundary.isBefore(input.effectiveFrom())?input.effectiveFrom():boundary;
            for (int i=0;i<7;i++) {
                var day=start.plusDays(i);
                if (selected.contains(day.getDayOfWeek().getValue()) && checked.add(day))
                    validateHours(branch,new TimeRange(day.atStartOfDay(zone).toOffsetDateTime(),day.plusDays(1).atStartOfDay(zone).toOffsetDateTime()));
            }
        }
    }

    private List<BranchScheduleDto> effectiveHours(Long branchId, TimeRange range) {
        var manual=branchScheduleRepository.findActiveSchedulesInRange(branchId, range.start(), range.end()).stream().map(BranchScheduleDto::convertToDto).toList();
        var zone=ZoneId.of(getBranchDto(branchId).getTimezone());
        var from=range.start().atZoneSameInstant(zone).toLocalDate();
        var to=range.end().atZoneSameInstant(zone).toLocalDate();
        var rules=branchOpeningHourRepository.findActiveInRange(branchId, from, to).stream().map(BranchOpeningHourDto::convertToDto).toList();
        if (rules.isEmpty()) return manual;
        var overrides=new ArrayList<TimeRange>();var result=new ArrayList<BranchScheduleDto>();
        for (var day=from;!day.isAfter(to);day=day.plusDays(1)) {
            final var date=day;
            var applicable=rules.stream().filter(h->h.getDayOfWeek()==date.getDayOfWeek().getValue()
                    && !date.isBefore(h.getEffectiveFrom()) && (h.getEffectiveTo()==null || !date.isAfter(h.getEffectiveTo()))).toList();
            if (applicable.isEmpty()) continue;
            overrides.add(new TimeRange(day.atStartOfDay(zone).toOffsetDateTime(),day.plusDays(1).atStartOfDay(zone).toOffsetDateTime()));
            for (var rule:applicable) {
                var entry=new BranchScheduleDto();entry.setBranchId(branchId);entry.setType("OPEN");entry.setStatus("ACTIVE");
                entry.setStartsAt(day.atTime(rule.getOpensAt()).atZone(zone).toOffsetDateTime());
                entry.setEndsAt(day.atTime(rule.getClosesAt()).atZone(zone).toOffsetDateTime());result.add(entry);
            }
        }
        for (var entry:manual) {
            if (!"OPEN".equals(entry.getType())) {result.add(entry);continue;}
            var original=TimeRange.from(entry);
            for (var part:TimeRange.available(List.of(original),List.of(original),overrides)) {
                var copy=new BranchScheduleDto();copy.setId(entry.getId());copy.setBranchId(branchId);copy.setType("OPEN");copy.setStatus("ACTIVE");
                copy.setStartsAt(part.start());copy.setEndsAt(part.end());result.add(copy);
            }
        }
        return result;
    }

    @Transactional
    @Override
    public BranchScheduleDto saveHours(Long id, ScheduleRequests.Hours input) {
        var branch=BranchDto.convertToDto(branchRepository.findByIdForUpdate(input.branchId()).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")));
        var zone=ZoneId.of(branch.getTimezone());
        var range=new TimeRange(input.start().atZone(zone).toOffsetDateTime(),input.end().atZone(zone).toOffsetDateTime());
        var now=OffsetDateTime.now(clock);
        if (range.start().isBefore(now)) throw new ScheduleException("Chỉ cấu hình khoảng giờ tương lai.");
        if (!List.of("OPEN","CLOSED").contains(input.type())) throw new ScheduleException("Loại giờ chi nhánh không hợp lệ.");
        var entry=id==null ? new BranchScheduleDto() : getBranchScheduleDto(id);
        if (id!=null && (!entry.getBranchId().equals(branch.getId()) || entry.getStartsAt().isBefore(now)))
            throw new ScheduleException("Không sửa lịch sử hoặc chuyển lịch sang chi nhánh khác.");
        TimeRange affected=id==null ? range : new TimeRange(entry.getStartsAt().isBefore(range.start()) ? entry.getStartsAt() : range.start(),
                entry.getEndsAt().isAfter(range.end()) ? entry.getEndsAt() : range.end());
        if (effectiveHours(branch.getId(),range).stream().anyMatch(s -> !Objects.equals(s.getId(),id) && s.getType().equals(input.type())))
            throw new ScheduleException("Các khoảng cùng loại của chi nhánh không được chồng nhau.");
        entry.setBranchId(branch.getId()); entry.setStartsAt(range.start()); entry.setEndsAt(range.end()); entry.setType(input.type());
        entry.setStatus("ACTIVE"); entry.setNote(input.note()); entry.setUpdatedAt(now);
        if (id==null) entry.setCreatedAt(now);
        entry=BranchScheduleDto.convertToDto(branchScheduleRepository.save(entry.convertToEntity(entityManager)));
        entityManager.flush();
        validateHours(branch,affected);
        return entry;
    }
    @Transactional
    @Override
    public void cancelHours(Long id) {
        var entry=getBranchScheduleDto(id);
        var branch=BranchDto.convertToDto(branchRepository.findByIdForUpdate(entry.getBranchId()).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu."))); entry=refreshDto(branchScheduleRepository.findById(id).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")), BranchScheduleDto::convertToDto);
        if (entry.getStartsAt().isBefore(OffsetDateTime.now(clock))) throw new ScheduleException("Không xóa lịch sử giờ mở cửa.");
        entry.setStatus("CANCELLED"); entry.setUpdatedAt(OffsetDateTime.now(clock)); BranchScheduleDto.convertToDto(branchScheduleRepository.save(entry.convertToEntity(entityManager))); entityManager.flush();
        validateHours(branch,TimeRange.from(entry));
    }
    private void validateHours(BranchDto branch, TimeRange affected) {
        expireBookingHolds(branch.getId());
        var hours=effectiveHours(branch.getId(),affected);
        var open=hours.stream().filter(s -> "OPEN".equals(s.getType())).map(TimeRange::from).toList();
        var closed=hours.stream().filter(s -> "CLOSED".equals(s.getType())).map(TimeRange::from).toList();
        var free=TimeRange.available(open,open,closed);
        ZoneId zone=ZoneId.of(branch.getTimezone());
        var from=affected.start().atZoneSameInstant(zone).toLocalDate();
        var to=affected.end().atZoneSameInstant(zone).toLocalDate();
        var barbers=barberRepository.findByBranchIdOrderByIdAsc(branch.getId()).stream().map(BarberDto::convertToDto).toList();
        for (var barber:barbers) {
            var entries=barberScheduleRepository.findActiveInRange(barber.getId(), affected.start(), affected.end()).stream().map(BarberScheduleDto::convertToDto).toList();
            conflict(entries.stream().filter(s -> "BOOKING".equals(s.getType()))
                    .filter(s -> free.stream().noneMatch(r -> r.contains(TimeRange.from(s)))).toList());
            // Check weekly templates too, even when no concrete calendar rows have been generated yet.
            var working=new ArrayList<>(entries.stream().filter(s -> "WORKING".equals(s.getType())).map(TimeRange::from).toList());
            for (var t:scheduleTemplateRepository.findActiveInRange(barber.getId(), from, to).stream().map(ScheduleTemplateDto::convertToDto).toList()) if ("WORKING".equals(t.getType())) {
                for (var d=from;!d.isAfter(to);d=d.plusDays(1)) {
                    if (t.getDayOfWeek()!=d.getDayOfWeek().getValue() || d.isBefore(t.getEffectiveFrom())
                            || t.getEffectiveTo()!=null && d.isAfter(t.getEffectiveTo())) continue;
                    var r=new TimeRange(d.atTime(t.getStartsLocal()).atZone(zone).toOffsetDateTime(),d.atTime(t.getEndsLocal()).atZone(zone).toOffsetDateTime());
                    if (r.overlaps(affected)) working.add(r);
                }
            }
            if (working.stream().anyMatch(w -> free.stream().noneMatch(r -> r.contains(w))))
                throw new ScheduleException("Thay đổi làm ca của thợ nằm ngoài giờ mở cửa. Điều chỉnh ca trước khi áp dụng.");
        }
    }
    @Transactional
    @Override
    public void addPersonal(ScheduleRequests.Personal input) {
        var barber=lockBarberDto(input.barberId());
        var zone=ZoneId.of(getBranchDto(barber.getBranchId()).getTimezone());
        var r=new TimeRange(input.start().atZone(zone).toOffsetDateTime(),input.end().atZone(zone).toOffsetDateTime());
        var now=OffsetDateTime.now(clock);
        if (r.start().isBefore(now)) throw new ScheduleException("Chỉ thêm lịch bận tương lai.");
        expireBookingHolds(barber.getBranchId());
        var calendar=barberScheduleRepository.findActiveInRange(barber.getId(), r.start(), r.end()).stream().map(BarberScheduleDto::convertToDto).toList();
        conflict(calendar.stream().filter(s -> "BOOKING".equals(s.getType())).toList());
        if (calendar.stream().anyMatch(s -> "PERSONAL".equals(s.getType()))) throw new ScheduleException("Khoảng PERSONAL bị chồng.");
        var s=new BarberScheduleDto(); s.setBarberId(barber.getId()); s.setStartsAt(r.start()); s.setEndsAt(r.end());
        s.setType("PERSONAL"); s.setStatus("ACTIVE"); s.setNote(input.note()); s.setCreatedAt(now); s.setUpdatedAt(now); BarberScheduleDto.convertToDto(barberScheduleRepository.save(s.convertToEntity(entityManager)));
    }
    @Transactional
    @Override
    public void cancelPersonal(Long id) {
        var s=BarberScheduleDto.convertToDto(barberScheduleRepository.findById(id).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu."))); lockBarberDto(s.getBarberId()); s=refreshDto(barberScheduleRepository.findById(id).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")), BarberScheduleDto::convertToDto);
        if (!"PERSONAL".equals(s.getType()) || s.getStartsAt().isBefore(OffsetDateTime.now(clock)))
            throw new ScheduleException("Chỉ hủy lịch PERSONAL chưa bắt đầu.");
        s.setStatus("CANCELLED"); s.setUpdatedAt(OffsetDateTime.now(clock)); BarberScheduleDto.convertToDto(barberScheduleRepository.save(s.convertToEntity(entityManager)));
    }

    @Transactional
    @Override
    public void replaceRoster(ScheduleRequests.Roster request) {
        var barber=lockBarberDto(request.barberId());
        ZoneId zone=ZoneId.of(getBranchDto(barber.getBranchId()).getTimezone());
        var now=OffsetDateTime.now(clock);
        if (request.effectiveFrom().isBefore(now.atZoneSameInstant(zone).toLocalDate())
                || request.effectiveTo().isBefore(request.effectiveFrom()))
            throw new ScheduleException("Ngày hiệu lực không được trong quá khứ; ngày kết thúc phải từ ngày bắt đầu.");
        validateWeekly(request.shifts());
        var from=request.effectiveFrom().atStartOfDay(zone).toOffsetDateTime();
        var old=barberScheduleRepository.findGeneratedAfter(barber.getId(), from).stream().map(BarberScheduleDto::convertToDto).toList();
        if (old.stream().anyMatch(s -> s.getStartsAt().isBefore(now)))
            throw new ScheduleException("Có ca đã bắt đầu trong ngày hiệu lực. Chọn từ ngày mai để giữ lịch sử.");
        expireBookingHolds(barber.getBranchId());
        var candidates=expand(request,zone);
        for (var r:candidates.get("WORKING")) {
            var hours=effectiveHours(barber.getBranchId(),r);
            var open=hours.stream().filter(s -> "OPEN".equals(s.getType())).map(TimeRange::from).toList();
            var closed=hours.stream().filter(s -> "CLOSED".equals(s.getType())).map(TimeRange::from).toList();
            if (TimeRange.available(open,List.of(r),closed).stream().noneMatch(x -> x.contains(r)))
                throw new ScheduleException("Ca ngày " + r.start().atZoneSameInstant(zone).toLocalDate() + " phải nằm trong giờ mở cửa. Cấu hình giờ chi nhánh trước.");
        }
        var bookings=barberScheduleRepository.findActiveBookingsAfter(barber.getId(), from).stream().map(BarberScheduleDto::convertToDto).toList();
        var free=TimeRange.available(candidates.get("WORKING"),candidates.get("WORKING"),candidates.get("BREAK"));
        conflict(bookings.stream().filter(s -> free.stream().noneMatch(r -> r.contains(TimeRange.from(s)))).toList());
        // Closing an old version preserves its original effectiveFrom and past generated rows.
        for (var t:scheduleTemplateRepository.findActiveInRange(barber.getId(), request.effectiveFrom(), LocalDate.of(9999,12,31)).stream().map(ScheduleTemplateDto::convertToDto).toList()) {
            if (t.getEffectiveFrom().isBefore(request.effectiveFrom())) t.setEffectiveTo(request.effectiveFrom().minusDays(1));
            else t.setStatus("INACTIVE");
            t.setUpdatedAt(now); ScheduleTemplateDto.convertToDto(scheduleTemplateRepository.save(t.convertToEntity(entityManager)));
        }
        for (var s:old) { s.setStatus("CANCELLED"); s.setUpdatedAt(now); BarberScheduleDto.convertToDto(barberScheduleRepository.save(s.convertToEntity(entityManager))); }
        for (var shift:request.shifts()) {
            var t=new ScheduleTemplateDto(); t.setBarberId(barber.getId()); t.setDayOfWeek((short)shift.dayOfWeek());
            t.setStartsLocal(shift.start()); t.setEndsLocal(shift.end()); t.setType(shift.type());
            t.setEffectiveFrom(request.effectiveFrom()); t.setEffectiveTo(request.effectiveTo());
            t.setStatus("ACTIVE"); t.setCreatedAt(now); t.setUpdatedAt(now); ScheduleTemplateDto.convertToDto(scheduleTemplateRepository.save(t.convertToEntity(entityManager)));
        }
    }

    private static void validateWeekly(List<ScheduleRequests.Shift> shifts) {
        for (var shift:shifts) {
            if (shift.dayOfWeek()<1 || shift.dayOfWeek()>7 || !List.of("WORKING","BREAK").contains(shift.type())
                    || !shift.start().isBefore(shift.end())) throw new ScheduleException("Ca phải bắt đầu trước khi kết thúc trong cùng ngày.");
            for (var other:shifts) if (other!=shift && other.dayOfWeek()==shift.dayOfWeek() && other.type().equals(shift.type())
                    && shift.start().isBefore(other.end()) && other.start().isBefore(shift.end()))
                throw new ScheduleException("Các khoảng cùng loại trong một ngày không được chồng nhau.");
            if ("BREAK".equals(shift.type()) && shifts.stream().noneMatch(w -> "WORKING".equals(w.type())
                    && w.dayOfWeek()==shift.dayOfWeek() && !w.start().isAfter(shift.start()) && !w.end().isBefore(shift.end())))
                throw new ScheduleException("BREAK phải nằm trong WORKING cùng ngày.");
        }
    }

    private Map<String,List<TimeRange>> expand(ScheduleRequests.Roster request, ZoneId zone) {
        Map<String,List<TimeRange>> result=new HashMap<>();
        result.put("WORKING",new ArrayList<>()); result.put("BREAK",new ArrayList<>());
        for (var date=request.effectiveFrom(); !date.isAfter(request.effectiveTo());date=date.plusDays(1))
            for (var s:request.shifts()) if (s.dayOfWeek()==date.getDayOfWeek().getValue())
                result.get(s.type()).add(new TimeRange(date.atTime(s.start()).atZone(zone).toOffsetDateTime(),
                        date.atTime(s.end()).atZone(zone).toOffsetDateTime()));
        return result;
    }

    private static void conflict(List<BarberScheduleDto> bookings) {
        if (!bookings.isEmpty()) throw new ScheduleException("Có booking bị ảnh hưởng. Xử lý qua chức năng điều phối lịch hẹn trước rồi thử lại.",
                bookings.stream().filter(s -> s.getAppointmentDetailId()!=null).map(s -> s.getAppointmentDetailId()).distinct().toList());
    }

    @Transactional
    @Override
    public BarberLeaveDto requestLeave(Long barberId, ScheduleRequests.Leave request) {
        var barber=lockBarberDto(barberId);
        var zone=ZoneId.of(getBranchDto(barber.getBranchId()).getTimezone());
        var r=new TimeRange(request.start().atZone(zone).toOffsetDateTime(),request.end().atZone(zone).toOffsetDateTime());
        var now=OffsetDateTime.now(clock);
        if (!r.end().isAfter(now)) throw new ScheduleException("Không nhận khoảng nghỉ đã kết thúc.");
        if (request.reason()==null || request.reason().isBlank()) throw new ScheduleException("Vui lòng nhập lý do nghỉ.");
        if ((barberId == null ? barberLeaveRepository.findAllByOrderByCreatedAtDesc() : barberLeaveRepository.findByBarberIdOrderByCreatedAtDesc(barberId)).stream().map(BarberLeaveDto::convertToDto).filter(l -> List.of("PENDING","APPROVED").contains(l.getStatus()))
                .anyMatch(l -> r.overlaps(new TimeRange(l.getStartsAt(),l.getEndsAt()))))
            throw new ScheduleException("Khoảng nghỉ chồng với đơn PENDING hoặc APPROVED.");
        var leave=new BarberLeaveDto(); leave.setBarberId(barber.getId()); leave.setStartsAt(r.start()); leave.setEndsAt(r.end());
        leave.setReason(request.reason()); leave.setStatus("PENDING"); leave.setCreatedAt(now); leave.setUpdatedAt(now);
        return BarberLeaveDto.convertToDto(barberLeaveRepository.save(leave.convertToEntity(entityManager)));
    }
    @Transactional
    @Override
    public void cancelPendingLeave(Long leaveId, Long barberId) {
        var leave = BarberLeaveDto.convertToDto(barberLeaveRepository.findById(leaveId)
                .orElseThrow(() -> new ScheduleException("Không tìm thấy đơn xin nghỉ.")));
        if (!barberId.equals(leave.getBarberId())) {
            throw new ScheduleException("Bạn chỉ có thể hủy đơn xin nghỉ của chính mình.");
        }
        lockBarberDto(barberId);
        leave = refreshDto(barberLeaveRepository.findById(leaveId)
                .orElseThrow(() -> new ScheduleException("Không tìm thấy đơn xin nghỉ.")), BarberLeaveDto::convertToDto);
        if (!"PENDING".equals(leave.getStatus())) {
            throw new ScheduleException("Chỉ có thể hủy đơn xin nghỉ đang chờ duyệt.");
        }
        leave.setStatus("CANCELLED");
        leave.setUpdatedAt(OffsetDateTime.now(clock));
        barberLeaveRepository.save(leave.convertToEntity(entityManager));
    }
    @Transactional
    @Override
    public void decideLeave(Long leaveId, Long adminId, ScheduleRequests.Decision request) {
        var leave=BarberLeaveDto.convertToDto(barberLeaveRepository.findById(leaveId).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")));
        var barber=lockBarberDto(leave.getBarberId());
        // Reload after obtaining the serialization lock to avoid acting on a stale decision.
        leave=refreshDto(barberLeaveRepository.findById(leaveId).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")), BarberLeaveDto::convertToDto);
        var now=OffsetDateTime.now(clock);
        if ("CANCELLED".equals(request.status())) {
            if (!List.of("PENDING","APPROVED").contains(leave.getStatus())) throw new ScheduleException("Đơn đã kết thúc xử lý.");
            if (!leave.getEndsAt().isAfter(now)) throw new ScheduleException("Không thu hồi kỳ nghỉ đã kết thúc.");
            for (var s:barberScheduleRepository.findActiveByLeave(leaveId).stream().map(BarberScheduleDto::convertToDto).toList()) {
                // Keep elapsed leave time in the calendar when revoking an ongoing leave.
                if (s.getStartsAt().isBefore(now)) s.setEndsAt(now);
                else s.setStatus("CANCELLED");
                s.setUpdatedAt(now); BarberScheduleDto.convertToDto(barberScheduleRepository.save(s.convertToEntity(entityManager)));
            }
        } else {
            if (!"PENDING".equals(leave.getStatus()) || !List.of("APPROVED","REJECTED").contains(request.status()))
                throw new ScheduleException("Chỉ được duyệt hoặc từ chối đơn PENDING.");
            if ("APPROVED".equals(request.status())) {
                if (!leave.getEndsAt().isAfter(now)) throw new ScheduleException("Khoảng nghỉ đã kết thúc.");
                expireBookingHolds(barber.getBranchId());
                var r=new TimeRange(leave.getStartsAt(),leave.getEndsAt());
                conflict(barberScheduleRepository.findActiveInRange(leave.getBarberId(), r.start(), r.end()).stream().map(BarberScheduleDto::convertToDto).filter(s -> "BOOKING".equals(s.getType())).toList());
                var s=new BarberScheduleDto(); s.setBarberId(leave.getBarberId()); s.setBarberLeaveId(leave.getId());
                s.setStartsAt(r.start()); s.setEndsAt(r.end()); s.setType("LEAVE"); s.setStatus("ACTIVE");
                s.setCreatedAt(now); s.setUpdatedAt(now); BarberScheduleDto.convertToDto(barberScheduleRepository.save(s.convertToEntity(entityManager)));
            }
        }
        leave.setStatus(request.status()); AdminDto.convertToDto(adminRepository.findById(adminId).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu."))); leave.setReviewedById(adminId);
        leave.setReviewedAt(now); leave.setDecisionNote(request.note()); leave.setUpdatedAt(now); BarberLeaveDto.convertToDto(barberLeaveRepository.save(leave.convertToEntity(entityManager)));
    }

    @Transactional
    @Override
    public BarberScheduleDto reserveBooking(Long detailId) {
        return reserveBooking(detailId, false);
    }

    @Transactional
    @Override
    public BarberScheduleDto reserveBooking(Long detailId, boolean dutySubstitution) {
        var detail=getAppointmentDetailDto(detailId);
        var barber=lockBarberDto(detail.getBarberId());
        var visit=getAppointmentScheduleDto(detail.getAppointmentScheduleId());
        var line=getAppointmentServiceDto(visit.getAppointmentServiceId());
        var appointment=getAppointmentDto(line.getAppointmentId());
        if (!appointment.getBranchId().equals(barber.getBranchId()))
            throw new ScheduleException("Thợ và lịch hẹn phải cùng chi nhánh.");
        if (!List.of("PENDING","CONFIRMED").contains(detail.getStatus()))
            throw new ScheduleException("Phân công không còn ở trạng thái nhận lịch.");
        if (!List.of("PENDING","CONFIRMED","CHECKED_IN","IN_PROGRESS").contains(appointment.getStatus())
                || !bookingHoldRepository.findExpiredForAppointment(appointment.getId()).stream().map(BookingHoldDto::convertToDto).toList().isEmpty())
            throw new ScheduleException("Lịch hẹn đã hủy hoặc hết hạn giữ chỗ. Hãy tạo lịch hẹn mới.");
        var range=new TimeRange(detail.getStartsAt(),detail.getEndsAt());
        // A sequential service can contain 45-minute stages. Its internal boundary is not a new
        // customer-selected start: allow it only immediately after an already reserved stage.
        var previous=barberScheduleRepository.findPreviousBooking(detail.getBarberId(), detailId, range.start(), appointment.getId()).stream().map(BarberScheduleDto::convertToDto).toList();
        requireAvailable(detail.getBarberId(),range,detailId,previous.isEmpty(),dutySubstitution);
        // Availability may have expired this appointment's unpaid hold inside the same transaction.
        var current=getAppointmentDetailDto(detailId);
        if (!List.of("PENDING","CONFIRMED").contains(current.getStatus()))
            throw new ScheduleException("Giữ chỗ đã hết hiệu lực. Hãy tạo lịch hẹn mới.");
        var existing=barberScheduleRepository.findByAppointmentDetailId(detailId).stream().map(BarberScheduleDto::convertToDto).toList();
        var s=existing.isEmpty() ? new BarberScheduleDto() : existing.getFirst();
        s.setBarberId(detail.getBarberId()); s.setAppointmentDetailId(detail.getId()); s.setStartsAt(range.start()); s.setEndsAt(range.end());
        s.setType("BOOKING"); s.setStatus("ACTIVE"); s.setUpdatedAt(OffsetDateTime.now(clock));
        if (existing.isEmpty()) s.setCreatedAt(s.getUpdatedAt());
        var saved=BarberScheduleDto.convertToDto(barberScheduleRepository.save(s.convertToEntity(entityManager)));
        entityManager.flush(); return saved;
    }
    @Transactional
    @Override
    public void releaseBooking(Long detailId) {
        var detail=getAppointmentDetailDto(detailId); var barber=lockBarberDto(detail.getBarberId());
        if (!List.of("CANCELLED","REJECTED").contains(detail.getStatus()))
            throw new ScheduleException("Chỉ nhả phân công đã hủy hoặc bị từ chối.");
        for (var s:barberScheduleRepository.findByAppointmentDetailId(detailId).stream().map(BarberScheduleDto::convertToDto).toList()) {
            s.setStatus("CANCELLED"); s.setUpdatedAt(OffsetDateTime.now(clock)); BarberScheduleDto.convertToDto(barberScheduleRepository.save(s.convertToEntity(entityManager)));
        }
    }

    /** TV4 calls within the same transaction that saves appointment + BOOKING rows. */
    @Transactional
    @Override
    public BookingHoldDto createBookingHold(Long appointmentId, BigDecimal requiredAmount) {
        var appointment=getAppointmentDto(appointmentId);
        BranchDto.convertToDto(branchRepository.findByIdForUpdate(appointment.getBranchId()).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")));
        var existing=bookingHoldRepository.findByAppointmentId(appointmentId).stream().map(BookingHoldDto::convertToDto).toList();
        if (!existing.isEmpty()) return existing.getFirst(); // retries never extend expiry
        appointment=refreshDto(appointmentRepository.findById(appointmentId).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")), AppointmentDto::convertToDto);
        if (!"PENDING".equals(appointment.getStatus()) || requiredAmount==null || requiredAmount.signum()<=0)
            throw new ScheduleException("Chỉ tạo giữ chỗ cho lịch PENDING cần thanh toán số tiền dương.");
        // Match NUMERIC(14,2) without silently rounding the amount required to confirm a booking.
        if (requiredAmount.stripTrailingZeros().scale()>2
                || requiredAmount.compareTo(new BigDecimal("999999999999.99"))>0)
            throw new ScheduleException("Số tiền cọc phải có tối đa 12 chữ số phần nguyên và 2 chữ số thập phân.");
        var invoiceTotal = appointmentServiceRepository.sumInvoiceTotals(List.of(appointmentId)).stream()
                .map(AppointmentServiceRepository.InvoiceTotal::getTotal)
                .findFirst().orElseThrow(() -> new ScheduleException("Lịch hẹn chưa có dịch vụ để tính tiền cọc."));
        var now=OffsetDateTime.now(clock);
        var hold=new BookingHoldDto();
        hold.setAppointmentId(appointment.getId());
        hold.setRequiredAmount((invoiceTotal.signum() == 0 ? requiredAmount : requiredAmount.min(invoiceTotal)).setScale(2));
        hold.setCreatedAt(now); hold.setExpiresAt(now.plusMinutes(HOLD_MINUTES)); hold.setStatus("WAITING");
        if (invoiceTotal.signum() == 0) {
            confirmPaidBooking(appointmentId, now);
            // The waived hold keeps the requested amount for audit, as with a price change to zero.
            hold.setStatus("WAIVED");
            hold.setResolvedAt(now);
        }
        return BookingHoldDto.convertToDto(bookingHoldRepository.save(hold.convertToEntity(entityManager)));
    }

    /** TV5 calls after persisting successful payments, using the same branch lock/transaction. */
    @Transactional
    @Override
    public void paymentRecorded(Long appointmentId) {
        var appointment=getAppointmentDto(appointmentId);
        BranchDto.convertToDto(branchRepository.findByIdForUpdate(appointment.getBranchId()).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")));
        var hold = bookingHoldRepository.findByAppointmentId(appointmentId).orElse(null);
        if (hold == null || !"WAITING".equals(hold.getStatus())) return;
        var now = OffsetDateTime.now(clock);
        // Holds created by earlier versions may still ask for more than the invoice.
        appointmentServiceRepository.sumInvoiceTotals(List.of(appointmentId)).stream()
                .map(AppointmentServiceRepository.InvoiceTotal::getTotal)
                .filter(total -> total.signum() > 0 && total.compareTo(hold.getRequiredAmount()) < 0)
                .findFirst().ifPresent(hold::setRequiredAmount);
        entityManager.flush();
        resolve(BookingHoldDto.convertToDto(hold), now);
    }

    @Override
    @Transactional
    public void adjustUnpaidInvoiceHold(Long holdId, BigDecimal invoiceTotal) {
        var hold = bookingHoldRepository.findById(holdId).orElseThrow(() -> new ScheduleException("Không tìm thấy giữ chỗ."));
        branchRepository.findByIdForUpdate(hold.getAppointment().getBranch().getId()).orElseThrow(() -> new ScheduleException("Không tìm thấy chi nhánh."));
        entityManager.refresh(hold);
        if (!"WAITING".equals(hold.getStatus())) return;
        var now = OffsetDateTime.now(clock);
        if (!now.isBefore(hold.getExpiresAt())) {
            resolve(BookingHoldDto.convertToDto(hold), now);
        } else if (invoiceTotal.signum() == 0) {
            confirmPaidBooking(hold.getAppointment().getId(), now);
            hold.setStatus("WAIVED");
            hold.setResolvedAt(now);
        } else if (invoiceTotal.compareTo(hold.getRequiredAmount()) < 0) {
            hold.setRequiredAmount(invoiceTotal);
        }
    }

    @Transactional
    @Override
    public void expireBookingHolds(Long branchId) {
        BranchDto.convertToDto(branchRepository.findByIdForUpdate(branchId).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")));
        var now=OffsetDateTime.now(clock);
        for (var hold:bookingHoldRepository.findWaitingForBranch(branchId).stream().map(BookingHoldDto::convertToDto).toList())
            resolve(hold,now);
    }

    private void resolve(BookingHoldDto hold, OffsetDateTime now) {
        hold=refreshDto(bookingHoldRepository.findById(hold.getId()).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")), BookingHoldDto::convertToDto);
        if (!"WAITING".equals(hold.getStatus())) return;
        // On-time collections still count when cleanup runs later, less any completed refunds.
        var collections = paymentRepository.findOnTimeCollections(hold.getAppointmentId(), hold.getCreatedAt(), hold.getExpiresAt(), now);
        BigDecimal paid = paymentRepository.netCollected(collections, now);
        if (paid.compareTo(hold.getRequiredAmount())>=0) {
            confirmPaidBooking(hold.getAppointmentId(),now);
            hold.setStatus("PAID"); hold.setResolvedAt(now); BookingHoldDto.convertToDto(bookingHoldRepository.save(hold.convertToEntity(entityManager))); return;
        }
        if (now.isBefore(hold.getExpiresAt())) return;
        // Never cancel started/completed work. Such a transition must settle the hold first.
        var details=appointmentDetailRepository.findForAppointment(hold.getAppointmentId()).stream().map(AppointmentDetailDto::convertToDto).toList();
        if (details.stream().anyMatch(d -> List.of("IN_PROGRESS","COMPLETED").contains(d.getStatus()))) return;
        hold.setStatus("EXPIRED"); hold.setResolvedAt(now); BookingHoldDto.convertToDto(bookingHoldRepository.save(hold.convertToEntity(entityManager)));
        for (var s:barberScheduleRepository.findActiveBookingsForAppointment(hold.getAppointmentId()).stream().map(BarberScheduleDto::convertToDto).toList()) {
            s.setStatus("CANCELLED"); s.setUpdatedAt(now); BarberScheduleDto.convertToDto(barberScheduleRepository.save(s.convertToEntity(entityManager)));
        }
        for (var d:details) { if (List.of("PENDING","CONFIRMED").contains(d.getStatus())) {
            d.setStatus("CANCELLED"); d.setUpdatedAt(now); AppointmentDetailDto.convertToDto(appointmentDetailRepository.save(d.convertToEntity(entityManager)));
        }}
        for (var s:appointmentScheduleRepository.findForAppointment(hold.getAppointmentId()).stream().map(AppointmentScheduleDto::convertToDto).toList()) {
            if (List.of("PENDING","CONFIRMED").contains(s.getStatus())) { s.setStatus("CANCELLED"); s.setUpdatedAt(now); AppointmentScheduleDto.convertToDto(appointmentScheduleRepository.save(s.convertToEntity(entityManager))); }
        }
        for (var line:appointmentServiceRepository.findForAppointment(hold.getAppointmentId()).stream().map(AppointmentServiceDto::convertToDto).toList()) {
            if (List.of("PENDING","CONFIRMED").contains(line.getStatus())) { line.setStatus("CANCELLED"); line.setUpdatedAt(now); AppointmentServiceDto.convertToDto(appointmentServiceRepository.save(line.convertToEntity(entityManager))); }
        }
        var a=getAppointmentDto(hold.getAppointmentId());
        if (List.of("PENDING","CONFIRMED").contains(a.getStatus())) {
            a.setStatus("CANCELLED"); a.setCancelledAt(now); a.setUpdatedAt(now);
            a.setCancellationReason("Hết 15 phút giữ chỗ chờ thanh toán."); AppointmentDto.convertToDto(appointmentRepository.save(a.convertToEntity(entityManager)));
        }
    }

    /** F19: payment confirms the existing reservation; a barber never accepts it manually. */
    private void confirmPaidBooking(Long appointmentId, OffsetDateTime now) {
        var appointment=refreshDto(appointmentRepository.findById(appointmentId).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")), AppointmentDto::convertToDto);
        // Money received for a cancelled/finished appointment must be reconciled by TV5.
        // Never turn such an appointment back into a live booking.
        if (!List.of("PENDING","CONFIRMED").contains(appointment.getStatus())) return;
        var lines=appointmentServiceRepository.findForAppointment(appointmentId).stream().map(AppointmentServiceDto::convertToDto).toList();
        var visits=appointmentScheduleRepository.findForAppointment(appointmentId).stream().map(AppointmentScheduleDto::convertToDto).toList();
        var details=appointmentDetailRepository.findForAppointment(appointmentId).stream().map(AppointmentDetailDto::convertToDto).toList();
        if (lines.isEmpty() || visits.isEmpty() || details.isEmpty()
                || lines.stream().anyMatch(l -> visits.stream().noneMatch(v -> v.getAppointmentServiceId().equals(l.getId())))
                || visits.stream().anyMatch(v -> details.stream().noneMatch(d -> d.getAppointmentScheduleId().equals(v.getId()))))
            throw new ScheduleException("Lịch hẹn chưa đủ dịch vụ, buổi hoặc phân công để xác nhận thanh toán.");
        var live=List.of("PENDING","CONFIRMED","IN_PROGRESS","COMPLETED");
        if (lines.stream().anyMatch(l -> !live.contains(l.getStatus()))
                || visits.stream().anyMatch(v -> !live.contains(v.getStatus()))
                || details.stream().anyMatch(d -> !live.contains(d.getStatus())))
            throw new ScheduleException("Lịch hẹn có phần đã hủy hoặc từ chối. Cần quản lý điều phối trước khi xác nhận.");
        var locks=barberScheduleRepository.findActiveBookingsForAppointment(appointmentId).stream().map(BarberScheduleDto::convertToDto).toList();
        var missing=details.stream().filter(d -> List.of("PENDING","CONFIRMED").contains(d.getStatus()))
                .filter(d -> locks.stream().noneMatch(s -> d.getId().equals(s.getAppointmentDetailId())
                        && d.getBarberId().equals(s.getBarberId()) && d.getStartsAt().isEqual(s.getStartsAt())
                        && d.getEndsAt().isEqual(s.getEndsAt()))).map(AppointmentDetailDto::getId).toList();
        if (!missing.isEmpty())
            throw new ScheduleException("Phân công chưa có khóa lịch hợp lệ. Cần kiểm tra trước khi xác nhận.",missing);
        for (var d:details) if ("PENDING".equals(d.getStatus())) {
            d.setStatus("CONFIRMED"); d.setUpdatedAt(now); AppointmentDetailDto.convertToDto(appointmentDetailRepository.save(d.convertToEntity(entityManager)));
        }
        for (var v:visits) if ("PENDING".equals(v.getStatus())) {
            v.setStatus("CONFIRMED"); v.setUpdatedAt(now); AppointmentScheduleDto.convertToDto(appointmentScheduleRepository.save(v.convertToEntity(entityManager)));
        }
        for (var l:lines) if ("PENDING".equals(l.getStatus())) {
            l.setStatus("CONFIRMED"); l.setUpdatedAt(now); AppointmentServiceDto.convertToDto(appointmentServiceRepository.save(l.convertToEntity(entityManager)));
        }
        if ("PENDING".equals(appointment.getStatus())) {
            appointment.setStatus("CONFIRMED"); appointment.setUpdatedAt(now);
            AppointmentDto.convertToDto(appointmentRepository.save(appointment.convertToEntity(entityManager)));
        }
    }

    @Override
    public Catalog getCatalog() {
        var branches=branchRepository.findActiveOrderByName().stream().map(BranchDto::convertToDto).toList();
        var barbers=barberRepository.findByStatusAndBranchStatusAndAccountStatusOrderByIdAsc("ACTIVE", "ACTIVE", "ACTIVE").stream().map(BarberDto::convertToDto).toList();
        var stages=serviceStageRepository.findAvailableForSchedule();
        var skills=barberServiceRepository.findAll().stream().map(BarberServiceDto::convertToDto).toList();
        var services=serviceRepository.findAll().stream().map(ServiceDto::convertToDto).collect(Collectors.toMap(ServiceDto::getId,Function.identity()));
        var accounts=accountRepository.findActiveForSchedule().stream().map(AccountDto::convertToDto).collect(Collectors.toMap(AccountDto::getId,Function.identity()));
        var people=barbers.stream().map(b->new BarberView(b.getId(),b.getBranchId(),accounts.get(b.getId()).getFullName())).toList();
        var offers=stages.stream().map(s->{
            var service=services.get(s.getService().getId());
            var allowed = s.getEligibleBarbers().stream().map(Barber::getId).collect(Collectors.toSet());
            return new StageView(s.getId(),service.getId(),service.getBranchId(),service.getName()+" — "+s.getName(),s.getEstimatedDurationMinutes(),
                    skills.stream().filter(x->x.getServiceId().equals(service.getId()))
                            .filter(x -> !Boolean.TRUE.equals(s.getRestrictBarbers()) || allowed.contains(x.getBarberId()))
                            .filter(x -> people.stream().anyMatch(b -> b.id().equals(x.getBarberId()) && b.branchId().equals(service.getBranchId())))
                            .map(BarberServiceDto::getBarberId).toList());
        }).toList();
        return new Catalog(branches,people,offers,OffsetDateTime.now(clock),BOOKING_DAYS,SLOT_MINUTES);
    }
    @Transactional
    @Override
    public ScheduleAvailabilityDto getAvailability(Long branchId,Long barberId,Long stageId,LocalDate date) {
        var stage=ServiceStageDto.convertToDto(serviceStageRepository.findById(stageId).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")));
        var service=ServiceDto.convertToDto(serviceRepository.findById(stage.getServiceId()).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")));
        if (!service.getBranchId().equals(branchId) || !"ACTIVE".equals(service.getStatus())
                || serviceStageRepository.findEligibleBarbers(stageId).stream().noneMatch(b -> b.getId().equals(barberId)))
            throw new ScheduleException("Thợ không đủ điều kiện thực hiện công đoạn tại chi nhánh này.");
        return getAvailableSlots(branchId,barberId,date,stage.getEstimatedDurationMinutes());
    }
    @Override
    public List<HoursView> getHours(Long branchId,LocalDate from,LocalDate to) {
        var b=getBranchDto(branchId);
        return branchScheduleRepository.findActiveSchedulesInRange(branchId, days(from,to,b.getTimezone()).start(), days(from,to,b.getTimezone()).end()).stream().map(BranchScheduleDto::convertToDto).map(HoursView::convertToDto).toList();
    }
    @Override
    public List<TemplateView> getTemplates(Long barberId) {
        return scheduleTemplateRepository.findHistoryByBarber(barberId).stream().map(ScheduleTemplateDto::convertToDto).toList()
                .stream().map(TemplateView::convertToDto).toList();
    }
    @Transactional
    @Override
    public List<CalendarView> getCalendar(Long barberId,LocalDate from,LocalDate to) {
        var b=lockBarberDto(barberId);
        var branch=getBranchDto(b.getBranchId());
        var range=days(from,to,branch.getTimezone());
        expireBookingHolds(b.getBranchId());materialize(b,from,to);
        var zone = ZoneId.of(branch.getTimezone());
        var offDuty = dailyRosters(branch.getId(), from, to).stream().filter(r -> !r.includes(barberId))
                .map(BranchDailyRoster::getDate).collect(Collectors.toSet());
        return barberScheduleRepository.findActiveInRange(barberId, range.start(), range.end()).stream().map(BarberScheduleDto::convertToDto)
                .filter(s -> !Set.of("WORKING", "BREAK").contains(s.getType())
                        || !offDuty.contains(s.getStartsAt().atZoneSameInstant(zone).toLocalDate()))
                .map(s -> CalendarView.convertToDto(s,
                s.getAppointmentDetailId()==null?null:appointment(s.getAppointmentDetailId()).getContactName())).toList();
    }
    @Override
    public List<LeaveView> getLeaves(Long barberId) {
        return (barberId == null ? barberLeaveRepository.findAllByOrderByCreatedAtDesc() : barberLeaveRepository.findByBarberIdOrderByCreatedAtDesc(barberId)).stream().map(BarberLeaveDto::convertToDto).map(l -> {
            var b=getBarberDto(l.getBarberId());
            var branch=getBranchDto(b.getBranchId());
            return LeaveView.convertToDto(l,getAccountDto(b.getId()).getFullName(),branch.getTimezone());
        }).toList();
    }
    @Override
    public List<ConflictView> getConflicts(List<Long> ids) {
        if(ids.isEmpty())return List.of();
        return appointmentDetailRepository.findAllById(ids).stream().map(AppointmentDetailDto::convertToDto).map(d->{
            var a=appointment(d.getId());var name=getAccountDto(d.getBarberId()).getFullName();
            return new ConflictView(d.getId(),a.getId(),a.getAppointmentCode(),a.getContactName(),name,d.getStartsAt(),d.getEndsAt(),d.getStatus());
        }).toList();
    }
    private AppointmentDto appointment(Long detailId) {
        var d=getAppointmentDetailDto(detailId);
        var s=getAppointmentScheduleDto(d.getAppointmentScheduleId());
        var line=getAppointmentServiceDto(s.getAppointmentServiceId());
        return getAppointmentDto(line.getAppointmentId());
    }
    private TimeRange days(LocalDate from,LocalDate to,String timezone) {
        if(to.isBefore(from))throw new ScheduleException("Ngày kết thúc phải từ ngày bắt đầu.");
        var zone=ZoneId.of(timezone);
        return new TimeRange(from.atStartOfDay(zone).toOffsetDateTime(),to.plusDays(1).atStartOfDay(zone).toOffsetDateTime());
    }

    @Override
    public List<BranchDto> getBranches() {
        return branchRepository.findAll().stream().map(BranchDto::convertToDto).toList();
    }

    private <E, D> D refreshDto(E entity, Function<E, D> convertToDto) {
        entityManager.flush();
        entityManager.refresh(entity);
        return convertToDto.apply(entity);
    }

    private BarberDto lockBarberDto(Long id) {
        var barber = getBarberDto(id);
        branchRepository.findByIdForUpdate(barber.getBranchId()).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu."));
        var locked = barberRepository.findByIdForUpdate(id).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu."));
        entityManager.flush();
        entityManager.refresh(locked);
        return BarberDto.convertToDto(locked);
    }
    private AccountDto getAccountDto(Long id) {
        return accountRepository.findById(id).map(AccountDto::convertToDto)
                .orElseThrow(ScheduleServiceImpl::dataNotFound);
    }

    private AppointmentDetailDto getAppointmentDetailDto(Long id) {
        return appointmentDetailRepository.findById(id).map(AppointmentDetailDto::convertToDto)
                .orElseThrow(ScheduleServiceImpl::dataNotFound);
    }

    private AppointmentDto getAppointmentDto(Long id) {
        return appointmentRepository.findById(id).map(AppointmentDto::convertToDto)
                .orElseThrow(ScheduleServiceImpl::dataNotFound);
    }

    private AppointmentScheduleDto getAppointmentScheduleDto(Long id) {
        return appointmentScheduleRepository.findById(id).map(AppointmentScheduleDto::convertToDto)
                .orElseThrow(ScheduleServiceImpl::dataNotFound);
    }

    private AppointmentServiceDto getAppointmentServiceDto(Long id) {
        return appointmentServiceRepository.findById(id).map(AppointmentServiceDto::convertToDto)
                .orElseThrow(ScheduleServiceImpl::dataNotFound);
    }

    private BarberDto getBarberDto(Long id) {
        return barberRepository.findById(id).map(BarberDto::convertToDto)
                .orElseThrow(ScheduleServiceImpl::dataNotFound);
    }

    private BranchDto getBranchDto(Long id) {
        return branchRepository.findById(id).map(BranchDto::convertToDto)
                .orElseThrow(ScheduleServiceImpl::dataNotFound);
    }

    private BranchScheduleDto getBranchScheduleDto(Long id) {
        return branchScheduleRepository.findById(id).map(BranchScheduleDto::convertToDto)
                .orElseThrow(ScheduleServiceImpl::dataNotFound);
    }

    private static ScheduleException dataNotFound() {
        return new ScheduleException("Không tìm thấy dữ liệu yêu cầu.");
    }
}
