package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.*;
import com.BarbershopAppointmentBooking.mvc.dto.response.ScheduleViews.*;
import com.BarbershopAppointmentBooking.mvc.dto.request.ScheduleRequests;
import com.BarbershopAppointmentBooking.mvc.entity.*;
import com.BarbershopAppointmentBooking.mvc.exception.ScheduleException;
import com.BarbershopAppointmentBooking.mvc.repository.ScheduleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceStageRepository;
import com.BarbershopAppointmentBooking.mvc.service.ScheduleService;
import com.BarbershopAppointmentBooking.mvc.utils.TimeRange;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Scheduling use cases share one service and one transaction boundary per public operation. */
@Service
@Transactional(readOnly = true)
public class ScheduleServiceImpl implements ScheduleService {
    private static final int BOOKING_DAYS = 14;
    private static final int HOLD_MINUTES = 15;
    private static final int SLOT_MINUTES = 30;

    private final ScheduleRepository store;
    private final Clock clock;
    private final ServiceStageRepository stages;

    public ScheduleServiceImpl(ScheduleRepository store, Clock clock, ServiceStageRepository stages) {
        this.store = store;
        this.clock = clock;
        this.stages = stages;
    }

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
        var barber=store.lockBarberDto(barberId);
        var branch=store.getDto(Branch.class,barber.getBranchId(),BranchDto::convertToDto);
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
        String reason=slots.isEmpty() ? (store.calendarDtos(barberId,day).stream().noneMatch(s -> "WORKING".equals(s.getType()))
                ? "DAY_OFF" : "NO_SLOTS") : "AVAILABLE";
        return new ScheduleAvailabilityDto(barberId,zone.getId(),reason,List.copyOf(slots));
    }

    @Override
    @Transactional
    public boolean isBookingIntervalAvailable(ScheduleRequests.AvailabilityCheck input) {
        var barber=store.lockBarberDto(input.barberId());
        if (!barber.getBranchId().equals(input.branchId())) return false;
        // A normal unavailable slot must not mark the caller's booking transaction rollback-only.
        try {
            requireAvailable(input.barberId(),new TimeRange(input.start(),input.end()),input.excludingDetailId());
            return true;
        } catch (ScheduleException ex) {
            return false;
        }
    }

    private void requireAvailable(Long barberId, TimeRange desired, Long excludingDetailId) {
        requireAvailable(barberId,desired,excludingDetailId,true);
    }

    private void requireAvailable(Long barberId, TimeRange desired, Long excludingDetailId, boolean requireGrid) {
        var barber=store.lockBarberDto(barberId);
        var now=OffsetDateTime.now(clock);
        var local=desired.start().atZoneSameInstant(ZoneId.of(store.getDto(Branch.class,barber.getBranchId(),BranchDto::convertToDto).getTimezone()));
        if (!active(barber) || desired.start().isBefore(now) || desired.start().isAfter(now.plusDays(BOOKING_DAYS)))
            throw new ScheduleException("Thợ ngừng hoạt động hoặc thời gian ngoài khoảng đặt trước 14 ngày.");
        if ((requireGrid && local.getMinute()%SLOT_MINUTES!=0) || local.getSecond()!=0 || local.getNano()!=0)
            throw new ScheduleException("Giờ bắt đầu phải theo bước 30 phút.");
        expireBookingHolds(barber.getBranchId());
        materialize(barber,local.toLocalDate(),desired.end().atZoneSameInstant(local.getZone()).toLocalDate());
        if (free(barber,desired,excludingDetailId).stream().noneMatch(r -> r.contains(desired)))
            throw new ScheduleException("Khoảng giờ không còn khả dụng. Vui lòng chọn lại.");
    }

    private List<TimeRange> free(BarberDto barber, TimeRange query, Long excludingDetailId) {
        var hours=effectiveHours(barber.getBranchId(),query);
        var calendar=store.calendarDtos(barber.getId(),query);
        var open=hours.stream().filter(s -> "OPEN".equals(s.getType())).map(TimeRange::from).toList();
        var working=calendar.stream().filter(s -> "WORKING".equals(s.getType())).map(TimeRange::from).toList();
        var blocked=new ArrayList<>(hours.stream().filter(s -> "CLOSED".equals(s.getType())).map(TimeRange::from).toList());
        calendar.stream().filter(s -> !"WORKING".equals(s.getType()))
                .filter(s -> excludingDetailId==null || s.getAppointmentDetailId()==null || !excludingDetailId.equals(s.getAppointmentDetailId()))
                .map(TimeRange::from).forEach(blocked::add);
        var zone = ZoneId.of(store.get(Branch.class, barber.getBranchId()).getTimezone());
        var from = query.start().atZoneSameInstant(zone).toLocalDate();
        var to = query.end().minusNanos(1).atZoneSameInstant(zone).toLocalDate();
        dailyRosters(barber.getBranchId(), from, to).stream().filter(roster -> !roster.includes(barber.getId()))
                .map(roster -> days(roster.getDate(), roster.getDate(), zone.getId())).forEach(blocked::add);
        return TimeRange.available(open,working,blocked);
    }

    @Override
    @Transactional
    public List<DailyRosterView> assignDailyRosters(ScheduleRequests.DailyRoster request) {
        var branch = store.lockBranch(request.branchId());
        days(request.from(), request.to(), branch.getTimezone());
        var now = OffsetDateTime.now(clock);
        var today = now.atZoneSameInstant(ZoneId.of(branch.getTimezone())).toLocalDate();
        if (!"ACTIVE".equals(branch.getStatus()) || request.from().isBefore(today)) {
            throw new ScheduleException("Chỉ phân trực từ hôm nay tại chi nhánh đang hoạt động.");
        }
        expireBookingHolds(branch.getId());
        var barbers = store.query(Barber.class, "from Barber b join fetch b.account where b.branch.id=:branch "
                + "and b.status='ACTIVE' and b.account.status='ACTIVE' order by b.id", "branch", branch.getId());
        var existing = dailyRosters(branch.getId(), request.from(), request.to()).stream()
                .collect(Collectors.toMap(BranchDailyRoster::getDate, Function.identity()));
        Map<Long, Integer> shiftCounts = new HashMap<>();
        var result = new ArrayList<DailyRosterView>();

        for (var day = request.from(); !day.isAfter(request.to()); day = day.plusDays(1)) {
            var range = days(day, day, branch.getTimezone());
            var hours = effectiveHours(branch.getId(), range);
            var open = hours.stream().filter(h -> "OPEN".equals(h.getType())).map(TimeRange::from).toList();
            var closed = hours.stream().filter(h -> "CLOSED".equals(h.getType())).map(TimeRange::from).toList();
            var bookings = store.query(BarberSchedule.class, "from BarberSchedule s where s.barber.branch.id=:branch "
                    + "and s.type='BOOKING' and s.status='ACTIVE' and s.startsAt<:end and s.endsAt>:start",
                    "branch", branch.getId(), "start", range.start(), "end", range.end());
            var bookedBarberIds = bookings.stream().map(b -> b.getBarber().getId()).collect(Collectors.toSet());
            var eligible = new ArrayList<Barber>();
            for (var barber : barbers) {
                materialize(BarberDto.convertToDto(barber), day, day);
                var calendar = store.calendarDtos(barber.getId(), range);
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
            if (roster == null) store.save(assignment);
            eligible.subList(0, 2).forEach(b -> shiftCounts.merge(b.getId(), 1, Integer::sum));
            result.add(dailyRosterView(assignment));
        }
        return result;
    }

    @Override
    public List<DailyRosterView> getDailyRosters(Long branchId, LocalDate from, LocalDate to) {
        days(from, to, store.get(Branch.class, branchId).getTimezone());
        return dailyRosters(branchId, from, to).stream().map(this::dailyRosterView).toList();
    }

    private List<BranchDailyRoster> dailyRosters(Long branchId, LocalDate from, LocalDate to) {
        return store.query(BranchDailyRoster.class, "from BranchDailyRoster r where r.branch.id=:branch "
                + "and r.date between :from and :to order by r.date", "branch", branchId, "from", from, "to", to);
    }

    private DailyRosterView dailyRosterView(BranchDailyRoster roster) {
        return new DailyRosterView(roster.getDate(), List.of(roster.getFirstBarber().getAccount().getFullName(),
                roster.getSecondBarber().getAccount().getFullName()));
    }

    /** Caller holds branch/barber locks. Expands only the dates actually requested. */
    private void materialize(BarberDto barber, LocalDate from, LocalDate to) {
        ZoneId zone=ZoneId.of(store.getDto(Branch.class,barber.getBranchId(),BranchDto::convertToDto).getTimezone());
        var templates=store.templateDtos(barber.getId(),from,to);
        for (var date=from;!date.isAfter(to);date=date.plusDays(1)) for (var t:templates) {
            if (t.getDayOfWeek()!=date.getDayOfWeek().getValue() || date.isBefore(t.getEffectiveFrom())
                    || (t.getEffectiveTo()!=null && date.isAfter(t.getEffectiveTo()))) continue;
            var start=date.atTime(t.getStartsLocal()).atZone(zone).toOffsetDateTime();
            var end=date.atTime(t.getEndsLocal()).atZone(zone).toOffsetDateTime();
            if (!store.queryDto(BarberSchedule.class,BarberScheduleDto::convertToDto,"from BarberSchedule s where s.scheduleTemplate.id=:id and s.startsAt=:start",
                    "id",t.getId(),"start",start).isEmpty()) continue;
            var entry=new BarberScheduleDto(); entry.setBarberId(barber.getId()); entry.setScheduleTemplateId(t.getId());
            entry.setStartsAt(start); entry.setEndsAt(end); entry.setType(t.getType()); entry.setStatus("ACTIVE");
            entry.setCreatedAt(OffsetDateTime.now(clock)); entry.setUpdatedAt(entry.getCreatedAt()); store.saveDto(entry::convertToEntity,BarberScheduleDto::convertToDto);
        }
        store.flush();
    }

    private boolean active(BarberDto b) {
        return "ACTIVE".equals(b.getStatus()) && "ACTIVE".equals(store.getDto(Account.class,b.getId(),AccountDto::convertToDto).getStatus())
                && "ACTIVE".equals(store.getDto(Branch.class,b.getBranchId(),BranchDto::convertToDto).getStatus());
    }

    @Transactional
    @Override
    public BranchDto saveBranch(Long id, ScheduleRequests.BranchInput input) {
        ZoneId.of(input.timezone());
        var now=OffsetDateTime.now(clock);
        var b=id==null ? new BranchDto() : store.lockBranchDto(id);
        if (id!=null && !b.getTimezone().equals(input.timezone()))
            throw new ScheduleException("Không đổi timezone chi nhánh hiện có để bảo toàn lịch sử; hãy tạo chi nhánh với timezone đúng.");
        b.setName(input.name()); b.setAddress(input.address()); b.setPhone(input.phone()); b.setEmail(input.email());
        b.setTimezone(input.timezone()); b.setCancellationNoticeMinutes(input.cancellationNoticeMinutes()); b.setUpdatedAt(now);
        if (id==null) { b.setStatus("ACTIVE"); b.setCreatedAt(now); }
        return store.saveDto(manager -> b.convertToEntity(),BranchDto::convertToDto);
    }
    @Transactional
    @Override
    public BranchDto changeBranchStatus(Long id, ScheduleRequests.BranchStatus input) {
        if (input==null || input.status()==null || !List.of("ACTIVE","INACTIVE").contains(input.status()))
            throw new ScheduleException("Trạng thái chi nhánh không hợp lệ.");
        var branch=store.lockBranchDto(id);
        if ("INACTIVE".equals(input.status())) {
            expireBookingHolds(id);
            var affected=store.queryDto(AppointmentDetail.class,AppointmentDetailDto::convertToDto,
                    "from AppointmentDetail d where d.appointmentSchedule.appointmentService.appointment.branch.id=:branch "
                    + "and d.status in ('PENDING','CONFIRMED','IN_PROGRESS') and (d.endsAt>:now or d.status='IN_PROGRESS')",
                    "branch",id,"now",OffsetDateTime.now(clock));
            if (!affected.isEmpty()) throw new ScheduleException("Cần điều phối các lịch hẹn trước khi ngừng hoạt động chi nhánh.",
                    affected.stream().map(AppointmentDetailDto::getId).toList());
        }
        branch.setStatus(input.status()); branch.setUpdatedAt(OffsetDateTime.now(clock));
        return store.saveDto(manager->branch.convertToEntity(),BranchDto::convertToDto);
    }

    @Override
    public List<BranchOpeningHourDto> getWeeklyHours(Long branchId) {
        return store.queryDto(BranchOpeningHour.class,BranchOpeningHourDto::convertToDto,
                "from BranchOpeningHour h where h.branch.id=:id order by h.effectiveFrom desc,h.dayOfWeek,h.opensAt","id",branchId);
    }

    @Override
    @Transactional
    public void saveWeeklyHours(ScheduleRequests.WeeklyHours input) {
        var branch=store.lockBranchDto(input.branchId());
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
            store.saveDto(old::convertToEntity,BranchOpeningHourDto::convertToDto);
        }
        for (int weekday:selected) {
            var rule=new BranchOpeningHourDto();rule.setBranchId(branch.getId());rule.setDayOfWeek(weekday);
            rule.setOpensAt(input.opensAt());rule.setClosesAt(input.closesAt());rule.setEffectiveFrom(input.effectiveFrom());
            rule.setStatus("ACTIVE");rule.setCreatedAt(now);
            store.saveDto(rule::convertToEntity,BranchOpeningHourDto::convertToDto);
        }
        store.flush();
        // Weekly patterns are constant between these boundaries; inspect one week at every change.
        var boundaries=new TreeSet<LocalDate>();boundaries.add(input.effectiveFrom());
        for (var rule:getWeeklyHours(branch.getId())) if ("ACTIVE".equals(rule.getStatus())) {
            boundaries.add(rule.getEffectiveFrom());
            if (rule.getEffectiveTo()!=null) boundaries.add(rule.getEffectiveTo().plusDays(1));
        }
        for (var template:store.queryDto(ScheduleTemplate.class,ScheduleTemplateDto::convertToDto,
                "from ScheduleTemplate t where t.barber.branch.id=:id and t.status='ACTIVE'","id",branch.getId())) {
            boundaries.add(template.getEffectiveFrom());
            if (template.getEffectiveTo()!=null) boundaries.add(template.getEffectiveTo().plusDays(1));
        }
        var cutoff=input.effectiveFrom().atStartOfDay(zone).toOffsetDateTime();
        for (var entry:store.queryDto(BranchSchedule.class,BranchScheduleDto::convertToDto,
                "from BranchSchedule s where s.branch.id=:id and s.status='ACTIVE' and s.endsAt>:cutoff",
                "id",branch.getId(),"cutoff",cutoff)) {
            boundaries.add(entry.getStartsAt().atZoneSameInstant(zone).toLocalDate());
            boundaries.add(entry.getEndsAt().atZoneSameInstant(zone).toLocalDate());
        }
        for (var entry:store.queryDto(BarberSchedule.class,BarberScheduleDto::convertToDto,
                "from BarberSchedule s where s.barber.branch.id=:id and s.status='ACTIVE' "
                + "and s.type in ('WORKING','BOOKING') and s.endsAt>:cutoff","id",branch.getId(),"cutoff",cutoff)) {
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
        var manual=store.branchHoursDtos(branchId,range);
        var zone=ZoneId.of(store.getDto(Branch.class,branchId,BranchDto::convertToDto).getTimezone());
        var from=range.start().atZoneSameInstant(zone).toLocalDate();
        var to=range.end().atZoneSameInstant(zone).toLocalDate();
        var rules=store.queryDto(BranchOpeningHour.class,BranchOpeningHourDto::convertToDto,
                "from BranchOpeningHour h where h.branch.id=:id and h.status='ACTIVE' and h.effectiveFrom<=:to "
                + "and (h.effectiveTo is null or h.effectiveTo>=:from)","id",branchId,"from",from,"to",to);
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
        var branch=store.lockBranchDto(input.branchId());
        var zone=ZoneId.of(branch.getTimezone());
        var range=new TimeRange(input.start().atZone(zone).toOffsetDateTime(),input.end().atZone(zone).toOffsetDateTime());
        var now=OffsetDateTime.now(clock);
        if (range.start().isBefore(now)) throw new ScheduleException("Chỉ cấu hình khoảng giờ tương lai.");
        if (!List.of("OPEN","CLOSED").contains(input.type())) throw new ScheduleException("Loại giờ chi nhánh không hợp lệ.");
        var entry=id==null ? new BranchScheduleDto() : store.getDto(BranchSchedule.class,id,BranchScheduleDto::convertToDto);
        if (id!=null && (!entry.getBranchId().equals(branch.getId()) || entry.getStartsAt().isBefore(now)))
            throw new ScheduleException("Không sửa lịch sử hoặc chuyển lịch sang chi nhánh khác.");
        TimeRange affected=id==null ? range : new TimeRange(entry.getStartsAt().isBefore(range.start()) ? entry.getStartsAt() : range.start(),
                entry.getEndsAt().isAfter(range.end()) ? entry.getEndsAt() : range.end());
        if (effectiveHours(branch.getId(),range).stream().anyMatch(s -> !Objects.equals(s.getId(),id) && s.getType().equals(input.type())))
            throw new ScheduleException("Các khoảng cùng loại của chi nhánh không được chồng nhau.");
        entry.setBranchId(branch.getId()); entry.setStartsAt(range.start()); entry.setEndsAt(range.end()); entry.setType(input.type());
        entry.setStatus("ACTIVE"); entry.setNote(input.note()); entry.setUpdatedAt(now);
        if (id==null) entry.setCreatedAt(now);
        entry=store.saveDto(entry::convertToEntity,BranchScheduleDto::convertToDto);
        store.flush();
        validateHours(branch,affected);
        return entry;
    }
    @Transactional
    @Override
    public void cancelHours(Long id) {
        var entry=store.getDto(BranchSchedule.class,id,BranchScheduleDto::convertToDto);
        var branch=store.lockBranchDto(entry.getBranchId()); entry=store.refreshDto(BranchSchedule.class,id,BranchScheduleDto::convertToDto);
        if (entry.getStartsAt().isBefore(OffsetDateTime.now(clock))) throw new ScheduleException("Không xóa lịch sử giờ mở cửa.");
        entry.setStatus("CANCELLED"); entry.setUpdatedAt(OffsetDateTime.now(clock)); store.saveDto(entry::convertToEntity,BranchScheduleDto::convertToDto); store.flush();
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
        var barbers=store.queryDto(Barber.class,BarberDto::convertToDto,"from Barber b where b.branch.id=:id order by b.id", "id",branch.getId());
        for (var barber:barbers) {
            var entries=store.calendarDtos(barber.getId(),affected);
            conflict(entries.stream().filter(s -> "BOOKING".equals(s.getType()))
                    .filter(s -> free.stream().noneMatch(r -> r.contains(TimeRange.from(s)))).toList());
            // Check weekly templates too, even when no concrete calendar rows have been generated yet.
            var working=new ArrayList<>(entries.stream().filter(s -> "WORKING".equals(s.getType())).map(TimeRange::from).toList());
            for (var t:store.templateDtos(barber.getId(),from,to)) if ("WORKING".equals(t.getType())) {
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
        var barber=store.lockBarberDto(input.barberId());
        var zone=ZoneId.of(store.getDto(Branch.class,barber.getBranchId(),BranchDto::convertToDto).getTimezone());
        var r=new TimeRange(input.start().atZone(zone).toOffsetDateTime(),input.end().atZone(zone).toOffsetDateTime());
        var now=OffsetDateTime.now(clock);
        if (r.start().isBefore(now)) throw new ScheduleException("Chỉ thêm lịch bận tương lai.");
        expireBookingHolds(barber.getBranchId());
        var calendar=store.calendarDtos(barber.getId(),r);
        conflict(calendar.stream().filter(s -> "BOOKING".equals(s.getType())).toList());
        if (calendar.stream().anyMatch(s -> "PERSONAL".equals(s.getType()))) throw new ScheduleException("Khoảng PERSONAL bị chồng.");
        var s=new BarberScheduleDto(); s.setBarberId(barber.getId()); s.setStartsAt(r.start()); s.setEndsAt(r.end());
        s.setType("PERSONAL"); s.setStatus("ACTIVE"); s.setNote(input.note()); s.setCreatedAt(now); s.setUpdatedAt(now); store.saveDto(s::convertToEntity,BarberScheduleDto::convertToDto);
    }
    @Transactional
    @Override
    public void cancelPersonal(Long id) {
        var s=store.getDto(BarberSchedule.class,id,BarberScheduleDto::convertToDto); store.lockBarberDto(s.getBarberId()); s=store.refreshDto(BarberSchedule.class,id,BarberScheduleDto::convertToDto);
        if (!"PERSONAL".equals(s.getType()) || s.getStartsAt().isBefore(OffsetDateTime.now(clock)))
            throw new ScheduleException("Chỉ hủy lịch PERSONAL chưa bắt đầu.");
        s.setStatus("CANCELLED"); s.setUpdatedAt(OffsetDateTime.now(clock)); store.saveDto(s::convertToEntity,BarberScheduleDto::convertToDto);
    }

    @Transactional
    @Override
    public void replaceRoster(ScheduleRequests.Roster request) {
        var barber=store.lockBarberDto(request.barberId());
        ZoneId zone=ZoneId.of(store.getDto(Branch.class,barber.getBranchId(),BranchDto::convertToDto).getTimezone());
        var now=OffsetDateTime.now(clock);
        if (request.effectiveFrom().isBefore(now.atZoneSameInstant(zone).toLocalDate())
                || request.effectiveTo().isBefore(request.effectiveFrom()))
            throw new ScheduleException("Ngày hiệu lực không được trong quá khứ; ngày kết thúc phải từ ngày bắt đầu.");
        validateWeekly(request.shifts());
        var from=request.effectiveFrom().atStartOfDay(zone).toOffsetDateTime();
        var old=store.queryDto(BarberSchedule.class,BarberScheduleDto::convertToDto,"from BarberSchedule s where s.barber.id=:id and s.status='ACTIVE' "
                + "and s.scheduleTemplate is not null and s.endsAt>:from", "id",barber.getId(),"from",from);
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
        var bookings=store.queryDto(BarberSchedule.class,BarberScheduleDto::convertToDto,"from BarberSchedule s where s.barber.id=:id and s.status='ACTIVE' "
                + "and s.type='BOOKING' and s.endsAt>:from", "id",barber.getId(),"from",from);
        var free=TimeRange.available(candidates.get("WORKING"),candidates.get("WORKING"),candidates.get("BREAK"));
        conflict(bookings.stream().filter(s -> free.stream().noneMatch(r -> r.contains(TimeRange.from(s)))).toList());
        // Closing an old version preserves its original effectiveFrom and past generated rows.
        for (var t:store.templateDtos(barber.getId(),request.effectiveFrom(),LocalDate.of(9999,12,31))) {
            if (t.getEffectiveFrom().isBefore(request.effectiveFrom())) t.setEffectiveTo(request.effectiveFrom().minusDays(1));
            else t.setStatus("INACTIVE");
            t.setUpdatedAt(now); store.saveDto(t::convertToEntity,ScheduleTemplateDto::convertToDto);
        }
        for (var s:old) { s.setStatus("CANCELLED"); s.setUpdatedAt(now); store.saveDto(s::convertToEntity,BarberScheduleDto::convertToDto); }
        for (var shift:request.shifts()) {
            var t=new ScheduleTemplateDto(); t.setBarberId(barber.getId()); t.setDayOfWeek((short)shift.dayOfWeek());
            t.setStartsLocal(shift.start()); t.setEndsLocal(shift.end()); t.setType(shift.type());
            t.setEffectiveFrom(request.effectiveFrom()); t.setEffectiveTo(request.effectiveTo());
            t.setStatus("ACTIVE"); t.setCreatedAt(now); t.setUpdatedAt(now); store.saveDto(t::convertToEntity,ScheduleTemplateDto::convertToDto);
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
        var barber=store.lockBarberDto(barberId);
        var zone=ZoneId.of(store.getDto(Branch.class,barber.getBranchId(),BranchDto::convertToDto).getTimezone());
        var r=new TimeRange(request.start().atZone(zone).toOffsetDateTime(),request.end().atZone(zone).toOffsetDateTime());
        var now=OffsetDateTime.now(clock);
        if (!r.end().isAfter(now)) throw new ScheduleException("Không nhận khoảng nghỉ đã kết thúc.");
        if (request.reason()==null || request.reason().isBlank()) throw new ScheduleException("Vui lòng nhập lý do nghỉ.");
        if (store.leaveDtos(barberId).stream().filter(l -> List.of("PENDING","APPROVED").contains(l.getStatus()))
                .anyMatch(l -> r.overlaps(new TimeRange(l.getStartsAt(),l.getEndsAt()))))
            throw new ScheduleException("Khoảng nghỉ chồng với đơn PENDING hoặc APPROVED.");
        var leave=new BarberLeaveDto(); leave.setBarberId(barber.getId()); leave.setStartsAt(r.start()); leave.setEndsAt(r.end());
        leave.setReason(request.reason()); leave.setStatus("PENDING"); leave.setCreatedAt(now); leave.setUpdatedAt(now);
        return store.saveDto(leave::convertToEntity,BarberLeaveDto::convertToDto);
    }
    @Transactional
    @Override
    public void decideLeave(Long leaveId, Long adminId, ScheduleRequests.Decision request) {
        var leave=store.getDto(BarberLeave.class,leaveId,BarberLeaveDto::convertToDto);
        var barber=store.lockBarberDto(leave.getBarberId());
        // Reload after obtaining the serialization lock to avoid acting on a stale decision.
        leave=store.refreshDto(BarberLeave.class,leaveId,BarberLeaveDto::convertToDto);
        var now=OffsetDateTime.now(clock);
        if ("CANCELLED".equals(request.status())) {
            if (!List.of("PENDING","APPROVED").contains(leave.getStatus())) throw new ScheduleException("Đơn đã kết thúc xử lý.");
            if (!leave.getEndsAt().isAfter(now)) throw new ScheduleException("Không thu hồi kỳ nghỉ đã kết thúc.");
            for (var s:store.queryDto(BarberSchedule.class,BarberScheduleDto::convertToDto,"from BarberSchedule s where s.barberLeave.id=:id and s.status='ACTIVE'", "id",leaveId)) {
                // Keep elapsed leave time in the calendar when revoking an ongoing leave.
                if (s.getStartsAt().isBefore(now)) s.setEndsAt(now);
                else s.setStatus("CANCELLED");
                s.setUpdatedAt(now); store.saveDto(s::convertToEntity,BarberScheduleDto::convertToDto);
            }
        } else {
            if (!"PENDING".equals(leave.getStatus()) || !List.of("APPROVED","REJECTED").contains(request.status()))
                throw new ScheduleException("Chỉ được duyệt hoặc từ chối đơn PENDING.");
            if ("APPROVED".equals(request.status())) {
                if (!leave.getEndsAt().isAfter(now)) throw new ScheduleException("Khoảng nghỉ đã kết thúc.");
                expireBookingHolds(barber.getBranchId());
                var r=new TimeRange(leave.getStartsAt(),leave.getEndsAt());
                conflict(store.calendarDtos(leave.getBarberId(),r).stream().filter(s -> "BOOKING".equals(s.getType())).toList());
                var s=new BarberScheduleDto(); s.setBarberId(leave.getBarberId()); s.setBarberLeaveId(leave.getId());
                s.setStartsAt(r.start()); s.setEndsAt(r.end()); s.setType("LEAVE"); s.setStatus("ACTIVE");
                s.setCreatedAt(now); s.setUpdatedAt(now); store.saveDto(s::convertToEntity,BarberScheduleDto::convertToDto);
            }
        }
        leave.setStatus(request.status()); store.getDto(Admin.class,adminId,AdminDto::convertToDto); leave.setReviewedById(adminId);
        leave.setReviewedAt(now); leave.setDecisionNote(request.note()); leave.setUpdatedAt(now); store.saveDto(leave::convertToEntity,BarberLeaveDto::convertToDto);
    }

    @Transactional
    @Override
    public BarberScheduleDto reserveBooking(Long detailId) {
        var detail=store.getDto(AppointmentDetail.class,detailId,AppointmentDetailDto::convertToDto);
        var barber=store.lockBarberDto(detail.getBarberId());
        var visit=store.getDto(AppointmentSchedule.class,detail.getAppointmentScheduleId(),AppointmentScheduleDto::convertToDto);
        var line=store.getDto(AppointmentService.class,visit.getAppointmentServiceId(),AppointmentServiceDto::convertToDto);
        var appointment=store.getDto(Appointment.class,line.getAppointmentId(),AppointmentDto::convertToDto);
        if (!appointment.getBranchId().equals(barber.getBranchId()))
            throw new ScheduleException("Thợ và lịch hẹn phải cùng chi nhánh.");
        if (!List.of("PENDING","CONFIRMED").contains(detail.getStatus()))
            throw new ScheduleException("Phân công không còn ở trạng thái nhận lịch.");
        if (!List.of("PENDING","CONFIRMED","CHECKED_IN","IN_PROGRESS").contains(appointment.getStatus())
                || !store.queryDto(BookingHold.class,BookingHoldDto::convertToDto,
                "from BookingHold h where h.appointment.id=:id and h.status='EXPIRED'","id",appointment.getId()).isEmpty())
            throw new ScheduleException("Lịch hẹn đã hủy hoặc hết hạn giữ chỗ. Hãy tạo lịch hẹn mới.");
        var range=new TimeRange(detail.getStartsAt(),detail.getEndsAt());
        // A sequential service can contain 45-minute stages. Its internal boundary is not a new
        // customer-selected start: allow it only immediately after an already reserved stage.
        var previous=store.queryDto(BarberSchedule.class,BarberScheduleDto::convertToDto,
                "from BarberSchedule s where s.barber.id=:barber and s.type='BOOKING' and s.status='ACTIVE' "
                + "and s.appointmentDetail.id<>:detail and s.endsAt=:start "
                + "and s.appointmentDetail.appointmentSchedule.appointmentService.appointment.id=:appointment",
                "barber",detail.getBarberId(),"detail",detailId,"start",range.start(),"appointment",appointment.getId());
        requireAvailable(detail.getBarberId(),range,detailId,previous.isEmpty());
        // Availability may have expired this appointment's unpaid hold inside the same transaction.
        var current=store.getDto(AppointmentDetail.class,detailId,AppointmentDetailDto::convertToDto);
        if (!List.of("PENDING","CONFIRMED").contains(current.getStatus()))
            throw new ScheduleException("Giữ chỗ đã hết hiệu lực. Hãy tạo lịch hẹn mới.");
        var existing=store.queryDto(BarberSchedule.class,BarberScheduleDto::convertToDto,"from BarberSchedule s where s.appointmentDetail.id=:id", "id",detailId);
        var s=existing.isEmpty() ? new BarberScheduleDto() : existing.getFirst();
        s.setBarberId(detail.getBarberId()); s.setAppointmentDetailId(detail.getId()); s.setStartsAt(range.start()); s.setEndsAt(range.end());
        s.setType("BOOKING"); s.setStatus("ACTIVE"); s.setUpdatedAt(OffsetDateTime.now(clock));
        if (existing.isEmpty()) s.setCreatedAt(s.getUpdatedAt());
        var saved=store.saveDto(s::convertToEntity,BarberScheduleDto::convertToDto);
        store.flush(); return saved;
    }
    @Transactional
    @Override
    public void releaseBooking(Long detailId) {
        var detail=store.getDto(AppointmentDetail.class,detailId,AppointmentDetailDto::convertToDto); var barber=store.lockBarberDto(detail.getBarberId());
        if (!List.of("CANCELLED","REJECTED").contains(detail.getStatus()))
            throw new ScheduleException("Chỉ nhả phân công đã hủy hoặc bị từ chối.");
        for (var s:store.queryDto(BarberSchedule.class,BarberScheduleDto::convertToDto,"from BarberSchedule s where s.appointmentDetail.id=:id", "id",detailId)) {
            s.setStatus("CANCELLED"); s.setUpdatedAt(OffsetDateTime.now(clock)); store.saveDto(s::convertToEntity,BarberScheduleDto::convertToDto);
        }
    }


    /** TV4 calls within the same transaction that saves appointment + BOOKING rows. */
    @Transactional
    @Override
    public BookingHoldDto createBookingHold(Long appointmentId, BigDecimal requiredAmount) {
        var appointment=store.getDto(Appointment.class,appointmentId,AppointmentDto::convertToDto);
        store.lockBranchDto(appointment.getBranchId());
        var existing=store.queryDto(BookingHold.class,BookingHoldDto::convertToDto,"from BookingHold h where h.appointment.id=:id", "id", appointmentId);
        if (!existing.isEmpty()) return existing.getFirst(); // retries never extend expiry
        appointment=store.refreshDto(Appointment.class,appointmentId,AppointmentDto::convertToDto);
        if (!"PENDING".equals(appointment.getStatus()) || requiredAmount==null || requiredAmount.signum()<=0)
            throw new ScheduleException("Chỉ tạo giữ chỗ cho lịch PENDING cần thanh toán số tiền dương.");
        // Match NUMERIC(14,2) without silently rounding the amount required to confirm a booking.
        if (requiredAmount.stripTrailingZeros().scale()>2
                || requiredAmount.compareTo(new BigDecimal("999999999999.99"))>0)
            throw new ScheduleException("Số tiền cọc phải có tối đa 12 chữ số phần nguyên và 2 chữ số thập phân.");
        var now=OffsetDateTime.now(clock);
        var hold=new BookingHoldDto();
        hold.setAppointmentId(appointment.getId()); hold.setRequiredAmount(requiredAmount.setScale(2));
        hold.setCreatedAt(now); hold.setExpiresAt(now.plusMinutes(HOLD_MINUTES)); hold.setStatus("WAITING");
        return store.saveDto(hold::convertToEntity,BookingHoldDto::convertToDto);
    }

    /** TV5 calls after persisting successful payments, using the same branch lock/transaction. */
    @Transactional
    @Override
    public void paymentRecorded(Long appointmentId) {
        var appointment=store.getDto(Appointment.class,appointmentId,AppointmentDto::convertToDto);
        store.lockBranchDto(appointment.getBranchId());
        var holds=store.queryDto(BookingHold.class,BookingHoldDto::convertToDto,"from BookingHold h where h.appointment.id=:id", "id",appointmentId);
        if (!holds.isEmpty()) resolve(holds.getFirst(), OffsetDateTime.now(clock));
    }

    @Override
    @Transactional
    public void adjustUnpaidInvoiceHold(Long holdId, BigDecimal invoiceTotal) {
        var hold = store.get(BookingHold.class, holdId);
        store.lockBranch(hold.getAppointment().getBranch().getId());
        store.refresh(hold);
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
        store.lockBranchDto(branchId);
        var now=OffsetDateTime.now(clock);
        for (var hold:store.queryDto(BookingHold.class,BookingHoldDto::convertToDto,
                "from BookingHold h where h.appointment.branch.id=:id and h.status='WAITING'", "id", branchId))
            resolve(hold,now);
    }

    private void resolve(BookingHoldDto hold, OffsetDateTime now) {
        hold=store.refreshDto(BookingHold.class,hold.getId(),BookingHoldDto::convertToDto);
        if (!"WAITING".equals(hold.getStatus())) return;
        // A successful, on-time collection protects the booking even when the cleanup job runs later.
        List<PaymentDto> payments=store.queryDto(Payment.class,PaymentDto::convertToDto,
                "from Payment p where p.appointment.id=:id and p.status='SUCCEEDED' and p.type='COLLECTION' "
                + "and p.amount>0 and p.paidAt>=:created and p.paidAt<:expires and p.paidAt<=:now",
                "id",hold.getAppointmentId(),"created",hold.getCreatedAt(),"expires",hold.getExpiresAt(),"now",now);
        BigDecimal paid=payments.stream().map(PaymentDto::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
        if (paid.compareTo(hold.getRequiredAmount())>=0) {
            confirmPaidBooking(hold.getAppointmentId(),now);
            hold.setStatus("PAID"); hold.setResolvedAt(now); store.saveDto(hold::convertToEntity,BookingHoldDto::convertToDto); return;
        }
        if (now.isBefore(hold.getExpiresAt())) return;
        // Never cancel started/completed work. Such a transition must settle the hold first.
        var details=store.queryDto(AppointmentDetail.class,AppointmentDetailDto::convertToDto,
                "from AppointmentDetail d where d.appointmentSchedule.appointmentService.appointment.id=:id",
                "id",hold.getAppointmentId());
        if (details.stream().anyMatch(d -> List.of("IN_PROGRESS","COMPLETED").contains(d.getStatus()))) return;
        hold.setStatus("EXPIRED"); hold.setResolvedAt(now); store.saveDto(hold::convertToEntity,BookingHoldDto::convertToDto);
        for (var s:store.queryDto(BarberSchedule.class,BarberScheduleDto::convertToDto,
                "from BarberSchedule s where s.appointmentDetail.appointmentSchedule.appointmentService.appointment.id=:id "
                + "and s.type='BOOKING' and s.status='ACTIVE'", "id",hold.getAppointmentId())) {
            s.setStatus("CANCELLED"); s.setUpdatedAt(now); store.saveDto(s::convertToEntity,BarberScheduleDto::convertToDto);
        }
        for (var d:details) { if (List.of("PENDING","CONFIRMED").contains(d.getStatus())) {
            d.setStatus("CANCELLED"); d.setUpdatedAt(now); store.saveDto(d::convertToEntity,AppointmentDetailDto::convertToDto);
        }}
        for (var s:store.queryDto(AppointmentSchedule.class,AppointmentScheduleDto::convertToDto,
                "from AppointmentSchedule s where s.appointmentService.appointment.id=:id", "id",hold.getAppointmentId())) {
            if (List.of("PENDING","CONFIRMED").contains(s.getStatus())) { s.setStatus("CANCELLED"); s.setUpdatedAt(now); store.saveDto(s::convertToEntity,AppointmentScheduleDto::convertToDto); }
        }
        for (var line:store.queryDto(AppointmentService.class,AppointmentServiceDto::convertToDto,"from AppointmentService s where s.appointment.id=:id",
                "id",hold.getAppointmentId())) {
            if (List.of("PENDING","CONFIRMED").contains(line.getStatus())) { line.setStatus("CANCELLED"); line.setUpdatedAt(now); store.saveDto(line::convertToEntity,AppointmentServiceDto::convertToDto); }
        }
        var a=store.getDto(Appointment.class,hold.getAppointmentId(),AppointmentDto::convertToDto);
        if (List.of("PENDING","CONFIRMED").contains(a.getStatus())) {
            a.setStatus("CANCELLED"); a.setCancelledAt(now); a.setUpdatedAt(now);
            a.setCancellationReason("Hết 15 phút giữ chỗ chờ thanh toán."); store.saveDto(a::convertToEntity,AppointmentDto::convertToDto);
        }
    }

    /** F19: payment confirms the existing reservation; a barber never accepts it manually. */
    private void confirmPaidBooking(Long appointmentId, OffsetDateTime now) {
        var appointment=store.refreshDto(Appointment.class,appointmentId,AppointmentDto::convertToDto);
        // Money received for a cancelled/finished appointment must be reconciled by TV5.
        // Never turn such an appointment back into a live booking.
        if (!List.of("PENDING","CONFIRMED").contains(appointment.getStatus())) return;
        var lines=store.queryDto(AppointmentService.class,AppointmentServiceDto::convertToDto,
                "from AppointmentService s where s.appointment.id=:id","id",appointmentId);
        var visits=store.queryDto(AppointmentSchedule.class,AppointmentScheduleDto::convertToDto,
                "from AppointmentSchedule s where s.appointmentService.appointment.id=:id","id",appointmentId);
        var details=store.queryDto(AppointmentDetail.class,AppointmentDetailDto::convertToDto,
                "from AppointmentDetail d where d.appointmentSchedule.appointmentService.appointment.id=:id","id",appointmentId);
        if (lines.isEmpty() || visits.isEmpty() || details.isEmpty()
                || lines.stream().anyMatch(l -> visits.stream().noneMatch(v -> v.getAppointmentServiceId().equals(l.getId())))
                || visits.stream().anyMatch(v -> details.stream().noneMatch(d -> d.getAppointmentScheduleId().equals(v.getId()))))
            throw new ScheduleException("Lịch hẹn chưa đủ dịch vụ, buổi hoặc phân công để xác nhận thanh toán.");
        var live=List.of("PENDING","CONFIRMED","IN_PROGRESS","COMPLETED");
        if (lines.stream().anyMatch(l -> !live.contains(l.getStatus()))
                || visits.stream().anyMatch(v -> !live.contains(v.getStatus()))
                || details.stream().anyMatch(d -> !live.contains(d.getStatus())))
            throw new ScheduleException("Lịch hẹn có phần đã hủy hoặc từ chối. Cần quản lý điều phối trước khi xác nhận.");
        var locks=store.queryDto(BarberSchedule.class,BarberScheduleDto::convertToDto,
                "from BarberSchedule s where s.appointmentDetail.appointmentSchedule.appointmentService.appointment.id=:id "
                + "and s.type='BOOKING' and s.status='ACTIVE'","id",appointmentId);
        var missing=details.stream().filter(d -> List.of("PENDING","CONFIRMED").contains(d.getStatus()))
                .filter(d -> locks.stream().noneMatch(s -> d.getId().equals(s.getAppointmentDetailId())
                        && d.getBarberId().equals(s.getBarberId()) && d.getStartsAt().isEqual(s.getStartsAt())
                        && d.getEndsAt().isEqual(s.getEndsAt()))).map(AppointmentDetailDto::getId).toList();
        if (!missing.isEmpty())
            throw new ScheduleException("Phân công chưa có khóa lịch hợp lệ. Cần kiểm tra trước khi xác nhận.",missing);
        for (var d:details) if ("PENDING".equals(d.getStatus())) {
            d.setStatus("CONFIRMED"); d.setUpdatedAt(now); store.saveDto(d::convertToEntity,AppointmentDetailDto::convertToDto);
        }
        for (var v:visits) if ("PENDING".equals(v.getStatus())) {
            v.setStatus("CONFIRMED"); v.setUpdatedAt(now); store.saveDto(v::convertToEntity,AppointmentScheduleDto::convertToDto);
        }
        for (var l:lines) if ("PENDING".equals(l.getStatus())) {
            l.setStatus("CONFIRMED"); l.setUpdatedAt(now); store.saveDto(l::convertToEntity,AppointmentServiceDto::convertToDto);
        }
        if ("PENDING".equals(appointment.getStatus())) {
            appointment.setStatus("CONFIRMED"); appointment.setUpdatedAt(now);
            store.saveDto(appointment::convertToEntity,AppointmentDto::convertToDto);
        }
    }

    @Override
    public Catalog getCatalog() {
        var branches=store.queryDto(Branch.class,BranchDto::convertToDto,"from Branch b where b.status='ACTIVE' order by b.name");
        var barbers=store.queryDto(Barber.class,BarberDto::convertToDto,"from Barber b where b.status='ACTIVE' and b.account.status='ACTIVE' and b.branch.status='ACTIVE' order by b.id");
        var stages=store.query(ServiceStage.class,"select distinct s from ServiceStage s left join fetch s.eligibleBarbers where s.service.status='ACTIVE' and s.service.branch.status='ACTIVE' order by s.sequenceOrder");
        var skills=store.queryDto(BarberService.class,BarberServiceDto::convertToDto,"from BarberService");
        var services=store.queryDto(com.BarbershopAppointmentBooking.mvc.entity.Service.class,ServiceDto::convertToDto,"from Service").stream().collect(Collectors.toMap(ServiceDto::getId,Function.identity()));
        var accounts=store.queryDto(Account.class,AccountDto::convertToDto,"from Account a where a.status='ACTIVE'").stream().collect(Collectors.toMap(AccountDto::getId,Function.identity()));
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
        var stage=store.getDto(ServiceStage.class,stageId,ServiceStageDto::convertToDto);
        var service=store.getDto(com.BarbershopAppointmentBooking.mvc.entity.Service.class,stage.getServiceId(),ServiceDto::convertToDto);
        if (!service.getBranchId().equals(branchId) || !"ACTIVE".equals(service.getStatus())
                || stages.findEligibleBarbers(stageId).stream().noneMatch(b -> b.getId().equals(barberId)))
            throw new ScheduleException("Thợ không đủ điều kiện thực hiện công đoạn tại chi nhánh này.");
        return getAvailableSlots(branchId,barberId,date,stage.getEstimatedDurationMinutes());
    }
    @Override
    public List<HoursView> getHours(Long branchId,LocalDate from,LocalDate to) {
        var b=store.getDto(Branch.class,branchId,BranchDto::convertToDto);
        return store.branchHoursDtos(branchId,days(from,to,b.getTimezone())).stream().map(HoursView::convertToDto).toList();
    }
    @Override
    public List<TemplateView> getTemplates(Long barberId) {
        return store.queryDto(ScheduleTemplate.class,ScheduleTemplateDto::convertToDto,"from ScheduleTemplate t where t.barber.id=:id order by t.effectiveFrom desc,t.dayOfWeek,t.startsLocal","id",barberId)
                .stream().map(TemplateView::convertToDto).toList();
    }
    @Transactional
    @Override
    public List<CalendarView> getCalendar(Long barberId,LocalDate from,LocalDate to) {
        var b=store.lockBarberDto(barberId);
        var branch=store.getDto(Branch.class,b.getBranchId(),BranchDto::convertToDto);
        var range=days(from,to,branch.getTimezone());
        expireBookingHolds(b.getBranchId());materialize(b,from,to);
        var zone = ZoneId.of(branch.getTimezone());
        var offDuty = dailyRosters(branch.getId(), from, to).stream().filter(r -> !r.includes(barberId))
                .map(BranchDailyRoster::getDate).collect(Collectors.toSet());
        return store.calendarDtos(barberId,range).stream()
                .filter(s -> !Set.of("WORKING", "BREAK").contains(s.getType())
                        || !offDuty.contains(s.getStartsAt().atZoneSameInstant(zone).toLocalDate()))
                .map(s -> CalendarView.convertToDto(s,
                s.getAppointmentDetailId()==null?null:appointment(s.getAppointmentDetailId()).getContactName())).toList();
    }
    @Override
    public List<LeaveView> getLeaves(Long barberId) {
        return store.leaveDtos(barberId).stream().map(l -> {
            var b=store.getDto(Barber.class,l.getBarberId(),BarberDto::convertToDto);
            var branch=store.getDto(Branch.class,b.getBranchId(),BranchDto::convertToDto);
            return LeaveView.convertToDto(l,store.getDto(Account.class,b.getId(),AccountDto::convertToDto).getFullName(),branch.getTimezone());
        }).toList();
    }
    @Override
    public List<ConflictView> getConflicts(List<Long> ids) {
        if(ids.isEmpty())return List.of();
        return store.queryDto(AppointmentDetail.class,AppointmentDetailDto::convertToDto,"from AppointmentDetail d where d.id in :ids","ids",ids).stream().map(d->{
            var a=appointment(d.getId());var name=store.getDto(Account.class,d.getBarberId(),AccountDto::convertToDto).getFullName();
            return new ConflictView(d.getId(),a.getId(),a.getAppointmentCode(),a.getContactName(),name,d.getStartsAt(),d.getEndsAt(),d.getStatus());
        }).toList();
    }
    private AppointmentDto appointment(Long detailId) {
        var d=store.getDto(AppointmentDetail.class,detailId,AppointmentDetailDto::convertToDto);
        var s=store.getDto(AppointmentSchedule.class,d.getAppointmentScheduleId(),AppointmentScheduleDto::convertToDto);
        var line=store.getDto(AppointmentService.class,s.getAppointmentServiceId(),AppointmentServiceDto::convertToDto);
        return store.getDto(Appointment.class,line.getAppointmentId(),AppointmentDto::convertToDto);
    }
    private TimeRange days(LocalDate from,LocalDate to,String timezone) {
        if(to.isBefore(from))throw new ScheduleException("Ngày kết thúc phải từ ngày bắt đầu.");
        var zone=ZoneId.of(timezone);
        return new TimeRange(from.atStartOfDay(zone).toOffsetDateTime(),to.plusDays(1).atStartOfDay(zone).toOffsetDateTime());
    }

    @Override
    public List<BranchDto> getBranches() {
        return store.queryDto(Branch.class, BranchDto::convertToDto, "from Branch");
    }
}
