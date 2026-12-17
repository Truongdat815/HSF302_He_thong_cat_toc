package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberLevelForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.CertificationForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceLevelPriceForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.SpecialtyForm;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentDetail;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentSchedule;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.BarberLevel;
import com.BarbershopAppointmentBooking.mvc.entity.Review;
import com.BarbershopAppointmentBooking.mvc.entity.Service;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import com.BarbershopAppointmentBooking.mvc.repository.AccountRepository;
import com.BarbershopAppointmentBooking.mvc.utils.CatalogFormatter;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:customer-catalog-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS barbershop")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN") // TV1: các trang /admin/** cần đăng nhập ADMIN
@Transactional
class CustomerAndAdminCatalogIntegrationTest {
    @Autowired EntityManager em;

    @Autowired MockMvc mvc;
    @Autowired ScheduleService schedules;
    @Autowired CatalogService catalog;
    @Autowired CatalogSettingsService settings;
    @Autowired AdminBarberService barbers;
    @Autowired PricingService pricing;
    @Autowired ReviewQueryService reviews;
    @Autowired AccountRepository accounts;
    @Autowired Clock clock;
    @Autowired CatalogFormatter catalogFormatter;

    private ScheduleIntegrationTest fixture;

    @BeforeEach
    void setup() {
        fixture = new ScheduleIntegrationTest();
        fixture.em = em;
        fixture.scheduleService = schedules;
        fixture.clock = clock;
        fixture.setup();
    }

    @Test
    void redirectsOldPageUrlsAndKeepsSearchFilters() throws Exception {
        for (String path : new String[]{"/customer/home", "/customer/barbers",
                "/admin/barbers", "/admin/services"}) {
            mvc.perform(get(path + ".html"))
                    .andExpect(redirectedUrl(path));
        }
        mvc.perform(get("/customer/booking-step3-time.html")
                        .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("customer").roles("CUSTOMER")))
                .andExpect(redirectedUrl("/customer/booking-step3-time"));

