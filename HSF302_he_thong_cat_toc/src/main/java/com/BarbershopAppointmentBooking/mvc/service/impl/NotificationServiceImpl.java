package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.NotificationDto;
import com.BarbershopAppointmentBooking.mvc.dto.response.NotificationViews;
import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.entity.Appointment;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentSchedule;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentService;
import com.BarbershopAppointmentBooking.mvc.entity.Notification;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.AppointmentScheduleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.NotificationRepository;
import com.BarbershopAppointmentBooking.mvc.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationServiceImpl implements NotificationService {
    private static final String PENDING = "PENDING";
    private static final String SENT = "SENT";
    private static final String FAILED = "FAILED";
    private static final String CANCELLED = "CANCELLED";
    private static final int MAX_ATTEMPTS = 3;
    private static final int RETRY_BACKOFF_MINUTES = 5;

    private final NotificationRepository notificationRepository;
    private final AppointmentScheduleRepository appointmentScheduleRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Override
    @Transactional
    public NotificationDto enqueue(Long appointmentScheduleId, String type) {
        return enqueue(appointmentScheduleId, type, OffsetDateTime.now(clock), null);
    }

    @Override
    @Transactional
    public NotificationDto enqueue(Long appointmentScheduleId,
                                   String type,
                                   OffsetDateTime scheduledAt,
                                   String idempotencyKey) {
        if (appointmentScheduleId == null) {
            throw new Tv5ValidationException("Thiếu mã buổi hẹn cần tạo thông báo.");
        }
        String normType = validateType(type);
        OffsetDateTime now = OffsetDateTime.now(clock);
        OffsetDateTime effectiveScheduledAt = scheduledAt != null ? scheduledAt : now;

        String effectiveKey;
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            effectiveKey = idempotencyKey.strip();
            if (effectiveKey.length() > 100) {
                throw new Tv5ValidationException("Khóa idempotency thông báo tối đa 100 ký tự.");
            }
            Optional<Notification> existing = notificationRepository.findByIdempotencyKey(effectiveKey);
            if (existing.isPresent()) {
                return NotificationDto.convertToDto(existing.get());
            }
        } else {
            effectiveKey = normType + "-" + appointmentScheduleId + "-" + UUID.randomUUID();
        }

        AppointmentSchedule schedule = appointmentScheduleRepository.findById(appointmentScheduleId)
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy buổi hẹn #" + appointmentScheduleId + "."));
        AppointmentService aps = schedule.getAppointmentService();
        Appointment appointment = aps.getAppointment();
        Account account = appointment.getCustomer() != null ? appointment.getCustomer().getAccount() : null;

        String destination;
        String channel;
        if (account != null && account.getEmail() != null && !account.getEmail().isBlank()) {
            destination = account.getEmail().strip();
            channel = "EMAIL";
        } else {
            destination = appointment.getContactPhone() == null ? "" : appointment.getContactPhone().strip();
            channel = "SMS";
        }
        if (destination.length() > 254) {
            destination = destination.substring(0, 254);
        }

        String payload = buildPayload(appointment, aps, schedule, normType, channel);

        Notification notification = new Notification();
        notification.setAppointmentSchedule(schedule);
        notification.setChannel(channel);
        notification.setType(normType);
        notification.setDestination(destination);
        notification.setPayload(payload);
        notification.setScheduledAt(effectiveScheduledAt);
        notification.setStatus(PENDING);
        notification.setAttemptCount(0);
        notification.setIdempotencyKey(effectiveKey);
        notification.setCreatedAt(now);
        notification.setUpdatedAt(now);

        Notification saved = notificationRepository.saveAndFlush(notification);
        return NotificationDto.convertToDto(saved);
    }

    @Override
    @Transactional
    public NotificationViews.DispatchSummary processDueNotifications() {
        OffsetDateTime now = OffsetDateTime.now(clock);
        List<Notification> dueList = notificationRepository.findDuePendingForUpdate(now, MAX_ATTEMPTS);

        int sentCount = 0;
        int cancelledCount = 0;
        int requeuedCount = 0;
        int failedCount = 0;

        for (Notification n : dueList) {
            AppointmentSchedule schedule = n.getAppointmentSchedule();
            Appointment appointment = schedule.getAppointmentService().getAppointment();
            boolean targetCancelled = CANCELLED.equalsIgnoreCase(schedule.getStatus())
                    || CANCELLED.equalsIgnoreCase(appointment.getStatus());

            if (targetCancelled && !CANCELLED.equalsIgnoreCase(n.getType())) {
                n.setStatus(CANCELLED);
                n.setUpdatedAt(now);
                notificationRepository.save(n);
                cancelledCount++;
                continue;
            }

            int nextAttempt = (n.getAttemptCount() == null ? 0 : n.getAttemptCount()) + 1;
            try {
                deliver(n);
                n.setAttemptCount(nextAttempt);
                n.setStatus(SENT);
                n.setSentAt(now);
                n.setProviderReference("LOCAL-" + n.getId() + "-" + nextAttempt);
                n.setLastError(null);
                n.setUpdatedAt(now);
                notificationRepository.save(n);
                sentCount++;
            } catch (RuntimeException ex) {
                n.setAttemptCount(nextAttempt);
                n.setLastError(truncate(ex.getMessage(), 1000));
                n.setUpdatedAt(now);
                if (nextAttempt >= MAX_ATTEMPTS) {
                    n.setStatus(FAILED);
                    failedCount++;
                } else {
                    n.setStatus(PENDING);
                    n.setScheduledAt(now.plusMinutes(RETRY_BACKOFF_MINUTES));
                    requeuedCount++;
                }
                notificationRepository.save(n);
            }
        }
        notificationRepository.flush();

        return new NotificationViews.DispatchSummary(
                dueList.size(),
                sentCount,
                cancelledCount,
                requeuedCount,
                failedCount
        );
    }

    @Override
    @Transactional
    public NotificationDto retry(Long notificationId) {
        if (notificationId == null) {
            throw new Tv5ValidationException("Thiếu mã thông báo.");
        }
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy thông báo #" + notificationId + "."));
        if (!FAILED.equalsIgnoreCase(notification.getStatus())) {
            throw new Tv5ValidationException("Chỉ có thể thử gửi lại thông báo ở trạng thái FAILED.");
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        notification.setStatus(PENDING);
        notification.setAttemptCount(0);
        notification.setScheduledAt(now);
        notification.setLastError(null);
        notification.setUpdatedAt(now);
        return NotificationDto.convertToDto(notificationRepository.saveAndFlush(notification));
    }

    @Override
    @Transactional
    public NotificationDto cancel(Long notificationId) {
        if (notificationId == null) {
            throw new Tv5ValidationException("Thiếu mã thông báo.");
        }
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy thông báo #" + notificationId + "."));
        if (!PENDING.equalsIgnoreCase(notification.getStatus())) {
            throw new Tv5ValidationException("Chỉ có thể hủy thông báo đang ở trạng thái PENDING.");
        }
        OffsetDateTime now = OffsetDateTime.now(clock);
        notification.setStatus(CANCELLED);
        notification.setUpdatedAt(now);
        return NotificationDto.convertToDto(notificationRepository.saveAndFlush(notification));
    }

    @Override
    public NotificationViews.AdminPageData getAdminPage(String statusFilter,
                                                      String channelFilter,
                                                      String typeFilter,
                                                      String keyword) {
        long pendingCount = notificationRepository.countByStatus(PENDING);
        long sentCount = notificationRepository.countByStatus(SENT);
        long failedCount = notificationRepository.countByStatus(FAILED);
        long cancelledCount = notificationRepository.countByStatus(CANCELLED);

        String normStatus = normalizeFilter(statusFilter);
        String normChannel = normalizeFilter(channelFilter);
        String normType = normalizeFilter(typeFilter);
        String normKeyword = keyword == null ? "" : keyword.strip().toLowerCase(Locale.ROOT);

        List<NotificationViews.NotificationRow> rows = notificationRepository.findAllWithContextOrderByCreatedAtDesc()
                .stream()
                .filter(n -> matchesFilter(n, normStatus, normChannel, normType, normKeyword))
                .map(n -> {
                    AppointmentSchedule sch = n.getAppointmentSchedule();
                    AppointmentService aps = sch.getAppointmentService();
                    Appointment appt = aps.getAppointment();
                    return new NotificationViews.NotificationRow(
                            n.getId(),
                            appt.getId(),
                            appt.getAppointmentCode(),
                            appt.getContactName(),
                            sch.getId(),
                            aps.getServiceNameSnapshot(),
                            sch.getStartsAt(),
                            sch.getStatus(),
                            n.getChannel(),
                            n.getType(),
                            n.getDestination(),
                            n.getPayload(),
                            n.getScheduledAt(),
                            n.getSentAt(),
                            n.getStatus(),
                            n.getAttemptCount() == null ? 0 : n.getAttemptCount(),
                            n.getIdempotencyKey(),
                            n.getProviderReference(),
                            n.getLastError(),
                            n.getCreatedAt()
                    );
                })
                .toList();

        return new NotificationViews.AdminPageData(
                pendingCount,
                sentCount,
                failedCount,
                cancelledCount,
                rows
        );
    }

    protected void deliver(Notification notification) {
        if (notification.getDestination() == null || notification.getDestination().isBlank()) {
            throw new IllegalStateException("Thiếu địa chỉ người nhận.");
        }
        log.info("Simulated dispatch [{}] id={} type={} destination={} payload={}",
                notification.getChannel(),
                notification.getId(),
                notification.getType(),
                notification.getDestination(),
                notification.getPayload());
    }

    private String buildPayload(Appointment appointment,
                                AppointmentService aps,
                                AppointmentSchedule schedule,
                                String type,
                                String channel) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("appointmentCode", appointment.getAppointmentCode());
        body.put("appointmentId", appointment.getId());
        body.put("scheduleId", schedule.getId());
        body.put("serviceName", aps.getServiceNameSnapshot());
        body.put("contactName", appointment.getContactName());
        body.put("startsAt", schedule.getStartsAt() != null ? schedule.getStartsAt().toString() : null);
        body.put("type", type);
        body.put("channel", channel);
        try {
            return objectMapper.writeValueAsString(body);
        } catch (JacksonException ex) {
            throw new Tv5ValidationException("Không thể tạo nội dung JSON thông báo.", ex);
        }
    }

    private boolean matchesFilter(Notification n,
                                  String statusFilter,
                                  String channelFilter,
                                  String typeFilter,
                                  String keyword) {
        if (statusFilter != null && !statusFilter.equalsIgnoreCase(n.getStatus())) {
            return false;
        }
        if (channelFilter != null && !channelFilter.equalsIgnoreCase(n.getChannel())) {
            return false;
        }
        if (typeFilter != null && !typeFilter.equalsIgnoreCase(n.getType())) {
            return false;
        }
        if (keyword.isEmpty()) {
            return true;
        }
        Appointment appt = n.getAppointmentSchedule().getAppointmentService().getAppointment();
        return containsIgnoreCase(String.valueOf(n.getId()), keyword)
                || containsIgnoreCase(appt.getAppointmentCode(), keyword)
                || containsIgnoreCase(appt.getContactName(), keyword)
                || containsIgnoreCase(n.getDestination(), keyword)
                || containsIgnoreCase(n.getIdempotencyKey(), keyword)
                || containsIgnoreCase(n.getProviderReference(), keyword)
                || containsIgnoreCase(n.getPayload(), keyword);
    }

    private String validateType(String type) {
        if (type == null || type.isBlank()) {
            throw new Tv5ValidationException("Loại thông báo không được để trống.");
        }
        String normalized = type.strip().toUpperCase(Locale.ROOT);
        if (normalized.length() > 20) {
            throw new Tv5ValidationException("Loại thông báo tối đa 20 ký tự.");
        }
        return normalized;
    }

    private String normalizeFilter(String value) {
        if (value == null || value.isBlank() || "ALL".equalsIgnoreCase(value.strip())) {
            return null;
        }
        return value.strip();
    }

    private boolean containsIgnoreCase(String value, String needle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
    }

    private String truncate(String message, int maxLen) {
        if (message == null || message.isBlank()) {
            return "Lỗi gửi thông báo không xác định.";
        }
        return message.length() <= maxLen ? message : message.substring(0, maxLen);
    }
}
