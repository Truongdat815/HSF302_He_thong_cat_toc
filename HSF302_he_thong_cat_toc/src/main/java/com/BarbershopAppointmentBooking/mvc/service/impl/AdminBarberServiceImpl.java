package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.BarberDto;
import com.BarbershopAppointmentBooking.mvc.dto.CertificationDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.BarberForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.CertificationForm;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminBarberViews.FormOptions;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminBarberViews.Row;
import com.BarbershopAppointmentBooking.mvc.dto.response.AdminBarberViews.Skill;
import com.BarbershopAppointmentBooking.mvc.dto.response.BarberAppointmentConflictDto;
import com.BarbershopAppointmentBooking.mvc.dto.response.CatalogViews.Option;
import com.BarbershopAppointmentBooking.mvc.entity.*;
import com.BarbershopAppointmentBooking.mvc.exception.BarberAppointmentConflictException;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.*;
import com.BarbershopAppointmentBooking.mvc.service.AdminBarberService;
import com.BarbershopAppointmentBooking.mvc.service.CatalogService;
import com.BarbershopAppointmentBooking.mvc.utils.PhoneNumbers;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.stream.Collectors;

@org.springframework.stereotype.Service
@RequiredArgsConstructor
@Validated
@Transactional(readOnly = true)
public class AdminBarberServiceImpl implements AdminBarberService {
    private static final String ACTIVE = "ACTIVE";
    private static final String INACTIVE = "INACTIVE";
    private static final List<String> OPEN_APPOINTMENTS = List.of("PENDING", "CONFIRMED", "IN_PROGRESS");
    private static final List<String> OPEN_ASSIGNMENTS = List.of("PENDING", "CONFIRMED", "CHECKED_IN", "IN_PROGRESS");

    private final BarberRepository barbers;
    private final AccountRepository accounts;
    private final BranchRepository branches;
    private final BarberLevelRepository levels;
    private final SpecialtyRepository specialties;
    private final ServiceRepository services;
    private final BarberSpecialtyRepository barberSpecialties;
    private final BarberServiceRepository barberServices;
    private final CertificationRepository certificates;
    private final AppointmentDetailRepository assignments;
    private final CatalogService catalog;
    private final Clock clock;
    private final PasswordEncoder passwordEncoder;

    @Override
    public Long branchId(Long id) {
        return barbers.findBranchId(id).orElseThrow(AdminBarberServiceImpl::notFound);
    }

    @Override
    public List<Row> list(String query, Long branchId) {
        if (branchId == null) return List.of();
        String keyword = query == null ? "" : query.strip().toLowerCase(Locale.ROOT);
        var matches = barbers.findByBranchIdOrderByIdAsc(branchId).stream()
                .filter(barber -> barber.getAccount().getFullName().toLowerCase(Locale.ROOT).contains(keyword)
                        || barber.getAccount().getPhone().contains(keyword))
                .toList();
        if (matches.isEmpty()) {
            return List.of();
        }
        var ids = matches.stream().map(Barber::getId).toList();
        var specialtiesByBarber = barberSpecialties.findByIdBarberIdIn(ids).stream()
                .collect(Collectors.groupingBy(link -> link.getId().getBarberId()));
        var skillsByBarber = barberServices.findByIdBarberIdIn(ids).stream()
                .collect(Collectors.groupingBy(link -> link.getId().getBarberId()));
        return matches.stream().map(barber -> row(barber,
                specialtiesByBarber.getOrDefault(barber.getId(), List.of()),
                skillsByBarber.getOrDefault(barber.getId(), List.of()))).toList();
    }

    @Override
    public Row get(Long id) {
        return row(requireBarber(id), barberSpecialties.findByIdBarberId(id), barberServices.findByIdBarberId(id));
    }

    @Override
    public BarberForm getEditForm(Long id) {
        Row row = get(id);
        BarberForm form = new BarberForm();
        form.setBranchId(row.barber().getBranchId());
        form.setBarberLevelId(row.barber().getBarberLevelId());
        form.setCareerStartedOn(row.barber().getCareerStartedOn());
        form.setBio(row.barber().getBio());
        form.setSpecialtyIds(row.specialties().stream().map(Option::id).collect(Collectors.toSet()));
        form.setServiceIds(row.services().stream().map(Skill::id).collect(Collectors.toSet()));
        return form;
    }