        mvc.perform(get("/customer/services.html?q=cut&page=2"))
                .andExpect(redirectedUrl("/customer/services?q=cut&page=2"));
        mvc.perform(get("/customer/services?q=cut&page=2"))
                .andExpect(status().isOk())
                .andExpect(view().name("customer/services"))
                .andExpect(model().attribute("q", "cut"));
    }

    @Test
    void rendersPublicCatalogAndPaginatesWithoutCountingStagesAsBookings() throws Exception {
        var first = fixture.detail("09:00", "10:00");
        var firstSchedule = first.getAppointmentSchedule();
        var nextSchedule = fixture.stamped(new AppointmentSchedule());
        nextSchedule.setAppointmentService(firstSchedule.getAppointmentService());
        nextSchedule.setServiceStage(fixture.stage);
        nextSchedule.setStartsAt(firstSchedule.getEndsAt());
        nextSchedule.setEndsAt(nextSchedule.getStartsAt().plusMinutes(15));
        nextSchedule.setStatus("CONFIRMED");
        persist(nextSchedule);
        var next = fixture.stamped(new AppointmentDetail());
        next.setAppointmentSchedule(nextSchedule);
        next.setBarber(fixture.barber);
        next.setStartsAt(nextSchedule.getStartsAt());
        next.setEndsAt(nextSchedule.getEndsAt());
        next.setTaskDescription("Công đoạn thứ hai");
        next.setStatus("CONFIRMED");
        persist(next);
        em.flush();

        assertThat(catalog.home().services().getFirst().bookingCount()).isEqualTo(1);
        assertThat(catalog.home().barbers().getFirst().bookingCount()).isEqualTo(1);
        assertThat(catalog.getActiveStages(fixture.service.getId())).hasSize(1);

        for (int i = 1; i <= 6; i++) {
            var service = fixture.stamped(new Service());
            service.setBranch(fixture.branch);
            service.setServiceCategory(fixture.service.getServiceCategory());
            service.setName("Dịch vụ " + i);
            service.setBasePrice(BigDecimal.TEN);
            service.setIsCombo(false);
            service.setStatus("ACTIVE");
            persist(service);
            var stage = fixture.stamped(new ServiceStage());
            stage.setService(service);
            stage.setName("Cắt");
            stage.setSequenceOrder(1);
            stage.setEstimatedDurationMinutes(10);
            stage.setMinimumGapMinutes(0);
            stage.setIsRequired(true);
            persist(stage);
        }
        em.flush();

        mvc.perform(get("/customer/home")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Dịch vụ nổi bật")));
        mvc.perform(get("/customer/services").param("branchId", fixture.branch.getId().toString()))
                .andExpect(status().isOk()).andExpect(content().string(containsString("page=2")));
        mvc.perform(get("/customer/services").param("page", "2"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("7-7")));
        mvc.perform(get("/customer/barbers").param("q", "Barber"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Xem hồ sơ")));
    }

    @Test
    void editsCatalogSettingsAndChecksTheCommissionLimit() throws Exception {
        var level = new BarberLevelForm();
        level.setName("Senior");
        level.setRankOrder(2);
        settings.saveLevel(null, level);
        var specialty = new SpecialtyForm();
        specialty.setName("Fade");
        settings.saveSpecialty(null, specialty);
        var levelId = settings.settings().levels().getFirst().getId();
        var specialtyId = settings.settings().specialties().getFirst().getId();

        String settingsUrl = "/admin/catalog-settings";
        mvc.perform(post(settingsUrl + "/levels").with(csrf())
                        .param("id", levelId.toString()).param("name", "Senior Pro")
                        .param("rankOrder", "2").param("commissionBonusPercent", "8.50"))
                .andExpect(redirectedUrl(settingsUrl));
        assertThat(settings.getLevelForm(levelId).getCommissionBonusPercent()).isEqualByComparingTo("8.50");
        assertThat(catalogFormatter.rating(new BigDecimal("4.25"))).isEqualTo("4,3");

        mvc.perform(post(settingsUrl + "/specialties").with(csrf())
                        .param("id", specialtyId.toString()).param("name", "Skin fade"))
                .andExpect(redirectedUrl(settingsUrl));
        assertThat(settings.getSpecialtyForm(specialtyId).getName()).isEqualTo("Skin fade");

        var price = new ServiceLevelPriceForm();
        price.setServiceId(fixture.service.getId());
        price.setBarberLevelId(levelId);
        price.setPrice(new BigDecimal("120000.00"));
        settings.savePrice(price);
        var priceId = settings.settings().prices().getFirst().price().getId();
        fixture.barber.setBarberLevel(em.getReference(BarberLevel.class, levelId));
        var unpaidLine = fixture.detail("09:00", "10:00").getAppointmentSchedule().getAppointmentService();
        unpaidLine.setAgreedPrice(new BigDecimal("120000"));

        mvc.perform(get(settingsUrl).param("priceId", priceId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Chỉnh sửa giá theo cấp bậc"))))
                .andExpect(content().string(not(containsString("120.000 VNĐ"))));
        assertThat(settings.getPriceForm(priceId).getPrice().toPlainString()).isEqualTo("120000");

        mvc.perform(post(settingsUrl + "/prices/{id}/edit", priceId).with(csrf())
                        .param("serviceId", fixture.service.getId().toString())
                        .param("barberLevelId", levelId.toString()).param("price", "-25000"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("priceForm", "price"));
        assertThat(settings.getPriceForm(priceId).getPrice()).isEqualByComparingTo("120000");
        assertThat(unpaidLine.getAgreedPrice()).isEqualByComparingTo("120000");

        mvc.perform(post(settingsUrl + "/prices/{id}/edit", priceId).with(csrf())
                        .param("serviceId", fixture.service.getId().toString())
                        .param("barberLevelId", levelId.toString()).param("price", "135000"))
                .andExpect(redirectedUrl(settingsUrl));
        assertThat(settings.getPriceForm(priceId).getPrice()).isEqualByComparingTo("135000");
        assertThat(unpaidLine.getAgreedPrice()).isEqualByComparingTo("135000");
        assertThat(settings.settings().prices()).hasSize(1);

        var freePrice = settings.getPriceForm(priceId);
        freePrice.setPrice(BigDecimal.ZERO);
        settings.updatePrice(priceId, freePrice);
        assertThat(settings.getPriceForm(priceId).getPrice()).isEqualByComparingTo("0");
        assertThat(unpaidLine.getAgreedPrice()).isEqualByComparingTo("0");
        mvc.perform(get(settingsUrl)).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("/admin/catalog-settings/prices"))));

        mvc.perform(post(settingsUrl + "/levels").with(csrf())
                        .param("id", levelId.toString()).param("name", "Senior Pro")
                        .param("rankOrder", "2").param("commissionBonusPercent", "91"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tổng hoa hồng tối đa vượt 100%")));
    }

    @Test
    void assignsRealBarberCapabilitiesAndPricesAndPreservesHistory() throws Exception {
        var account = fixture.account("Thợ mới");
        var careerStartedOn = LocalDate.now(clock).minusYears(2);
        assertThat(accounts.findAvailableBarberAccounts()).extracting(item -> item.getId()).contains(account.getId());
        var level = new BarberLevelForm();
        level.setName("Senior");
        level.setRankOrder(2);
        settings.saveLevel(null, level);
        var specialty = new SpecialtyForm();
        specialty.setName("Skin fade");
        settings.saveSpecialty(null, specialty);
        var levelId = settings.settings().levels().getFirst().getId();
        var specialtyId = settings.settings().specialties().getFirst().getId();
        var price = new ServiceLevelPriceForm();
        price.setServiceId(fixture.service.getId());
        price.setBarberLevelId(levelId);
        price.setPrice(new BigDecimal("125000"));
        settings.savePrice(price);
        price.setPrice(new BigDecimal("135000"));
        settings.savePrice(price);
        assertThat(settings.settings().prices()).hasSize(1);

        mvc.perform(get("/admin/barbers/new")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Tài khoản thợ")));
        mvc.perform(post("/admin/barbers").with(csrf()).param("accountId", account.getId().toString())
                        .param("branchId", fixture.branch.getId().toString()).param("barberLevelId", levelId.toString())
                        .param("careerStartedOn", careerStartedOn.toString())
                        .param("specialtyIds", specialtyId.toString()).param("serviceIds", fixture.service.getId().toString()))
                .andExpect(redirectedUrl("/admin/barbers"));

        assertThat(pricing.resolvePrice(fixture.service.getId(), account.getId())).isEqualByComparingTo("135000");
        assertThat(catalog.getBarberProfile(account.getId()).specialties()).extracting(item -> item.name()).containsExactly("Skin fade");
        mvc.perform(get("/admin/catalog-settings")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Senior")));
        mvc.perform(get("/admin/barbers/{id}/edit", account.getId())).andExpect(status().isOk())
                .andExpect(content().string(containsString("Skin fade")))
                .andExpect(content().string(containsString("value=\"" + careerStartedOn + "\"")));

        mvc.perform(post("/admin/barbers/{id}/edit", account.getId()).with(csrf())
                        .param("bio", "Nội dung đang nhập"))
                .andExpect(view().name("admin/barbers"))
                .andExpect(model().attributeHasFieldErrors("barberForm", "branchId"))
                .andExpect(content().string(containsString("Nội dung đang nhập")))
                .andExpect(content().string(containsString("Skin fade")));

        mvc.perform(post("/admin/barbers/{id}/status", account.getId()).with(csrf()).param("active", "false"))
                .andExpect(redirectedUrl("/admin/barbers"));
        assertThat(barbers.get(account.getId()).barber().getStatus()).isEqualTo("INACTIVE");
        assertThat(barbers.get(account.getId()).services()).hasSize(1);
        assertThat(catalog.getBarberProfile(account.getId())).isNull();
    }

    @Test
    void blocksApprovalOfExpiredCertification() throws Exception {
        Long id = fixture.barber.getId();
        var today = LocalDate.now(clock);
        mvc.perform(post("/admin/barbers/{id}/certifications", id).with(csrf()).param("name", "Chứng nhận cũ")
                        .param("issuedOn", today.minusYears(2).toString()).param("expiresOn", today.minusYears(1).toString()))
                .andExpect(redirectedUrl("/admin/barbers/" + id + "/certifications"));
        Long certificateId = barbers.certifications(id).getFirst().getId();
        mvc.perform(get("/admin/barbers/{id}/certifications", id)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Chứng nhận cũ")));
        mvc.perform(post("/admin/barbers/{id}/certifications", id).with(csrf()).param("name", " "))
                .andExpect(view().name("admin/barber-certifications"))
                .andExpect(model().attributeHasFieldErrors("certificationForm", "name"))
                .andExpect(content().string(containsString("Chứng nhận cũ")));
        mvc.perform(post("/admin/barbers/{id}/certifications/{certificateId}/decision", id, certificateId).with(csrf())
                        .param("approve", "true"))
                .andExpect(flash().attribute("failure", containsString("đã hết hạn")));
        assertThat(barbers.certifications(id).getFirst().getVerificationStatus()).isEqualTo("PENDING");
    }

    @ParameterizedTest
    @ValueSource(strings = {"PENDING", "CONFIRMED", "IN_PROGRESS"})
    void protectsVerifiedCertificationAndShowsLinksForOpenAppointments(String status) throws Exception {
        var detail = fixture.detail("09:00", "09:30");
        var appointment = detail.getAppointmentSchedule().getAppointmentService().getAppointment();
        appointment.setAppointmentCode("BH-CERT-GUARD");
        setAppointmentStatus(detail, status);
        if ("IN_PROGRESS".equals(status)) {
            var pastStart = OffsetDateTime.now(clock).minusHours(4);
            detail.setStartsAt(pastStart);
            detail.setEndsAt(pastStart.plusMinutes(30));
            detail.getAppointmentSchedule().setStartsAt(detail.getStartsAt());
            detail.getAppointmentSchedule().setEndsAt(detail.getEndsAt());
        }
        Long barberId = fixture.barber.getId();
        Long certificateId = addCertificate("Chứng nhận Fade", true);
        String certificationsUrl = "/admin/barbers/" + barberId + "/certifications";
        String certificateUrl = certificationsUrl + "/" + certificateId;

        mvc.perform(get(certificateUrl + "/edit")).andExpect(status().isOk())
                .andExpect(content().string(containsString("/admin/appointments?keyword=BH-CERT-GUARD")))
                .andExpect(content().string(containsString("value=\"" + LocalDate.now(clock).plusMonths(1) + "\"")));

        mvc.perform(post(certificateUrl + "/edit").with(csrf())
                        .param("name", "Đổi tên không được phép")
                        .param("expiresOn", LocalDate.now(clock).plusMonths(3).toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("1 đơn chưa kết thúc")))
                .andExpect(content().string(containsString("BH-CERT-GUARD")))
                .andExpect(content().string(containsString("Chỉ có thể gia hạn hoặc sửa đường dẫn")))
                .andExpect(content().string(containsString("data-certificate-conflict-title=\"Chưa thể cập nhật chứng nhận\"")));
        assertThat(barbers.certifications(barberId).getFirst().getName()).isEqualTo("Chứng nhận Fade");

        var blockedDelete = mvc.perform(post(certificateUrl + "/delete").with(csrf()))
                .andExpect(redirectedUrl(certificationsUrl))
                .andExpect(flash().attributeExists("appointmentConflict"))
                .andReturn();
        mvc.perform(get(certificationsUrl).flashAttrs(blockedDelete.getFlashMap()))
                .andExpect(content().string(containsString("Chứng nhận đã duyệt đang được bảo vệ.")))
                .andExpect(content().string(containsString("data-certificate-conflict-title=\"Chưa thể xóa chứng nhận\"")))
                .andExpect(content().string(containsString("/admin/appointments?keyword=BH-CERT-GUARD")));
        assertThat(barbers.certifications(barberId)).hasSize(1);
    }

    @Test
    void allowsExtensionAndLinkChangesWhileProtectingCertificateExpiry() throws Exception {
        var detail = fixture.detail("10:00", "10:30");
        Long barberId = fixture.barber.getId();
        var expiry = LocalDate.now(clock).plusMonths(2);
        Long verifiedId = addCertificate("Bằng đã duyệt", true);
        Long pendingId = addCertificate("Bằng chờ duyệt", false);
        String certificationsUrl = "/admin/barbers/" + barberId + "/certifications";
        String verifiedUrl = certificationsUrl + "/" + verifiedId;

        mvc.perform(post(verifiedUrl + "/edit").with(csrf())
                        .param("name", "Bằng đã duyệt").param("issuer", "")
                        .param("expiresOn", expiry.toString()).param("certificateUrl", "https://example.com/updated"))
                .andExpect(redirectedUrl(certificationsUrl));
        mvc.perform(post(verifiedUrl + "/edit").with(csrf())
                        .param("name", "Bằng đã duyệt").param("expiresOn", expiry.minusDays(1).toString()))
                .andExpect(model().attributeExists("appointmentConflict"));
        mvc.perform(post(verifiedUrl + "/edit").with(csrf()).param("name", "Bằng đã duyệt"))
                .andExpect(model().attributeExists("appointmentConflict"));
        assertThat(barbers.certifications(barberId)).filteredOn(item -> item.getId().equals(verifiedId))
                .singleElement().satisfies(item -> {
                    assertThat(item.getExpiresOn()).isEqualTo(expiry);
                    assertThat(item.getCertificateUrl()).isEqualTo("https://example.com/updated");
                    assertThat(item.getVerificationStatus()).isEqualTo("VERIFIED");
                });

        mvc.perform(post(certificationsUrl + "/" + pendingId + "/delete").with(csrf()))
                .andExpect(flash().attributeExists("notice"));
        setAppointmentStatus(detail, "COMPLETED");
        mvc.perform(post(verifiedUrl + "/delete").with(csrf()))
                .andExpect(flash().attributeExists("notice"));
        assertThat(barbers.certifications(barberId)).isEmpty();
    }

    @Test
    void onlyBlocksRelatedServiceRemovalAndCountsComboOnce() throws Exception {
        var specialty = new SpecialtyForm();
        specialty.setName("Chuyên môn Fade");
        settings.saveSpecialty(null, specialty);
        Long specialtyId = settings.settings().specialties().getFirst().getId();
        fixture.service.setIsCombo(true);
        var additionalService = fixture.stamped(new Service());
        additionalService.setBranch(fixture.branch);
        additionalService.setServiceCategory(fixture.service.getServiceCategory());
        additionalService.setName("Dịch vụ không có đơn");
        additionalService.setBasePrice(new BigDecimal("50000"));
        additionalService.setStatus("ACTIVE");
        additionalService.setIsCombo(false);
        persist(additionalService);

        Long barberId = fixture.barber.getId();
        var original = barbers.getEditForm(barberId);
        original.setSpecialtyIds(Set.of(specialtyId));
        original.setServiceIds(Set.of(fixture.service.getId(), additionalService.getId()));
        barbers.update(barberId, original);

        var first = fixture.detail("09:00", "09:30");
        var firstSchedule = first.getAppointmentSchedule();
        firstSchedule.getAppointmentService().getAppointment().setAppointmentCode("BH-COMBO-GUARD");
        var nextSchedule = fixture.stamped(new AppointmentSchedule());
        nextSchedule.setAppointmentService(firstSchedule.getAppointmentService());
        nextSchedule.setServiceStage(fixture.stage);
        nextSchedule.setStartsAt(firstSchedule.getEndsAt());
        nextSchedule.setEndsAt(nextSchedule.getStartsAt().plusMinutes(15));
        nextSchedule.setStatus("PENDING");
        persist(nextSchedule);
        var next = fixture.stamped(new AppointmentDetail());
        next.setAppointmentSchedule(nextSchedule);
        next.setBarber(fixture.barber);
        next.setStartsAt(nextSchedule.getStartsAt());
        next.setEndsAt(nextSchedule.getEndsAt());
        next.setTaskDescription("Công đoạn cùng combo");
        next.setStatus("PENDING");
        persist(next);
        var cancelled = fixture.detail("11:00", "11:30");
        cancelled.getAppointmentSchedule().getAppointmentService().getAppointment().setAppointmentCode("BH-CANCELLED-GUARD");
        setAppointmentStatus(cancelled, "CANCELLED");

        String editUrl = "/admin/barbers/" + barberId + "/edit";
        String branchId = fixture.branch.getId().toString();
        String comboId = fixture.service.getId().toString();
        assertThat(barbers.openAppointments(barberId)).singleElement().satisfies(item -> {
            assertThat(item.getAppointmentCode()).isEqualTo("BH-COMBO-GUARD");
            assertThat(item.getServiceIds()).containsExactly(fixture.service.getId());
        });
        mvc.perform(post(editUrl).with(csrf()).param("branchId", branchId)
                        .param("specialtyIds", specialtyId.toString()).param("serviceIds", comboId))
                .andExpect(redirectedUrl("/admin/barbers"));
        assertThat(barbers.getEditForm(barberId).getServiceIds()).containsExactly(fixture.service.getId());

        mvc.perform(post(editUrl).with(csrf()).param("branchId", branchId).param("specialtyIds", specialtyId.toString()))
                .andExpect(model().attributeExists("appointmentConflict"))
                .andExpect(content().string(containsString("1 đơn chưa kết thúc")))
                .andExpect(content().string(containsString("/admin/appointments?keyword=BH-COMBO-GUARD")))
                .andExpect(content().string(not(containsString("BH-CANCELLED-GUARD"))));
        mvc.perform(post(editUrl).with(csrf()).param("branchId", branchId).param("serviceIds", comboId))
                .andExpect(model().attributeExists("appointmentConflict"))
                .andExpect(content().string(containsString("Chưa thể gỡ chuyên môn của thợ")));
        assertThat(barbers.getEditForm(barberId).getSpecialtyIds()).containsExactly(specialtyId);

        var newBarber = fixture.stamped(new Barber());
        newBarber.setAccount(fixture.account("Thợ nhận combo"));
        newBarber.setBranch(fixture.branch);
        newBarber.setStatus("ACTIVE");
        persist(newBarber);
        for (var assignment : List.of(first, next)) {
            assignment.setBarber(newBarber);
        }
        mvc.perform(post(editUrl).with(csrf()).param("branchId", branchId))
                .andExpect(redirectedUrl("/admin/barbers"));
        assertThat(barbers.getEditForm(barberId).getServiceIds()).isEmpty();
        assertThat(barbers.getEditForm(barberId).getSpecialtyIds()).isEmpty();
    }

    private Long addCertificate(String name, boolean verified) {
        Long barberId = fixture.barber.getId();
        var certificate = new CertificationForm();
        certificate.setName(name);
        certificate.setExpiresOn(LocalDate.now(clock).plusMonths(1));
        barbers.addCertification(barberId, certificate);
        Long id = barbers.certifications(barberId).getFirst().getId();
        if (verified) barbers.decideCertification(barberId, id, true);
        return id;
    }

    private void setAppointmentStatus(AppointmentDetail detail, String status) {
        var schedule = detail.getAppointmentSchedule();
        var service = schedule.getAppointmentService();
        detail.setStatus(status);
        schedule.setStatus(status);
        service.setStatus(status);
        service.getAppointment().setStatus(status);
        em.flush();
    }

    @Test
    void usesOnlyPublishedReviewsForCatalogBarberStats() {
        Long barberId = fixture.barber.getId();
        assertThat(reviews.getBarberStats(barberId).reviewCount()).isZero();
        assertThat(reviews.getBarberStats(barberId).avgRating()).isNull();

        addReview(new BigDecimal("5.0"), "PUBLISHED", "09:00", "09:30");
        addReview(new BigDecimal("3.0"), "PUBLISHED", "10:00", "10:30");
        addReview(new BigDecimal("1.0"), "HIDDEN", "11:00", "11:30");
        em.flush();

        var stats = reviews.getBarberStats(barberId);
        assertThat(stats.avgRating()).isEqualTo(4.0);
        assertThat(stats.reviewCount()).isEqualTo(2);
        assertThat(catalog.getBarberProfile(barberId).stats()).isEqualTo(stats);
    }

    @Test
    void roundsExactCatalogRatingAtTheHalfBoundary() throws Exception {
        for (int index = 0; index < 20; index++) {
            LocalTime start = LocalTime.of(8, 0).plusMinutes(30L * index);
            addReview(BigDecimal.valueOf(index < 3 ? 5 : 4), "PUBLISHED", start.toString(), start.plusMinutes(30).toString());
        }
        em.flush();

        var rating = catalog.getBarberProfile(fixture.barber.getId()).rating();
        assertThat(rating.total()).isEqualByComparingTo("83");
        assertThat(rating.count()).isEqualTo(20L);
        assertThat(rating.displayAverage()).isEqualByComparingTo("4.2");
        assertThat(catalog.home().averageRating()).isEqualByComparingTo("4.2");
        mvc.perform(get("/customer/barbers").param("branchId", fixture.branch.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("4,2")));
    }

    private void addReview(BigDecimal rating, String status, String start, String end) {
        var review = fixture.stamped(new Review());
        review.setAppointmentDetail(fixture.detail(start, end));
        review.setRating(rating);
        review.setStatus(status);
        persist(review);
    }
    private <T> T persist(T entity) {
        em.persist(entity);
        return entity;
    }
}
