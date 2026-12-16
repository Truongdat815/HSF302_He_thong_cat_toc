package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.request.BarberLevelForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ServiceLevelPriceForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.SpecialtyForm;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentDetail;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentSchedule;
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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
        for (String path : new String[]{"/customer/home", "/customer/barbers", "/customer/booking-step3-time",
                "/admin/barbers", "/admin/services"}) {
            mvc.perform(get(path + ".html"))
                    .andExpect(redirectedUrl(path));
        }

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
                        .param("specialtyIds", specialtyId.toString()).param("serviceIds", fixture.service.getId().toString()))
                .andExpect(redirectedUrl("/admin/barbers"));

        assertThat(pricing.resolvePrice(fixture.service.getId(), account.getId())).isEqualByComparingTo("135000");
        assertThat(catalog.getBarberProfile(account.getId()).specialties()).extracting(item -> item.name()).containsExactly("Skin fade");
        mvc.perform(get("/admin/catalog-settings")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Senior")));
        mvc.perform(get("/admin/barbers/{id}/edit", account.getId())).andExpect(status().isOk())
                .andExpect(content().string(containsString("Skin fade")));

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
