package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.*;
import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPortalRequests;
import com.BarbershopAppointmentBooking.mvc.dto.response.BarberPortalViews;
import com.BarbershopAppointmentBooking.mvc.entity.*;
import com.BarbershopAppointmentBooking.mvc.exception.ScheduleException;
import com.BarbershopAppointmentBooking.mvc.repository.ScheduleRepository;
import com.BarbershopAppointmentBooking.mvc.service.BarberPortalService;
import com.BarbershopAppointmentBooking.mvc.service.CloudinaryImageService;
import com.BarbershopAppointmentBooking.mvc.service.PayrollService;
import com.BarbershopAppointmentBooking.mvc.service.ScheduleService;
import com.BarbershopAppointmentBooking.mvc.utils.BarberImageValidation;
import jakarta.validation.Validator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.net.URI;
import java.time.*;
import java.util.*;

@Service
@Transactional(readOnly=true)
public class BarberPortalServiceImpl implements BarberPortalService {
    private final ScheduleRepository store;
    private final ScheduleService schedules;
    private final CloudinaryImageService images;
    private final Validator validator;
    private final Clock clock;
    private final PayrollService payroll;

    public BarberPortalServiceImpl(ScheduleRepository store, ScheduleService schedules,
            CloudinaryImageService images, Validator validator, Clock clock, PayrollService payroll) {
        this.store=store; this.schedules=schedules; this.images=images; this.validator=validator; this.clock=clock;
        this.payroll = payroll;
    }

    @Override
    public BarberPortalViews.Profile getProfile(Long barberId) {
        var barber=requireBarber(barberId,false);
        var account=store.getDto(Account.class,barberId,AccountDto::convertToDto);
        var branch=store.getDto(Branch.class,barber.getBranchId(),BranchDto::convertToDto);
        String level=barber.getBarberLevelId()==null ? null
                : store.getDto(BarberLevel.class,barber.getBarberLevelId(),BarberLevelDto::convertToDto).getName();
        return BarberPortalViews.Profile.convertToDto(barber,account,branch,level);
    }