    @Override
    public FormOptions getFormOptions(Long id, Long branchId) {
        List<Option> levelOptions = new ArrayList<>(catalog.levels());
        List<Option> specialtyOptions = new ArrayList<>(specialties());
        List<Skill> serviceOptions = services.findAssignableInBranch(branchId).stream()
                .map(AdminBarberServiceImpl::skill).collect(Collectors.toCollection(ArrayList::new));

        if (id == null) {
            return new FormOptions(levelOptions, specialtyOptions, serviceOptions, accounts());
        }

        Row row = get(id);
        Long assignedLevelId = row.barber().getBarberLevelId();
        if (assignedLevelId != null && levelOptions.stream().noneMatch(option -> option.id().equals(assignedLevelId))) {
            levelOptions.add(new Option(assignedLevelId, row.level() + " (ngừng sử dụng)"));
        }
        for (Option assignedSpecialty : row.specialties()) {
            if (specialtyOptions.stream().noneMatch(option -> option.id().equals(assignedSpecialty.id()))) {
                specialtyOptions.add(assignedSpecialty);
            }
        }
        for (Skill assignedService : row.services()) {
            if (serviceOptions.stream().noneMatch(option -> option.id().equals(assignedService.id()))) {
                serviceOptions.add(assignedService);
            }
        }
        return new FormOptions(levelOptions, specialtyOptions, serviceOptions, List.of());
    }

    @Override
    public List<Option> accounts() {
        return accounts.findAvailableBarberAccounts().stream()
                .map(account -> new Option(account.getId(), account.getFullName() + " · " + account.getPhone())).toList();
    }

    @Override
    public List<Option> specialties() {
        return specialties.findByStatusOrderByNameAscIdAsc(ACTIVE).stream()
                .map(item -> new Option(item.getId(), item.getName())).toList();
    }

