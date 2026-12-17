package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.*;
import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPortalRequests;
import com.BarbershopAppointmentBooking.mvc.dto.response.BarberPortalViews;
import com.BarbershopAppointmentBooking.mvc.exception.ScheduleException;
import com.BarbershopAppointmentBooking.mvc.repository.AccountRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentDetailRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentScheduleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentServiceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberLevelRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberPortfolioRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BarberScheduleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BookingHoldRepository;
import com.BarbershopAppointmentBooking.mvc.repository.BranchRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceStageRepository;
import com.BarbershopAppointmentBooking.mvc.service.BarberPortalService;
import com.BarbershopAppointmentBooking.mvc.service.CloudinaryImageService;
import com.BarbershopAppointmentBooking.mvc.service.PayrollService;
import com.BarbershopAppointmentBooking.mvc.service.ScheduleService;
import com.BarbershopAppointmentBooking.mvc.utils.AppointmentTiming;
import com.BarbershopAppointmentBooking.mvc.utils.BarberImageValidation;
import jakarta.persistence.EntityManager;
import jakarta.validation.Validator;
import java.io.IOException;
import java.net.URI;
import java.time.*;
import java.util.*;
import java.util.function.Function;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Transactional(readOnly=true)
public class BarberPortalServiceImpl implements BarberPortalService {
    private final EntityManager entityManager;
    private final AccountRepository accountRepository;
    private final AppointmentRepository appointmentRepository;
    private final AppointmentDetailRepository appointmentDetailRepository;
    private final AppointmentScheduleRepository appointmentScheduleRepository;
    private final AppointmentServiceRepository appointmentServiceRepository;
    private final BarberRepository barberRepository;
    private final BarberLevelRepository barberLevelRepository;
    private final BarberPortfolioRepository barberPortfolioRepository;
    private final BarberScheduleRepository barberScheduleRepository;
    private final BookingHoldRepository bookingHoldRepository;
    private final BranchRepository branchRepository;
    private final ServiceStageRepository serviceStageRepository;

    private final ScheduleService schedules;
    private final CloudinaryImageService images;
    private final Validator validator;
    private final Clock clock;
    private final PayrollService payroll;

    @Override
    public BarberPortalViews.Profile getProfile(Long barberId) {
        var barber=requireBarber(barberId,false);
        var account=getAccountDto(barberId);
        var branch=getBranchDto(barber.getBranchId());
        String level=barber.getBarberLevelId()==null ? null
                : BarberLevelDto.convertToDto(barberLevelRepository.findById(barber.getBarberLevelId()).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu."))).getName();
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
        BarberDto.convertToDto(barberRepository.save(barber.convertToEntity(entityManager)));
        return getProfile(barberId);
    }

    @Override
    @Transactional
    public BarberPortalViews.Profile uploadAvatar(Long barberId, BarberPortalRequests.ImageUpload input) {
        validate(input);
        var barber=requireBarber(barberId,true);
        barber.setAvatarUrl(upload(input.image())); barber.setUpdatedAt(OffsetDateTime.now(clock));
        BarberDto.convertToDto(barberRepository.save(barber.convertToEntity(entityManager)));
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
        return BarberPortfolioDto.convertToDto(barberPortfolioRepository.save(item.convertToEntity(entityManager)));
    }

    @Override
    @Transactional
    public BarberPortfolioDto updatePortfolio(Long barberId, Long portfolioId, BarberPortalRequests.PortfolioMetadata input) {
        validate(input);
        requireBarber(barberId,true);
        var item=ownedPortfolio(barberId,portfolioId);
        item.setTitle(input.title().trim()); item.setCaption(trim(input.caption())); item.setUpdatedAt(OffsetDateTime.now(clock));
        return BarberPortfolioDto.convertToDto(barberPortfolioRepository.save(item.convertToEntity(entityManager)));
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
            BarberPortfolioDto.convertToDto(barberPortfolioRepository.save(item.convertToEntity(entityManager)));
        }
        entityManager.flush();
        return portfolio(barberId);
    }