    @Override
    @Transactional
    public BarberPortalViews.Profile updateProfile(Long barberId, BarberPortalRequests.Profile input) {
        validate(input);
        var barber=requireBarber(barberId,true);
        String instagram=trim(input.instagramUrl());
        if (!instagram.isEmpty()) {
            try {
                var uri=URI.create(instagram);
                if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost()==null || uri.getUserInfo()!=null
                        || uri.getPort()!=-1 || !Set.of("instagram.com","www.instagram.com").contains(uri.getHost().toLowerCase(Locale.ROOT)))
                    throw new IllegalArgumentException();
            } catch (IllegalArgumentException ex) {
                throw new ScheduleException("Instagram phải là đường dẫn https://www.instagram.com/...");
            }
        }
        barber.setBio(trim(input.bio())); barber.setInstagramUrl(instagram.isEmpty()?null:instagram);
        barber.setUpdatedAt(OffsetDateTime.now(clock));
        store.saveDto(barber::convertToEntity,BarberDto::convertToDto);
        return getProfile(barberId);
    }

    @Override
    @Transactional
    public BarberPortalViews.Profile uploadAvatar(Long barberId, BarberPortalRequests.ImageUpload input) {
        validate(input);
        var barber=requireBarber(barberId,true);
        barber.setAvatarUrl(upload(input.image())); barber.setUpdatedAt(OffsetDateTime.now(clock));
        store.saveDto(barber::convertToEntity,BarberDto::convertToDto);
        return getProfile(barberId);
    }

    @Override
    public List<BarberPortfolioDto> getPortfolio(Long barberId) {
        requireBarber(barberId,false);
        return portfolio(barberId);
    }

    @Override
    @Transactional
    public BarberPortfolioDto addPortfolio(Long barberId, BarberPortalRequests.PortfolioUpload input) {
        validate(input);
        requireBarber(barberId,true);
        var existing=portfolio(barberId);
        var item=new BarberPortfolioDto();
        item.setBarberId(barberId); item.setTitle(input.metadata().title().trim()); item.setCaption(trim(input.metadata().caption()));
        item.setImageUrl(upload(input.image()));
        item.setSortOrder(existing.stream().mapToInt(BarberPortfolioDto::getSortOrder).max().orElse(-1)+1);
        item.setStatus("DRAFT"); item.setCreatedAt(OffsetDateTime.now(clock)); item.setUpdatedAt(item.getCreatedAt());
        return store.saveDto(item::convertToEntity,BarberPortfolioDto::convertToDto);
    }

    @Override
    @Transactional
    public BarberPortfolioDto updatePortfolio(Long barberId, Long portfolioId, BarberPortalRequests.PortfolioMetadata input) {
        validate(input);
        requireBarber(barberId,true);
        var item=ownedPortfolio(barberId,portfolioId);
        item.setTitle(input.title().trim()); item.setCaption(trim(input.caption())); item.setUpdatedAt(OffsetDateTime.now(clock));
        return store.saveDto(item::convertToEntity,BarberPortfolioDto::convertToDto);
    }

    @Override
    @Transactional
    public List<BarberPortfolioDto> reorderPortfolio(Long barberId, BarberPortalRequests.PortfolioOrder input) {
        validate(input);
        requireBarber(barberId,true);
        var current=portfolio(barberId);
        var requested=new HashSet<>(input.ids());
        if (requested.size()!=input.ids().size() || !requested.equals(new HashSet<>(current.stream().map(BarberPortfolioDto::getId).toList())))
            throw new ScheduleException("Danh sách ảnh đã thay đổi hoặc có ảnh không thuộc bạn. Tải lại trước khi sắp xếp.");
        var byId=new HashMap<Long,BarberPortfolioDto>(); current.forEach(x->byId.put(x.getId(),x));
        var now=OffsetDateTime.now(clock);
        for (int i=0;i<input.ids().size();i++) {
            var item=byId.get(input.ids().get(i)); item.setSortOrder(i); item.setUpdatedAt(now);
            store.saveDto(item::convertToEntity,BarberPortfolioDto::convertToDto);
        }
        store.flush();
        return portfolio(barberId);
    }

    @Override
    @Transactional
    public void removePortfolio(Long barberId, Long portfolioId) {
        requireBarber(barberId,true);
        var item=ownedPortfolio(barberId,portfolioId);
        store.removeDto(item::convertToEntity);
    }

    @Override
    @Transactional
    public BarberPortalViews.Dashboard getDashboard(Long barberId, LocalDate date) {
        var barber=requireBarber(barberId,true);
        var branch=store.getDto(Branch.class,barber.getBranchId(),BranchDto::convertToDto);
        var zone=ZoneId.of(branch.getTimezone());
        LocalDate day=date==null ? LocalDate.now(clock.withZone(zone)) : date;
        schedules.expireBookingHolds(branch.getId());
        var start=day.atStartOfDay(zone).toOffsetDateTime();
        var end=day.plusDays(1).atStartOfDay(zone).toOffsetDateTime();
        var tasks=store.queryDto(AppointmentDetail.class,AppointmentDetailDto::convertToDto,
                "from AppointmentDetail d where d.barber.id=:id and d.startsAt<:end and d.endsAt>:start order by d.startsAt,d.id",
                "id",barberId,"start",start,"end",end).stream().map(d->task(d,branch.getTimezone())).toList();
        return new BarberPortalViews.Dashboard(day,branch.getTimezone(),tasks.size(),count(tasks,"PENDING"),count(tasks,"CONFIRMED"),
                count(tasks,"IN_PROGRESS"),count(tasks,"COMPLETED"),tasks.stream().filter(t->Set.of("CANCELLED","REJECTED").contains(t.status())).count(),tasks);
    }

    @Override
    @Transactional
    public BarberPortalViews.Task getTask(Long barberId, Long detailId) {
        var barber=requireBarber(barberId,true);
        var matches=store.queryDto(AppointmentDetail.class,AppointmentDetailDto::convertToDto,
                "from AppointmentDetail d where d.id=:detail and d.barber.id=:barber","detail",detailId,"barber",barberId);
        if (matches.isEmpty()) throw new ScheduleException("Không tìm thấy công việc thuộc bạn.");
        schedules.expireBookingHolds(barber.getBranchId());
        var detail=store.getDto(AppointmentDetail.class,detailId,AppointmentDetailDto::convertToDto);
        return task(detail,store.getDto(Branch.class,barber.getBranchId(),BranchDto::convertToDto).getTimezone());
    }

    @Override
    @Transactional
    public BarberPortalViews.Task startTask(Long barberId, Long detailId) {
        return progress(barberId,detailId,false,null);
    }

    @Override
    @Transactional
    public BarberPortalViews.Task completeTask(Long barberId, Long detailId, BarberPortalRequests.Completion input) {
        validate(input);
        return progress(barberId,detailId,true,input.note());
    }

    private BarberPortalViews.Task progress(Long barberId, Long detailId, boolean complete, String note) {
        var barber=requireBarber(barberId,true); // Same branch -> barber lock order as scheduling/payment.
        schedules.expireBookingHolds(barber.getBranchId());
        var owned=store.queryDto(AppointmentDetail.class,AppointmentDetailDto::convertToDto,
                "from AppointmentDetail d where d.id=:detail and d.barber.id=:barber","detail",detailId,"barber",barberId);
        if (owned.isEmpty()) throw new ScheduleException("Không tìm thấy công việc thuộc bạn.");
        var detail=store.refreshDto(AppointmentDetail.class,detailId,AppointmentDetailDto::convertToDto);
        var visit=store.refreshDto(AppointmentSchedule.class,detail.getAppointmentScheduleId(),AppointmentScheduleDto::convertToDto);
        var line=store.refreshDto(AppointmentService.class,visit.getAppointmentServiceId(),AppointmentServiceDto::convertToDto);
        var booking=store.refreshDto(Appointment.class,line.getAppointmentId(),AppointmentDto::convertToDto);
        if (!barber.getBranchId().equals(booking.getBranchId()))
            throw new ScheduleException("Phân công không thuộc chi nhánh hiện tại của bạn. Hãy liên hệ quản lý.");
        var live=Set.of("CONFIRMED","CHECKED_IN","IN_PROGRESS","COMPLETED");
        if (!live.contains(booking.getStatus()) || !live.contains(line.getStatus()) || !live.contains(visit.getStatus()))
            throw new ScheduleException("Lịch hẹn chưa xác nhận hoặc đã hủy; không thể cập nhật phục vụ.");
        var holds=store.queryDto(BookingHold.class,BookingHoldDto::convertToDto,
                "from BookingHold h where h.appointment.id=:id","id",booking.getId());
        if (holds.stream().anyMatch(h -> !Set.of("PAID", "WAIVED").contains(h.getStatus())))
            throw new ScheduleException("Khách cần thanh toán đủ cọc trước khi bắt đầu phục vụ.");
        // Duplicate clicks/callbacks are harmless and never lower an already progressed status.
        if ("COMPLETED".equals(detail.getStatus()) || (!complete && "IN_PROGRESS".equals(detail.getStatus())))
            return task(detail,branchTimezone(barber));
        if (!(complete ? "IN_PROGRESS" : "CONFIRMED").equals(detail.getStatus()))
            throw new ScheduleException(complete ? "Chỉ hoàn thành công việc đang phục vụ." : "Chỉ bắt đầu công việc đã xác nhận.");
        var now=OffsetDateTime.now(clock);
        if (!complete) {
            if (!"ACTIVE".equals(store.getDto(Branch.class,barber.getBranchId(),BranchDto::convertToDto).getStatus()))
                throw new ScheduleException("Chi nhánh đã ngừng hoạt động. Hãy liên hệ quản lý.");
            if (now.isBefore(detail.getStartsAt())) throw new ScheduleException("Chưa đến giờ bắt đầu công việc này.");
            var running=store.queryDto(AppointmentDetail.class,AppointmentDetailDto::convertToDto,
                    "from AppointmentDetail d where d.barber.id=:barber and d.status='IN_PROGRESS' and d.id<>:id",
                    "barber",barberId,"id",detailId);
            if (!running.isEmpty()) throw new ScheduleException("Hãy hoàn thành công việc đang phục vụ trước khi bắt đầu việc khác.");
            var locks=store.queryDto(BarberSchedule.class,BarberScheduleDto::convertToDto,
                    "from BarberSchedule s where s.appointmentDetail.id=:id and s.type='BOOKING' and s.status='ACTIVE'","id",detailId);
            if (locks.stream().noneMatch(s->barberId.equals(s.getBarberId()) && detail.getStartsAt().isEqual(s.getStartsAt())
                    && detail.getEndsAt().isEqual(s.getEndsAt())))
                throw new ScheduleException("Phân công chưa có khóa lịch phù hợp. Hãy liên hệ quản lý.");
            var stage=store.getDto(ServiceStage.class,visit.getServiceStageId(),ServiceStageDto::convertToDto);
            var previous=store.queryDto(AppointmentSchedule.class,AppointmentScheduleDto::convertToDto,
                    "from AppointmentSchedule s where s.appointmentService.id=:line and s.serviceStage.sequenceOrder<:sequence "
                    + "and s.status not in ('COMPLETED','CANCELLED','REJECTED')",
                    "line",line.getId(),"sequence",stage.getSequenceOrder());
            if (!previous.isEmpty()) throw new ScheduleException("Cần hoàn thành các giai đoạn trước của dịch vụ.");
        }
        detail.setStatus(complete?"COMPLETED":"IN_PROGRESS"); detail.setUpdatedAt(now);
        if (complete && note!=null) detail.setNote(trim(note));
        store.saveDto(detail::convertToEntity,AppointmentDetailDto::convertToDto);
        store.flush();
        rollUp(visit,line,booking,now);
        // Keep BOOKING and its planned interval for history; completing early does not create extra slots.
        return task(store.getDto(AppointmentDetail.class,detailId,AppointmentDetailDto::convertToDto),branchTimezone(barber));
    }

    private void rollUp(AppointmentScheduleDto visit, AppointmentServiceDto line, AppointmentDto booking, OffsetDateTime now) {
        var details=store.queryDto(AppointmentDetail.class,AppointmentDetailDto::convertToDto,
                "from AppointmentDetail d where d.appointmentSchedule.id=:id","id",visit.getId());
        visit.setStatus(aggregate(details.stream().map(AppointmentDetailDto::getStatus).toList(),visit.getStatus()));
        visit.setUpdatedAt(now); store.saveDto(visit::convertToEntity,AppointmentScheduleDto::convertToDto); store.flush();
        var visits=store.queryDto(AppointmentSchedule.class,AppointmentScheduleDto::convertToDto,
                "from AppointmentSchedule s where s.appointmentService.id=:id","id",line.getId());
        var previousStatus = line.getStatus();
        line.setStatus(aggregate(visits.stream().map(AppointmentScheduleDto::getStatus).toList(),previousStatus));
        line.setUpdatedAt(now); store.saveDto(line::convertToEntity,AppointmentServiceDto::convertToDto); store.flush();
        if (!"COMPLETED".equals(previousStatus) && "COMPLETED".equals(line.getStatus())) {
            payroll.creditCompletedParts(line.getId(), now);
        }
        var lines=store.queryDto(AppointmentService.class,AppointmentServiceDto::convertToDto,
                "from AppointmentService s where s.appointment.id=:id","id",booking.getId());
        booking.setStatus(aggregate(lines.stream().map(AppointmentServiceDto::getStatus).toList(),booking.getStatus()));
        booking.setUpdatedAt(now); store.saveDto(booking::convertToEntity,AppointmentDto::convertToDto); store.flush();
    }

    private String aggregate(List<String> statuses, String current) {
        if (Set.of("CANCELLED","REJECTED").contains(current)) return current;
        var remaining=statuses.stream().filter(s->!Set.of("CANCELLED","REJECTED").contains(s)).toList();
        if (remaining.isEmpty()) return current;
        if (remaining.stream().allMatch("COMPLETED"::equals)) return "COMPLETED";
        if (remaining.stream().anyMatch(s->Set.of("IN_PROGRESS","COMPLETED").contains(s))) return "IN_PROGRESS";
        return current;
    }

    private String branchTimezone(BarberDto barber) {
        return store.getDto(Branch.class,barber.getBranchId(),BranchDto::convertToDto).getTimezone();
    }

    private BarberPortalViews.Task task(AppointmentDetailDto detail, String timezone) {
        var visit=store.getDto(AppointmentSchedule.class,detail.getAppointmentScheduleId(),AppointmentScheduleDto::convertToDto);
        var line=store.getDto(AppointmentService.class,visit.getAppointmentServiceId(),AppointmentServiceDto::convertToDto);
        var booking=store.getDto(Appointment.class,line.getAppointmentId(),AppointmentDto::convertToDto);
        var stage=store.getDto(ServiceStage.class,visit.getServiceStageId(),ServiceStageDto::convertToDto);
        var holds=store.queryDto(BookingHold.class,BookingHoldDto::convertToDto,"from BookingHold h where h.appointment.id=:id","id",booking.getId());
        return BarberPortalViews.Task.convertToDto(detail,booking,line,stage,holds.isEmpty()?"NONE":holds.getFirst().getStatus(),timezone);
    }

    private BarberDto requireBarber(Long id, boolean lock) {
        var barber=lock ? store.lockBarberDto(id) : store.getDto(Barber.class,id,BarberDto::convertToDto);
        var account=store.getDto(Account.class,id,AccountDto::convertToDto);
        if (!"ACTIVE".equals(barber.getStatus()) || !"ACTIVE".equals(account.getStatus()))
            throw new ScheduleException("Hồ sơ thợ không còn hoạt động.");
        return barber;
    }

    private List<BarberPortfolioDto> portfolio(Long barberId) {
        return store.queryDto(BarberPortfolio.class,BarberPortfolioDto::convertToDto,
                "from BarberPortfolio p where p.barber.id=:id order by p.sortOrder,p.id","id",barberId);
    }

    private BarberPortfolioDto ownedPortfolio(Long barberId, Long portfolioId) {
        return portfolio(barberId).stream().filter(p->p.getId().equals(portfolioId)).findFirst()
                .orElseThrow(()->new ScheduleException("Không tìm thấy ảnh thuộc portfolio của bạn."));
    }

    private String upload(MultipartFile image) {
        BarberImageValidation.validate(image);
        try {
            return images.uploadImage(image);
        } catch (IOException ex) {
            throw new ScheduleException("Tải ảnh lên chưa thành công. Thông tin cũ được giữ nguyên; vui lòng thử lại.");
        }
    }

    private void validate(Object input) {
        if (input==null || !validator.validate(input).isEmpty()) throw new ScheduleException("Dữ liệu hồ sơ hoặc portfolio không hợp lệ.");
    }
    private static String trim(String text) { return text==null ? "" : text.trim(); }
    private static long count(List<BarberPortalViews.Task> tasks,String status) { return tasks.stream().filter(t->status.equals(t.status())).count(); }
}