    @Override
    @Transactional
    public void create(BarberForm form) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        var account = form.getAccountId() == null ? createAccount(form, now) : existingAccount(form.getAccountId());
        var barber = new Barber();
        barber.setAccount(account);
        barber.setCreatedAt(now);
        barber.setStatus(ACTIVE);
        saveProfile(barber, form);
    }

    private Account createAccount(BarberForm form, OffsetDateTime now) {
        String name = form.getFullName() == null ? "" : form.getFullName().strip();
        if (name.length() < 2) {
            throw new CatalogValidationException("Họ và tên cần từ 2 đến 150 ký tự.");
        }
        String phone = PhoneNumbers.normalize(form.getPhoneNumber());
        if (!PhoneNumbers.isValid(phone)) {
            throw new CatalogValidationException("Số điện thoại phải gồm 10 chữ số, bắt đầu bằng 0.");
        }
        String password = form.getPassword();
        if (password == null || password.isBlank() || password.length() < 6
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new CatalogValidationException("Mật khẩu tối thiểu 6 ký tự và tối đa 72 byte UTF-8.");
        }
        if (accounts.existsByPhone(phone)) {
            throw new CatalogValidationException("Số điện thoại này đã được đăng ký.");
        }

        var account = new Account();
        account.setFullName(name);
        account.setPhone(phone);
        account.setPasswordHash(passwordEncoder.encode(password));
        account.setStatus(ACTIVE);
        account.setCreatedAt(now);
        account.setUpdatedAt(now);
        return accounts.saveAndFlush(account);
    }

    private Account existingAccount(Long id) {
        var account = accounts.findByIdForUpdate(id)
                .filter(item -> ACTIVE.equals(item.getStatus()))
                .orElseThrow(() -> new CatalogValidationException("Tài khoản không hoạt động hoặc không tồn tại."));
        if (barbers.existsById(id) || accounts.hasAnotherRole(id)) {
            throw new CatalogValidationException("Tài khoản đã được gán hồ sơ hoặc vai trò khác.");
        }
        return account;
    }

    @Override
    @Transactional
    public void update(Long id, BarberForm form) {
        Barber barber = lockBarber(id);
        if (!barber.getBranch().getId().equals(form.getBranchId()) && assignments
                .existsByBarberIdAndEndsAtAfterAndStatusIn(id, OffsetDateTime.now(clock), OPEN_ASSIGNMENTS)) {
            throw new CatalogValidationException("Thợ còn phân công sắp tới. Hãy điều phối lịch trước khi chuyển chi nhánh.");
        }
        saveProfile(barber, form);
    }

    @Override
    @Transactional
    public void setActive(Long id, boolean active) {
        Barber barber = lockBarber(id);
        var level = active && barber.getBarberLevel() != null
                ? levels.findByIdForUpdate(barber.getBarberLevel().getId()).orElseThrow()
                : null;
        if (active && (!ACTIVE.equals(barber.getAccount().getStatus()) || !ACTIVE.equals(barber.getBranch().getStatus())
                || level != null && !ACTIVE.equals(level.getStatus()))) {
            throw new CatalogValidationException("Tài khoản, chi nhánh và cấp bậc được gán phải đang hoạt động.");
        }
        if (!active && assignments.existsByBarberIdAndEndsAtAfterAndStatusIn(id, OffsetDateTime.now(clock), OPEN_ASSIGNMENTS)) {
            throw new CatalogValidationException("Thợ còn phân công sắp tới. Hãy điều phối lịch trước khi ngừng hoạt động.");
        }
        barber.setStatus(active ? ACTIVE : INACTIVE);
        barber.setUpdatedAt(OffsetDateTime.now(clock));
    }


    @Override
    public List<BarberAppointmentConflictDto> openAppointments(Long id) {
        return assignments.findOpenAppointmentsForBarber(id, OPEN_APPOINTMENTS).stream()
                .collect(Collectors.groupingBy(AppointmentDetailRepository.OpenBarberAppointment::getAppointmentId,
                        LinkedHashMap::new, Collectors.toList()))
                .values().stream().map(rows -> {
                    var first = rows.getFirst();
                    var serviceIds = rows.stream().map(AppointmentDetailRepository.OpenBarberAppointment::getServiceId)
                            .distinct().toList();
                    return new BarberAppointmentConflictDto(first.getAppointmentId(), first.getAppointmentCode(),
                            first.getStatus(), serviceIds);
                }).toList();
    }

    @Override
    public List<CertificationDto> certifications(Long id) {
        requireBarber(id);
        return certificates.findByBarberIdOrderByCreatedAtDescIdDesc(id).stream()
                .map(CertificationDto::convertToDto).toList();
    }

    @Override
    public CertificationForm getCertificationEditForm(Long id, Long certificationId) {
        requireBarber(id);
        var certificate = certificates.findByIdAndBarberId(certificationId, id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chứng nhận."));
        var form = new CertificationForm();
        form.setName(certificate.getName());
        form.setIssuer(certificate.getIssuer());
        form.setIssuedOn(certificate.getIssuedOn());
        form.setExpiresOn(certificate.getExpiresOn());
        form.setCertificateUrl(certificate.getCertificateUrl());
        return form;
    }

    @Override
    @Transactional
    public void addCertification(Long id, CertificationForm form) {
        Barber barber = lockBarber(id);
        if (form.getIssuedOn() != null && form.getExpiresOn() != null
                && form.getExpiresOn().isBefore(form.getIssuedOn())) {
            throw new CatalogValidationException("Ngày hết hạn phải từ ngày cấp trở đi.");
        }
        var certificate = new Certification();
        certificate.setBarber(barber);
        certificate.setName(form.getName());
        certificate.setIssuer(form.getIssuer());
        certificate.setIssuedOn(form.getIssuedOn());
        certificate.setExpiresOn(form.getExpiresOn());
        certificate.setCertificateUrl(form.getCertificateUrl());
        certificate.setVerificationStatus("PENDING");
        OffsetDateTime now = OffsetDateTime.now(clock);
        certificate.setCreatedAt(now);
        certificate.setUpdatedAt(now);
        certificates.saveAndFlush(certificate);
    }

    @Override
    @Transactional
    public void updateCertification(Long id, Long certificationId, CertificationForm form) {
        lockBarber(id);
        var certificate = certificates.findByIdAndBarberId(certificationId, id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chứng nhận."));
        if (form.getIssuedOn() != null && form.getExpiresOn() != null
                && form.getExpiresOn().isBefore(form.getIssuedOn())) {
            throw new CatalogValidationException("Ngày hết hạn phải từ ngày cấp trở đi.");
        }
        if ("VERIFIED".equals(certificate.getVerificationStatus()) && changesProtectedFields(certificate, form)) {
            requireNoAppointments("Chỉ có thể gia hạn hoặc sửa đường dẫn của chứng nhận đã duyệt.",
                    openAppointments(id));
        }
        certificate.setName(form.getName());
        certificate.setIssuer(form.getIssuer());
        certificate.setIssuedOn(form.getIssuedOn());
        certificate.setExpiresOn(form.getExpiresOn());
        certificate.setCertificateUrl(form.getCertificateUrl());
        certificate.setUpdatedAt(OffsetDateTime.now(clock));
        certificates.saveAndFlush(certificate);
    }

    @Override
    @Transactional
    public void deleteCertification(Long id, Long certificationId) {
        lockBarber(id);
        var certificate = certificates.findByIdAndBarberId(certificationId, id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chứng nhận."));
        if ("VERIFIED".equals(certificate.getVerificationStatus())) {
            requireNoAppointments("Chứng nhận đã duyệt đang được bảo vệ.", openAppointments(id));
        }
        certificates.delete(certificate);
    }

    @Override
    @Transactional
    public void decideCertification(Long id, Long certificationId, boolean approve) {
        Barber barber = lockBarber(id);
        var certificate = certificates.findByIdAndBarberId(certificationId, id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy chứng nhận."));
        if (!"PENDING".equals(certificate.getVerificationStatus())) {
            throw new CatalogValidationException("Chứng nhận đã được xử lý.");
        }
        LocalDate today = LocalDate.now(clock.withZone(java.time.ZoneId.of(barber.getBranch().getTimezone())));
        if (approve && certificate.getExpiresOn() != null && certificate.getExpiresOn().isBefore(today)) {
            throw new CatalogValidationException("Chứng nhận đã hết hạn và không thể duyệt.");
        }
        certificate.setVerificationStatus(approve ? "VERIFIED" : "REJECTED");
        certificate.setUpdatedAt(OffsetDateTime.now(clock));
    }

    private boolean changesProtectedFields(Certification certificate, CertificationForm form) {
        var oldExpiry = certificate.getExpiresOn();
        var newExpiry = form.getExpiresOn();
        boolean expiryReduced = !Objects.equals(oldExpiry, newExpiry)
                && (oldExpiry == null || newExpiry == null || newExpiry.isBefore(oldExpiry));
        return !Objects.equals(certificate.getName(), form.getName())
                || !Objects.toString(certificate.getIssuer(), "").strip()
                .equals(Objects.toString(form.getIssuer(), "").strip())
                || !Objects.equals(certificate.getIssuedOn(), form.getIssuedOn())
                || expiryReduced;
    }

    private void requireNoAppointments(String summary, List<BarberAppointmentConflictDto> conflicts) {
        if (!conflicts.isEmpty()) {
            throw new BarberAppointmentConflictException(summary, conflicts);
        }
    }

    private void validateRemovedAssignments(Long barberId, Set<Long> assignedSpecialtyIds,
                                            Set<Long> assignedServiceIds, BarberForm form) {
        boolean removingSpecialty = !form.getSpecialtyIds().containsAll(assignedSpecialtyIds);
        Set<Long> removedServiceIds = new HashSet<>(assignedServiceIds);
        removedServiceIds.removeAll(form.getServiceIds());
        if (removingSpecialty || !removedServiceIds.isEmpty()) {
            var open = openAppointments(barberId);
            if (removingSpecialty) {
                requireNoAppointments("Chưa thể gỡ chuyên môn của thợ.", open);
            } else {
                requireNoAppointments("Chưa thể gỡ dịch vụ đang được phân công.",
                        open.stream().filter(appointment -> appointment.getServiceIds().stream()
                                .anyMatch(removedServiceIds::contains)).toList());
            }
        }
    }

    private void saveProfile(Barber barber, BarberForm form) {
        var branch = branches.findById(form.getBranchId()).filter(item -> ACTIVE.equals(item.getStatus()))
                .orElseThrow(() -> new CatalogValidationException("Vui lòng chọn chi nhánh đang hoạt động."));
        var previousLevelId = barber.getBarberLevel() == null ? null : barber.getBarberLevel().getId();
        var level = form.getBarberLevelId() == null ? null : levels.findByIdForUpdate(form.getBarberLevelId())
                .filter(item -> ACTIVE.equals(item.getStatus()) || item.getId().equals(previousLevelId))
                .orElseThrow(() -> new CatalogValidationException("Vui lòng chọn cấp bậc đang hoạt động."));
        var existingSpecialties = barber.getId() == null ? List.<BarberSpecialty>of()
                : barberSpecialties.findByIdBarberId(barber.getId());
        var existingSkills = barber.getId() == null ? List.<BarberService>of()
                : barberServices.findByIdBarberId(barber.getId());
        var retainedSpecialtyIds = existingSpecialties.stream().map(link -> link.getId().getSpecialtyId()).collect(Collectors.toSet());
        var retainedSkillIds = existingSkills.stream().map(link -> link.getId().getServiceId()).collect(Collectors.toSet());
        var selectedSpecialties = specialties.findAllById(form.getSpecialtyIds());
        if (selectedSpecialties.size() != form.getSpecialtyIds().size()
                || selectedSpecialties.stream().anyMatch(item -> !ACTIVE.equals(item.getStatus()) && !retainedSpecialtyIds.contains(item.getId()))) {
            throw new CatalogValidationException("Danh sách có chuyên môn không còn hoạt động.");
        }
        var selectedSkills = services.findAllById(form.getServiceIds());
        if (selectedSkills.size() != form.getServiceIds().size() || selectedSkills.stream().anyMatch(item ->
                !branch.getId().equals(item.getBranch().getId()) || !retainedSkillIds.contains(item.getId())
                        && (!ACTIVE.equals(item.getStatus()) || !ACTIVE.equals(item.getServiceCategory().getStatus())))) {
            throw new CatalogValidationException("Chỉ gán dịch vụ đang hoạt động tại chi nhánh của thợ.");
        }

        validateRemovedAssignments(barber.getId(), retainedSpecialtyIds, retainedSkillIds, form);
        barber.setBranch(branch);
        barber.setBarberLevel(level);
        barber.setBio(form.getBio());
        barber.setCareerStartedOn(form.getCareerStartedOn());
        barber.setUpdatedAt(OffsetDateTime.now(clock));
        var saved = barbers.saveAndFlush(barber);
        syncSpecialties(saved, existingSpecialties, selectedSpecialties, form.getSpecialtyIds());
        syncSkills(saved, existingSkills, selectedSkills, form.getServiceIds());
    }

    private void syncSpecialties(Barber barber, List<BarberSpecialty> existing,
                                 List<Specialty> selected, Set<Long> selectedIds) {
        Set<Long> retained = new HashSet<>();
        for (var link : existing) {
            Long id = link.getId().getSpecialtyId();
            if (selectedIds.contains(id)) {
                retained.add(id);
            } else {
                barberSpecialties.delete(link);
            }
        }
        for (var item : selected) {
            if (!retained.contains(item.getId())) {
                var key = new BarberSpecialtyId();
                key.setBarberId(barber.getId());
                key.setSpecialtyId(item.getId());
                var link = new BarberSpecialty();
                link.setId(key);
                link.setBarber(barber);
                link.setSpecialty(item);
                barberSpecialties.save(link);
            }
        }
    }

    private void syncSkills(Barber barber, List<BarberService> existing,
                            List<com.BarbershopAppointmentBooking.mvc.entity.Service> selected,
                            Set<Long> selectedIds) {
        Set<Long> retained = new HashSet<>();
        for (var link : existing) {
            Long id = link.getId().getServiceId();
            if (selectedIds.contains(id)) {
                retained.add(id);
            } else {
                barberServices.delete(link);
            }
        }
        for (var item : selected) {
            if (!retained.contains(item.getId())) {
                var key = new BarberServiceId();
                key.setBarberId(barber.getId());
                key.setServiceId(item.getId());
                var link = new BarberService();
                link.setId(key);
                link.setBarber(barber);
                link.setService(item);
                barberServices.save(link);
            }
        }
    }

    private static Row row(Barber barber, List<BarberSpecialty> specialties, List<BarberService> skills) {
        return new Row(BarberDto.convertToDto(barber), barber.getAccount().getFullName(), barber.getAccount().getPhone(),
                barber.getBranch().getName(), barber.getBarberLevel() == null ? null : barber.getBarberLevel().getName(),
                specialties.stream().map(link -> new Option(link.getSpecialty().getId(), link.getSpecialty().getName()))
                        .sorted(Comparator.comparing(Option::name)).toList(),
                skills.stream().map(link -> skill(link.getService()))
                        .filter(skill -> skill.branchId().equals(barber.getBranch().getId()))
                        .sorted(Comparator.comparing(Skill::name)).toList());
    }

    private static Skill skill(com.BarbershopAppointmentBooking.mvc.entity.Service service) {
        return new Skill(service.getId(), service.getName(), service.getBranch().getId());
    }

    private Barber requireBarber(Long id) {
        return barbers.findById(id).orElseThrow(AdminBarberServiceImpl::notFound);
    }

    private Barber lockBarber(Long id) {
        return barbers.findAllByIdInOrderByIdAscForUpdate(List.of(id)).stream()
                .findFirst().orElseThrow(AdminBarberServiceImpl::notFound);
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ thợ.");
    }
}