    @Override
    @Transactional
    public void removePortfolio(Long barberId, Long portfolioId) {
        requireBarber(barberId,true);
        var item=ownedPortfolio(barberId,portfolioId);
        barberPortfolioRepository.delete(item.convertToEntity(entityManager));
    }

    @Override
    @Transactional
    public BarberPortalViews.Dashboard getDashboard(Long barberId, LocalDate date) {
        var barber=requireBarber(barberId,true);
        var branch=getBranchDto(barber.getBranchId());
        var zone=ZoneId.of(branch.getTimezone());
        LocalDate day=date==null ? LocalDate.now(clock.withZone(zone)) : date;
        schedules.expireBookingHolds(branch.getId());
        var start=day.atStartOfDay(zone).toOffsetDateTime();
        var end=day.plusDays(1).atStartOfDay(zone).toOffsetDateTime();
        var tasks=appointmentDetailRepository.findForBarberInRange(barberId, start, end).stream().map(AppointmentDetailDto::convertToDto).map(d->task(d,branch.getTimezone())).toList();
        return new BarberPortalViews.Dashboard(day,branch.getTimezone(),tasks.size(),count(tasks,"PENDING"),count(tasks,"CONFIRMED"),
                count(tasks,"IN_PROGRESS"),count(tasks,"COMPLETED"),tasks.stream().filter(t->Set.of("CANCELLED","REJECTED").contains(t.status())).count(),tasks);
    }

    @Override
    @Transactional
    public BarberPortalViews.Task getTask(Long barberId, Long detailId) {
        var barber=requireBarber(barberId,true);
        var matches=appointmentDetailRepository.findOwnedTask(detailId, barberId).stream().map(AppointmentDetailDto::convertToDto).toList();
        if (matches.isEmpty()) throw new ScheduleException("Không tìm thấy công việc thuộc bạn.");
        schedules.expireBookingHolds(barber.getBranchId());
        var detail=getAppointmentDetailDto(detailId);
        return task(detail,getBranchDto(barber.getBranchId()).getTimezone());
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
        var owned=appointmentDetailRepository.findOwnedTask(detailId, barberId).stream().map(AppointmentDetailDto::convertToDto).toList();
        if (owned.isEmpty()) throw new ScheduleException("Không tìm thấy công việc thuộc bạn.");
        var detail=refreshDto(appointmentDetailRepository.findById(detailId).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")), AppointmentDetailDto::convertToDto);
        var visit=refreshDto(appointmentScheduleRepository.findById(detail.getAppointmentScheduleId()).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")), AppointmentScheduleDto::convertToDto);
        var line=refreshDto(appointmentServiceRepository.findById(visit.getAppointmentServiceId()).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")), AppointmentServiceDto::convertToDto);
        var booking=refreshDto(appointmentRepository.findById(line.getAppointmentId()).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")), AppointmentDto::convertToDto);
        if (!barber.getBranchId().equals(booking.getBranchId()))
            throw new ScheduleException("Phân công không thuộc chi nhánh hiện tại của bạn. Hãy liên hệ quản lý.");
        var live=Set.of("CONFIRMED","CHECKED_IN","IN_PROGRESS","COMPLETED");
        if (!live.contains(booking.getStatus()) || !live.contains(line.getStatus()) || !live.contains(visit.getStatus()))
            throw new ScheduleException("Lịch hẹn chưa xác nhận hoặc đã hủy; không thể cập nhật phục vụ.");
        var holds=bookingHoldRepository.findByAppointmentId(booking.getId()).stream().map(BookingHoldDto::convertToDto).toList();
        if (holds.stream().anyMatch(h -> !Set.of("PAID", "WAIVED").contains(h.getStatus())))
            throw new ScheduleException("Khách cần thanh toán đủ cọc trước khi bắt đầu phục vụ.");
        var now = OffsetDateTime.now(clock);
        if (AppointmentTiming.overdue(booking.getStatus(), appointmentRepository.findLastEnd(booking.getId()), now))
            throw new ScheduleException("Lịch đã quá giờ kết thúc. Vui lòng hủy lịch thay vì cập nhật phục vụ.");
        // Duplicate clicks/callbacks are harmless and never lower an already progressed status.
        if ("COMPLETED".equals(detail.getStatus()) || (!complete && "IN_PROGRESS".equals(detail.getStatus())))
            return task(detail,branchTimezone(barber));
        if (!(complete ? "IN_PROGRESS" : "CONFIRMED").equals(detail.getStatus()))
            throw new ScheduleException(complete ? "Chỉ hoàn thành công việc đang phục vụ." : "Chỉ bắt đầu công việc đã xác nhận.");
        if (!complete) {
            if (!"ACTIVE".equals(getBranchDto(barber.getBranchId()).getStatus()))
                throw new ScheduleException("Chi nhánh đã ngừng hoạt động. Hãy liên hệ quản lý.");
            if (now.isBefore(detail.getStartsAt())) throw new ScheduleException("Chưa đến giờ bắt đầu công việc này.");
            var running=appointmentDetailRepository.findOtherInProgress(barberId, detailId).stream().map(AppointmentDetailDto::convertToDto).toList();
            if (!running.isEmpty()) throw new ScheduleException("Hãy hoàn thành công việc đang phục vụ trước khi bắt đầu việc khác.");
            var locks=barberScheduleRepository.findActiveBookingByDetail(detailId).stream().map(BarberScheduleDto::convertToDto).toList();
            if (locks.stream().noneMatch(s->barberId.equals(s.getBarberId()) && detail.getStartsAt().isEqual(s.getStartsAt())
                    && detail.getEndsAt().isEqual(s.getEndsAt())))
                throw new ScheduleException("Phân công chưa có khóa lịch phù hợp. Hãy liên hệ quản lý.");
            var stage=getServiceStageDto(visit.getServiceStageId());
            var previous=appointmentScheduleRepository.findIncompletePreviousStages(line.getId(), stage.getSequenceOrder()).stream().map(AppointmentScheduleDto::convertToDto).toList();
            if (!previous.isEmpty()) throw new ScheduleException("Cần hoàn thành các giai đoạn trước của dịch vụ.");
        }
        detail.setStatus(complete?"COMPLETED":"IN_PROGRESS"); detail.setUpdatedAt(now);
        if (complete) detail.setCompletedAt(now);
        if (complete && note!=null) detail.setNote(trim(note));
        AppointmentDetailDto.convertToDto(appointmentDetailRepository.save(detail.convertToEntity(entityManager)));
        entityManager.flush();
        rollUp(visit,line,booking,now);
        // Keep BOOKING and its planned interval for history; completing early does not create extra slots.
        return task(getAppointmentDetailDto(detailId),branchTimezone(barber));
    }

    private void rollUp(AppointmentScheduleDto visit, AppointmentServiceDto line, AppointmentDto booking, OffsetDateTime now) {
        var details=appointmentDetailRepository.findForVisit(visit.getId()).stream().map(AppointmentDetailDto::convertToDto).toList();
        visit.setStatus(aggregate(details.stream().map(AppointmentDetailDto::getStatus).toList(),visit.getStatus()));
        visit.setUpdatedAt(now); AppointmentScheduleDto.convertToDto(appointmentScheduleRepository.save(visit.convertToEntity(entityManager))); entityManager.flush();
        var visits=appointmentScheduleRepository.findForServiceLine(line.getId()).stream().map(AppointmentScheduleDto::convertToDto).toList();
        var previousStatus = line.getStatus();
        line.setStatus(aggregate(visits.stream().map(AppointmentScheduleDto::getStatus).toList(),previousStatus));
        line.setUpdatedAt(now); AppointmentServiceDto.convertToDto(appointmentServiceRepository.save(line.convertToEntity(entityManager))); entityManager.flush();
        if ("COMPLETED".equals(visit.getStatus())) {
            payroll.creditCompletedParts(line.getId(), now);
        }
        var lines=appointmentServiceRepository.findForAppointment(booking.getId()).stream().map(AppointmentServiceDto::convertToDto).toList();
        booking.setStatus(aggregate(lines.stream().map(AppointmentServiceDto::getStatus).toList(),booking.getStatus()));
        booking.setUpdatedAt(now); AppointmentDto.convertToDto(appointmentRepository.save(booking.convertToEntity(entityManager))); entityManager.flush();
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
        return getBranchDto(barber.getBranchId()).getTimezone();
    }

    private BarberPortalViews.Task task(AppointmentDetailDto detail, String timezone) {
        var visit=AppointmentScheduleDto.convertToDto(appointmentScheduleRepository.findById(detail.getAppointmentScheduleId()).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")));
        var line=AppointmentServiceDto.convertToDto(appointmentServiceRepository.findById(visit.getAppointmentServiceId()).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")));
        var booking=AppointmentDto.convertToDto(appointmentRepository.findById(line.getAppointmentId()).orElseThrow(() -> new ScheduleException("Không tìm thấy dữ liệu yêu cầu.")));
        var stage=getServiceStageDto(visit.getServiceStageId());
        var holds=bookingHoldRepository.findByAppointmentId(booking.getId()).stream().map(BookingHoldDto::convertToDto).toList();
        var end = appointmentRepository.findLastEnd(booking.getId());
        boolean overdue = AppointmentTiming.OPEN.contains(detail.getStatus())
                && AppointmentTiming.overdue(booking.getStatus(), end, OffsetDateTime.now(clock));
        return BarberPortalViews.Task.convertToDto(detail,booking,line,stage,holds.isEmpty()?"NONE":holds.getFirst().getStatus(),
                timezone,end,overdue);
    }

    private BarberDto requireBarber(Long id, boolean lock) {
        var barber=lock ? lockBarberDto(id) : getBarberDto(id);
        var account=getAccountDto(id);
        if (!"ACTIVE".equals(barber.getStatus()) || !"ACTIVE".equals(account.getStatus()))
            throw new ScheduleException("Hồ sơ thợ không còn hoạt động.");
        return barber;
    }

    private List<BarberPortfolioDto> portfolio(Long barberId) {
        return barberPortfolioRepository.findByBarberIdOrderBySortOrderAscIdAsc(barberId).stream().map(BarberPortfolioDto::convertToDto).toList();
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
    private static long count(List<BarberPortalViews.Task> tasks,String status) { return tasks.stream().filter(t->!t.overdue() && status.equals(t.status())).count(); }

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
                .orElseThrow(BarberPortalServiceImpl::dataNotFound);
    }

    private AppointmentDetailDto getAppointmentDetailDto(Long id) {
        return appointmentDetailRepository.findById(id).map(AppointmentDetailDto::convertToDto)
                .orElseThrow(BarberPortalServiceImpl::dataNotFound);
    }

    private BarberDto getBarberDto(Long id) {
        return barberRepository.findById(id).map(BarberDto::convertToDto)
                .orElseThrow(BarberPortalServiceImpl::dataNotFound);
    }

    private BranchDto getBranchDto(Long id) {
        return branchRepository.findById(id).map(BranchDto::convertToDto)
                .orElseThrow(BarberPortalServiceImpl::dataNotFound);
    }

    private ServiceStageDto getServiceStageDto(Long id) {
        return serviceStageRepository.findById(id).map(ServiceStageDto::convertToDto)
                .orElseThrow(BarberPortalServiceImpl::dataNotFound);
    }

    private static ScheduleException dataNotFound() {
        return new ScheduleException("Không tìm thấy dữ liệu yêu cầu.");
    }
}
