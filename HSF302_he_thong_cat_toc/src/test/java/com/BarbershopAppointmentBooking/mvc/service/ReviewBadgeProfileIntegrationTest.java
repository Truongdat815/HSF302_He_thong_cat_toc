package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.request.BadgeRuleForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ReviewForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ScheduleRequests;
import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.entity.Admin;
import com.BarbershopAppointmentBooking.mvc.entity.Appointment;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentDetail;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentSchedule;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentService;
import com.BarbershopAppointmentBooking.mvc.entity.Barber;
import com.BarbershopAppointmentBooking.mvc.entity.BarberLevel;
import com.BarbershopAppointmentBooking.mvc.entity.BarberPayRate;
import com.BarbershopAppointmentBooking.mvc.entity.BarberPortfolio;
import com.BarbershopAppointmentBooking.mvc.entity.BarberSchedule;
import com.BarbershopAppointmentBooking.mvc.entity.BarberService;
import com.BarbershopAppointmentBooking.mvc.entity.BarberServiceId;
import com.BarbershopAppointmentBooking.mvc.entity.Branch;
import com.BarbershopAppointmentBooking.mvc.entity.Certification;
import com.BarbershopAppointmentBooking.mvc.entity.Customer;
import com.BarbershopAppointmentBooking.mvc.entity.Review;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceCategory;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceLevelPrice;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.ReviewRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.anonymous;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:review-badge-profile-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS barbershop")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@WithMockUser(roles = {"ADMIN", "CUSTOMER"}) // TV1: trang quản trị/khách cần đăng nhập đúng role
@Transactional
@Import(ReviewBadgeProfileIntegrationTest.TimeConfig.class)
class ReviewBadgeProfileIntegrationTest {
    @Autowired EntityManager em;

    @TestConfiguration
    static class TimeConfig {
        @Bean
        @Primary
        Clock reviewBadgeTestClock() {
            return Clock.fixed(Instant.parse("2026-12-09T01:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Autowired MockMvc mvc;
    @Autowired ScheduleService scheduleService;
    @Autowired ReviewService reviewService;
    @Autowired ReviewQueryService reviewQueryService;
    @Autowired BadgeRuleService badgeRuleService;
    @Autowired BarberProfileService barberProfileService;
    @Autowired ReviewRepository reviewRepository;
    @Autowired Clock clock;

    private Branch branch;
    private Barber barber;
    private BarberLevel masterLevel;
    private Admin admin;
    private Customer customer;
    private Customer otherCustomer;
    private com.BarbershopAppointmentBooking.mvc.entity.Service service;
    private ServiceStage stage;
    private final LocalDate targetDate = LocalDate.of(2026, 12, 10);

    @BeforeEach
    void setup() {
        branch = em.find(Branch.class, scheduleService.saveBranch(null,
                new ScheduleRequests.BranchInput("Chi nhánh Q1", "142 Lý Tự Trọng", "0901234567", null, "Asia/Ho_Chi_Minh", 120)).getId());

        masterLevel = stamped(new BarberLevel());
        masterLevel.setName("Master Barber");
        masterLevel.setRankOrder(1);
        masterLevel.setStatus("ACTIVE");
        persist(masterLevel);

        barber = stamped(new Barber());
        barber.setAccount(account("Nguyễn Minh Tuấn"));
        barber.setBranch(branch);
        barber.setBarberLevel(masterLevel);
        barber.setBio("Chuyên Fade & Pompadour");
        barber.setCareerStartedOn(LocalDate.of(2019, 1, 1));
        barber.setInstagramUrl("https://www.instagram.com/tuan.barberhub");
        barber.setStatus("ACTIVE");
        persist(barber);

        admin = stamped(new Admin());
        admin.setAccount(account("Quản Trị Viên"));
        persist(admin);

        customer = stamped(new Customer());
        customer.setAccount(account("Anh Hoàng Nam"));
        persist(customer);

        otherCustomer = stamped(new Customer());
        otherCustomer.setAccount(account("Khách Khác"));
        persist(otherCustomer);

        var category = stamped(new ServiceCategory());
        category.setName("Cắt tóc");
        category.setStatus("ACTIVE");
        persist(category);

        service = stamped(new com.BarbershopAppointmentBooking.mvc.entity.Service());
        service.setBranch(branch);
        service.setServiceCategory(category);
        service.setName("Classic Fade");
        service.setDescription("Cắt tỉa gọn gàng theo form");
        service.setBasePrice(new BigDecimal("100000.00"));
        service.setIsCombo(false);
        service.setStatus("ACTIVE");
        persist(service);

        stage = stamped(new ServiceStage());
        stage.setService(service);
        stage.setName("Cắt & Tạo kiểu");
        stage.setSequenceOrder(1);
        stage.setEstimatedDurationMinutes(60);
        stage.setMinimumGapMinutes(0);
        stage.setIsRequired(true);
        persist(stage);

        var levelPrice = stamped(new ServiceLevelPrice());
        levelPrice.setService(service);
        levelPrice.setBarberLevel(masterLevel);
        levelPrice.setPrice(new BigDecimal("150000.00"));
        levelPrice.setStatus("ACTIVE");
        persist(levelPrice);
        em.flush();

        var skill = new BarberService();
        var skillId = new BarberServiceId();
        skillId.setBarberId(barber.getId());
        skillId.setServiceId(service.getId());
        skill.setId(skillId);
        skill.setBarber(barber);
        skill.setService(service);
        persist(skill);
        em.flush();
    }

    @Test
    void enforcesCompletedStatusOwnershipDuplicateGuardAndModerationOnReviews() throws Exception {
        AppointmentDetail pendingDetail = detail(customer, "09:00", "10:00", "CONFIRMED");
        AppointmentDetail completedDetail = detail(customer, "10:00", "11:00", "COMPLETED");
        AppointmentDetail secondCompleted = detail(customer, "11:00", "12:00", "COMPLETED");

        mvc.perform(post("/reviews").with(csrf())
                        .sessionAttr("loggedInCustomerId", customer.getId())
                        .param("appointmentDetailId", pendingDetail.getId().toString())
                        .param("rating", "5")
                        .param("comment", "Chưa cắt xong"))
                .andExpect(redirectedUrl("/my-appointments?tab=COMPLETED"))
                .andExpect(flash().attribute("errorMessage", containsString("hoàn thành")));

        mvc.perform(post("/reviews").with(csrf())
                        .sessionAttr("loggedInCustomerId", otherCustomer.getId())
                        .param("appointmentDetailId", completedDetail.getId().toString())
                        .param("rating", "5")
                        .param("comment", "Đánh giá hộ"))
                .andExpect(redirectedUrl("/my-appointments?tab=COMPLETED"))
                .andExpect(flash().attribute("errorMessage", containsString("không có quyền")));
        assertThat(reviewRepository.existsByAppointmentDetailId(completedDetail.getId())).isFalse();

        mvc.perform(post("/reviews").with(csrf())
                        .sessionAttr("loggedInCustomerId", customer.getId())
                        .param("appointmentDetailId", completedDetail.getId().toString())
                        .param("rating", "6")
                        .param("returnUrl", "https://evil.example/phish"))
                .andExpect(redirectedUrl("/my-appointments?tab=COMPLETED"))
                .andExpect(flash().attributeExists("errorMessage"));

        mvc.perform(post("/reviews").with(csrf())
                        .sessionAttr("loggedInCustomerId", customer.getId())
                        .param("appointmentDetailId", completedDetail.getId().toString())
                        .param("rating", "5")
                        .param("comment", "  Fade rất mượt, giữ form đẹp!  ")
                        .param("returnUrl", "/my-appointments?tab=COMPLETED"))
                .andExpect(redirectedUrl("/my-appointments?tab=COMPLETED"))
                .andExpect(flash().attributeExists("successMessage"));

        mvc.perform(post("/reviews").with(csrf())
                        .sessionAttr("loggedInCustomerId", customer.getId())
                        .param("appointmentDetailId", completedDetail.getId().toString())
                        .param("rating", "4")
                        .param("comment", "Gửi lại lần 2"))
                .andExpect(redirectedUrl("/my-appointments?tab=COMPLETED"))
                .andExpect(flash().attribute("errorMessage", containsString("đã đánh giá")));

        var blankCommentForm = new ReviewForm();
        blankCommentForm.setAppointmentDetailId(secondCompleted.getId());
        blankCommentForm.setRating(new BigDecimal("4.0"));
        blankCommentForm.setComment("   ");
        var secondDto = reviewService.createReview(customer.getId(), blankCommentForm);
        assertThat(secondDto.getComment()).isNull();
        assertThat(secondDto.getStatus()).isEqualTo("PUBLISHED");

        var batchMap = reviewService.findByAppointmentDetailIds(
                List.of(pendingDetail.getId(), completedDetail.getId(), secondCompleted.getId()));
        assertThat(batchMap).containsOnlyKeys(completedDetail.getId(), secondCompleted.getId());

        BadgeRuleForm silver = badgeForm("Kéo Bạc", 1, new BigDecimal("4.50"), 2, "ACTIVE");
        badgeRuleService.createRule(silver);

        assertThat(reviewQueryService.getBarberStats(barber.getId()).avgRating()).isEqualTo(4.5);
        assertThat(reviewQueryService.getBarberStats(barber.getId()).badgeName()).isEqualTo("Kéo Bạc");

        Long firstReviewId = batchMap.get(completedDetail.getId()).getId();
        mvc.perform(post("/admin/reviews/{id}/status", firstReviewId).with(csrf())
                        .param("status", "HIDDEN"))
                .andExpect(redirectedUrl("/admin/reviews?tab=reviews"))
                .andExpect(flash().attributeExists("notice"));

        assertThat(reviewRepository.findById(firstReviewId)).isPresent();
        var afterHide = reviewQueryService.getBarberStats(barber.getId());
        assertThat(afterHide.reviewCount()).isEqualTo(1);
        assertThat(afterHide.avgRating()).isEqualTo(4.0);
        assertThat(afterHide.badgeName()).isNull();

        mvc.perform(get("/admin/reviews").param("tab", "reviews").param("statusFilter", "HIDDEN"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Fade rất mượt, giữ form đẹp!")));

        mvc.perform(post("/admin/reviews/{id}/status", firstReviewId).with(csrf())
                        .param("status", "PUBLISHED"))
                .andExpect(redirectedUrl("/admin/reviews?tab=reviews"));
        assertThat(reviewQueryService.getBarberStats(barber.getId()).badgeName()).isEqualTo("Kéo Bạc");
    }

    @Test
    void computesExactBigDecimalBadgeThresholdsAndRankPriority() throws Exception {
        badgeRuleService.createRule(badgeForm("Kéo Vàng", 10, new BigDecimal("4.80"), 1, "ACTIVE"));
        badgeRuleService.createRule(badgeForm("Kéo Bạc", 5, new BigDecimal("4.50"), 2, "ACTIVE"));

        var appointment = stamped(new Appointment());
        appointment.setAppointmentCode(UUID.randomUUID().toString());
        appointment.setBranch(branch);
        appointment.setCustomer(customer);
        appointment.setStatus("COMPLETED");
        appointment.setContactName("Khách A");
        appointment.setContactPhone("0909000111");
        appointment.setCancelNoticeMinutes(120);
        appointment.setPolicyAcceptedAt(OffsetDateTime.now(clock));
        persist(appointment);

        var appService = stamped(new AppointmentService());
        appService.setAppointment(appointment);
        appService.setService(service);
        appService.setLineNo(1);
        appService.setPricingBarber(barber);
        appService.setAgreedPrice(new BigDecimal("150000.00"));
        appService.setServiceNameSnapshot(service.getName());
        appService.setStatus("COMPLETED");
        persist(appService);

        var appSchedule = stamped(new AppointmentSchedule());
        appSchedule.setAppointmentService(appService);
        appSchedule.setServiceStage(stage);
        appSchedule.setStartsAt(at(targetDate, "09:00"));
        appSchedule.setEndsAt(at(targetDate, "10:00"));
        appSchedule.setStatus("COMPLETED");
        persist(appSchedule);

        Review edgeThreeStar = null;
        List<AppointmentDetail> details = new ArrayList<>();
        for (int i = 0; i < 250; i++) {
            var d = stamped(new AppointmentDetail());
            d.setAppointmentSchedule(appSchedule);
            d.setBarber(barber);
            d.setTaskDescription("Cắt #" + i);
            d.setStartsAt(appSchedule.getStartsAt());
            d.setEndsAt(appSchedule.getEndsAt());
            d.setStatus("COMPLETED");
            persist(d);
            details.add(d);
        }
        em.flush();

        for (int i = 0; i < 250; i++) {
            BigDecimal rating = i < 200 ? new BigDecimal("5.0") : (i < 249 ? new BigDecimal("4.0") : new BigDecimal("3.0"));
            var r = stamped(new Review());
            r.setAppointmentDetail(details.get(i));
            r.setRating(rating);
            r.setStatus("PUBLISHED");
            persist(r);
            if (i == 249) {
                edgeThreeStar = r;
            }
        }
        em.flush();

        var belowThreshold = reviewQueryService.getBarberStats(barber.getId());
        assertThat(belowThreshold.reviewCount()).isEqualTo(250);
        assertThat(belowThreshold.avgRating()).isEqualTo(4.8);
        assertThat(belowThreshold.badgeName()).isEqualTo("Kéo Bạc");

        edgeThreeStar.setRating(new BigDecimal("4.0"));
        em.flush();

        var atExactThreshold = reviewQueryService.getBarberStats(barber.getId());
        assertThat(atExactThreshold.reviewCount()).isEqualTo(250);
        assertThat(atExactThreshold.avgRating()).isEqualTo(4.8);
        assertThat(atExactThreshold.badgeName()).isEqualTo("Kéo Vàng");

        assertThatThrownBy(() -> badgeRuleService.createRule(badgeForm("kéo vàng", 10, new BigDecimal("4.80"), 3, "ACTIVE")))
                .isInstanceOf(Tv5ValidationException.class);
        assertThatThrownBy(() -> badgeRuleService.createRule(badgeForm("Kéo Đồng", 3, new BigDecimal("4.00"), 1, "ACTIVE")))
                .isInstanceOf(Tv5ValidationException.class);

        var badUrlForm = badgeForm("Kéo Xấu", 1, new BigDecimal("4.00"), 4, "ACTIVE");
        badUrlForm.setIconUrl("javascript:alert(1)");
        assertThatThrownBy(() -> badgeRuleService.createRule(badUrlForm))
                .isInstanceOf(Tv5ValidationException.class);

        mvc.perform(get("/admin/badges"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Thứ hạng (1 = cao nhất)")))
                .andExpect(content().string(containsString("Kéo Vàng")));

        mvc.perform(post("/admin/badges").with(csrf())
                        .param("name", "Kéo Đồng")
                        .param("rankOrder", "3")
                        .param("minimumReviewCount", "1")
                        .param("minimumAverageRating", "3.50")
                        .param("status", "INACTIVE")
                        .param("iconUrl", "/img/logo-4m1w.svg"))
                .andExpect(redirectedUrl("/admin/badges"))
                .andExpect(flash().attributeExists("notice"));

        Long createdId = badgeRuleService.getAdminPage().rules().stream()
                .filter(r -> "Kéo Đồng".equals(r.getName()))
                .findFirst().orElseThrow().getId();

        mvc.perform(post("/admin/badges/{id}/edit", createdId).with(csrf())
                        .param("name", "Kéo Đồng Pro")
                        .param("rankOrder", "3")
                        .param("minimumReviewCount", "2")
                        .param("minimumAverageRating", "3.80")
                        .param("status", "ACTIVE"))
                .andExpect(redirectedUrl("/admin/badges"));

        mvc.perform(post("/admin/badges/{id}/status", createdId).with(csrf()).param("active", "false"))
                .andExpect(redirectedUrl("/admin/badges"));
        assertThat(badgeRuleService.getRule(createdId).getStatus()).isEqualTo("INACTIVE");
    }

    @Test
    void rendersPublicProfileWithFilteredCertsPortfolioReadOnlyHoursAndLiveSlots() throws Exception {
        LocalDate branchToday = LocalDate.now(clock.withZone(ZoneId.of(branch.getTimezone())));

        Certification validCert = saveCert("Chứng chỉ Fade Quốc Tế", "VERIFIED", branchToday.plusDays(30));
        Certification perpetualCert = saveCert("Nghệ nhân Tóc Cổ Điển", "VERIFIED", null);
        saveCert("Chứng chỉ Hết Hạn", "VERIFIED", branchToday.minusDays(1));
        saveCert("Chứng chỉ Chờ Duyệt", "PENDING", branchToday.plusDays(30));

        BarberPortfolio publishedWork = savePortfolio("High Skin Fade", "/img/work-skin-fade.jpg", "PUBLISHED", 1);
        BarberPortfolio draftWork = savePortfolio("Classic Pompadour Nháp", "/img/work-pompadour.jpg", "DRAFT", 0);
        savePortfolio("Tác phẩm Lưu Trữ", "/img/work-beard-shave.jpg", "ARCHIVED", 2);

        scheduleService.saveHours(null, new ScheduleRequests.Hours(
                branch.getId(), targetDate.atTime(8, 0), targetDate.atTime(20, 0), "OPEN", null));
        scheduleService.replaceRoster(new ScheduleRequests.Roster(
                barber.getId(),
                branchToday,
                targetDate,
                List.of(new ScheduleRequests.Shift(targetDate.getDayOfWeek().getValue(),
                        LocalTime.of(9, 0), LocalTime.of(17, 0), "WORKING"))
        ));

        AppointmentDetail completed = detail(customer, "10:00", "11:00", "COMPLETED");
        var form = new ReviewForm();
        form.setAppointmentDetailId(completed.getId());
        form.setRating(new BigDecimal("5.0"));
        form.setComment("<script>alert(1)</script> Tận tâm");
        reviewService.createReview(customer.getId(), form);
        badgeRuleService.createRule(badgeForm("Kéo Vàng", 1, new BigDecimal("4.80"), 1, "ACTIVE"));

        mvc.perform(get("/customer/barbers/{id}", barber.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nguyễn Minh Tuấn")))
                .andExpect(content().string(containsString("Kéo Vàng")))
                .andExpect(content().string(containsString("150.000 VNĐ")))
                .andExpect(content().string(containsString(validCert.getName())))
                .andExpect(content().string(containsString(perpetualCert.getName())))
                .andExpect(content().string(not(containsString("Chứng chỉ Hết Hạn"))))
                .andExpect(content().string(not(containsString("Chứng chỉ Chờ Duyệt"))))
                .andExpect(content().string(containsString(publishedWork.getTitle())))
                .andExpect(content().string(not(containsString(draftWork.getTitle()))))
                .andExpect(content().string(not(containsString("Tác phẩm Lưu Trữ"))))
                .andExpect(content().string(containsString("09:00 - 17:00")))
                .andExpect(content().string(not(containsString("<script>alert(1)</script>"))))
                .andExpect(content().string(containsString("&lt;script&gt;alert(1)&lt;/script&gt;")))
                .andExpect(content().string(not(containsString("demo-mock.js"))));

        List<BarberSchedule> materializedBeforeLookup = em.createQuery("from BarberSchedule s where s.barber.id = :id", BarberSchedule.class).setParameter("id", barber.getId()).getResultList();
        assertThat(materializedBeforeLookup).isEmpty();

        mvc.perform(get("/customer/barber-profile").param("id", barber.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nguyễn Minh Tuấn")));

        mvc.perform(post("/admin/portfolios/{id}/status", draftWork.getId()).with(csrf()).param("status", "PUBLISHED"))
                .andExpect(redirectedUrl("/admin/reviews?tab=portfolios"))
                .andExpect(flash().attributeExists("notice"));

        mvc.perform(get("/customer/barbers/{id}", barber.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(draftWork.getTitle())));

        mvc.perform(get("/customer/barbers/{id}/fragments/available-slots", barber.getId()).with(anonymous())
                        .param("date", targetDate.toString())
                        .param("serviceId", service.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/html"))
                .andExpect(content().string(containsString("data-reason=\"AVAILABLE\"")))
                .andExpect(content().string(containsString("data-duration=\"60\"")))
                .andExpect(content().string(containsString(">09:00</a>")))
                .andExpect(content().string(containsString("date=" + targetDate)))
                .andExpect(content().string(containsString("serviceId=" + service.getId())));

        mvc.perform(get("/customer/barbers/{id}/fragments/available-slots", barber.getId()).with(anonymous())
                        .param("date", branchToday.plusDays(30).toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-reason=\"UNAVAILABLE\"")))
                .andExpect(content().string(not(containsString("href="))));
    }

    @Test
    void returns404ForMissingOrInactiveBarberAccountOrBranch() throws Exception {
        mvc.perform(get("/customer/barbers/{id}", 999999L)).andExpect(status().isNotFound());
        mvc.perform(get("/customer/barber-profile").param("id", "999999")).andExpect(status().isNotFound());
        mvc.perform(get("/customer/barbers/{id}/fragments/available-slots", 999999L)).andExpect(status().isNotFound());

        barber.setStatus("INACTIVE");
        em.flush();
        mvc.perform(get("/customer/barbers/{id}", barber.getId())).andExpect(status().isNotFound());
        mvc.perform(get("/customer/barbers/{id}/fragments/available-slots", barber.getId())).andExpect(status().isNotFound());
        assertThatThrownBy(() -> barberProfileService.getPublicProfile(barber.getId()))
                .isInstanceOf(Tv5ValidationException.class);

        barber.setStatus("ACTIVE");
        barber.getAccount().setStatus("INACTIVE");
        em.flush();
        mvc.perform(get("/customer/barbers/{id}", barber.getId())).andExpect(status().isNotFound());

        barber.getAccount().setStatus("ACTIVE");
        branch.setStatus("INACTIVE");
        em.flush();
        mvc.perform(get("/customer/barbers/{id}", barber.getId())).andExpect(status().isNotFound());
    }

    @Test
    void coversEmptyProfileBatchStatsAndAdminValidationPaths() throws Exception {
        assertThat(reviewQueryService.getStatsForBarbers(List.of())).isEmpty();
        assertThat(reviewQueryService.getBarberStats(null).reviewCount()).isZero();

        mvc.perform(get("/customer/barber-profile"))
                .andExpect(redirectedUrl("/customer/barbers"));
        mvc.perform(get("/customer/barber-profile.html").param("id", barber.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Chưa có đánh giá nào được công khai")));

        var profileData = barberProfileService.getPublicProfile(barber.getId());
        assertThat(profileData.ratingDistribution()).hasSize(5);
        assertThat(profileData.upcomingDates()).hasSize(7);
        assertThat(profileData.weeklySchedule()).hasSize(7);

        badgeRuleService.createRule(badgeForm("Kéo Vàng", 1, new BigDecimal("4.80"), 1, "ACTIVE"));
        Long ruleId = badgeRuleService.getAdminPage().rules().getFirst().getId();

        mvc.perform(get("/admin/badges").param("editId", ruleId.toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Chỉnh sửa quy tắc danh hiệu")));

        mvc.perform(post("/admin/badges").with(csrf())
                        .param("name", "Kéo Vàng")
                        .param("rankOrder", "2")
                        .param("minimumReviewCount", "1")
                        .param("minimumAverageRating", "4.50")
                        .param("status", "ACTIVE"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tên danh hiệu đã tồn tại.")));

        AppointmentDetail completed = detail(customer, "14:00", "15:00", "COMPLETED");
        var form = new ReviewForm();
        form.setAppointmentDetailId(completed.getId());
        form.setRating(new BigDecimal("5.0"));
        form.setComment("Rất hài lòng");
        var review = reviewService.createReview(customer.getId(), form);

        var previews = badgeRuleService.getLiveQualificationPreview();
        assertThat(previews).anySatisfy(p -> {
            assertThat(p.barberId()).isEqualTo(barber.getId());
            assertThat(p.qualifiedBadgeName()).isEqualTo("Kéo Vàng");
        });

        mvc.perform(post("/admin/reviews/{id}/status", review.getId()).with(csrf()).param("status", "DELETED"))
                .andExpect(redirectedUrl("/admin/reviews?tab=reviews"))
                .andExpect(flash().attributeExists("failure"));

        var draft = savePortfolio("Mẫu Nháp", "/img/work-pompadour.jpg", "DRAFT", 0);
        mvc.perform(get("/admin/reviews").param("tab", "portfolios").param("statusFilter", "DRAFT"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mẫu Nháp")));
        mvc.perform(post("/admin/portfolios/{id}/status", draft.getId()).with(csrf()).param("status", "REMOVED"))
                .andExpect(redirectedUrl("/admin/reviews?tab=portfolios"))
                .andExpect(flash().attributeExists("failure"));
    }

    @Test
    void supportsHalfStarRatingsRoundsAverageToOneDecimalAndEnforcesBadgeCommissionCap() throws Exception {
        AppointmentDetail first = detail(customer, "10:00", "11:00", "COMPLETED");
        AppointmentDetail second = detail(customer, "11:30", "12:30", "COMPLETED");

        mvc.perform(post("/reviews").with(csrf())
                        .sessionAttr("loggedInCustomerId", customer.getId())
                        .param("appointmentDetailId", first.getId().toString())
                        .param("rating", "4.3")
                        .param("comment", "Không hợp lệ bước lẻ 0.3"))
                .andExpect(redirectedUrl("/my-appointments?tab=COMPLETED"))
                .andExpect(flash().attributeExists("errorMessage"));
        assertThat(reviewRepository.existsByAppointmentDetailId(first.getId())).isFalse();

        mvc.perform(post("/reviews").with(csrf())
                        .sessionAttr("loggedInCustomerId", customer.getId())
                        .param("appointmentDetailId", first.getId().toString())
                        .param("rating", "4.5")
                        .param("comment", "Cắt gọn gàng, 4.5 sao"))
                .andExpect(redirectedUrl("/my-appointments?tab=COMPLETED"))
                .andExpect(flash().attributeExists("successMessage"));

        Review savedFirst = reviewRepository.findByAppointmentDetailId(first.getId()).orElseThrow();
        assertThat(savedFirst.getRating()).isEqualByComparingTo("4.5");

        var secondForm = new ReviewForm();
        secondForm.setAppointmentDetailId(second.getId());
        secondForm.setRating(new BigDecimal("4.0"));
        secondForm.setComment("Đúng giờ");
        reviewService.createReview(customer.getId(), secondForm);

        // (4.5 + 4.0) / 2 = 4.25 -> HALF_UP to 1 decimal place = 4.3
        var stats = reviewQueryService.getBarberStats(barber.getId());
        assertThat(stats.reviewCount()).isEqualTo(2);
        assertThat(stats.avgRating()).isEqualTo(4.3);

        // Both 4.5 and 4.0 merge into the 4-star bucket
        var profile = barberProfileService.getPublicProfile(barber.getId());
        var fourStarBucket = profile.ratingDistribution().stream()
                .filter(b -> b.stars() == 4).findFirst().orElseThrow();
        assertThat(fourStarBucket.count()).isEqualTo(2);
        assertThat(fourStarBucket.percent()).isEqualTo(100);

        mvc.perform(get("/customer/barbers/{id}", barber.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("star_half")))
                .andExpect(content().string(containsString("4,5")))
                .andExpect(content().string(containsString("Chưa có ảnh tác phẩm nào.")));

        mvc.perform(get("/admin/reviews"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("4.5/5")))
                .andExpect(content().string(containsString("duyệt hiển thị tác phẩm")));

        // Branch default shift tier max = 10%, add a 60% base rate -> remaining badge cap = 30%
        BarberPayRate rate = new BarberPayRate();
        rate.setBarber(barber);
        rate.setStage(stage);
        rate.setEffectiveFrom(LocalDate.of(2026, 12, 1));
        rate.setCommissionPercent(new BigDecimal("60.00"));
        rate.setUpdatedAt(OffsetDateTime.now(clock));
        persist(rate);
        em.flush();

        assertThat(badgeRuleService.getAdminPage().maxAllowedBonusPercent()).isEqualByComparingTo("30.00");

        BadgeRuleForm overCap = badgeForm("Kéo Quá Trần", 1, new BigDecimal("4.00"), 1, "ACTIVE");
        overCap.setCommissionBonusPercent(new BigDecimal("30.01"));
        assertThatThrownBy(() -> badgeRuleService.createRule(overCap))
                .isInstanceOf(Tv5ValidationException.class);

        mvc.perform(post("/admin/badges").with(csrf())
                        .param("name", "Kéo Vàng Thưởng")
                        .param("rankOrder", "1")
                        .param("minimumReviewCount", "1")
                        .param("minimumAverageRating", "4.00")
                        .param("commissionBonusPercent", "30.00")
                        .param("status", "ACTIVE"))
                .andExpect(redirectedUrl("/admin/badges"))
                .andExpect(flash().attributeExists("notice"));

        mvc.perform(get("/admin/badges"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("+30%")))
                .andExpect(content().string(not(containsString("rounded-DEFAULT"))));
    }

    private <T> T stamped(T entity) {
        var wrapper = new BeanWrapperImpl(entity);
        var now = OffsetDateTime.now(clock);
        if (wrapper.isWritableProperty("createdAt")) {
            wrapper.setPropertyValue("createdAt", now);
        }
        if (wrapper.isWritableProperty("updatedAt")) {
            wrapper.setPropertyValue("updatedAt", now);
        }
        return entity;
    }

    private Account account(String name) {
        var acc = stamped(new Account());
        acc.setFullName(name);
        acc.setPhone(UUID.randomUUID().toString().substring(0, 15));
        acc.setPasswordHash("unused-test-password-hash");
        acc.setStatus("ACTIVE");
        return persist(acc);
    }

    private OffsetDateTime at(LocalDate d, String time) {
        return d.atTime(LocalTime.parse(time)).atZone(ZoneId.of(branch.getTimezone())).toOffsetDateTime();
    }

    private AppointmentDetail detail(Customer owner, String start, String end, String status) {
        var appointment = stamped(new Appointment());
        appointment.setAppointmentCode("BH-" + UUID.randomUUID().toString().substring(0, 8));
        appointment.setBranch(branch);
        appointment.setCustomer(owner);
        appointment.setStatus(status);
        appointment.setContactName(owner.getAccount().getFullName());
        appointment.setContactPhone("0901234567");
        appointment.setCancelNoticeMinutes(120);
        appointment.setPolicyAcceptedAt(OffsetDateTime.now(clock));
        persist(appointment);

        var line = stamped(new AppointmentService());
        line.setAppointment(appointment);
        line.setService(service);
        line.setLineNo(1);
        line.setPricingBarber(barber);
        line.setAgreedPrice(new BigDecimal("150000.00"));
        line.setServiceNameSnapshot(service.getName());
        line.setStatus(status);
        persist(line);

        var visit = stamped(new AppointmentSchedule());
        visit.setAppointmentService(line);
        visit.setServiceStage(stage);
        visit.setStartsAt(at(targetDate, start));
        visit.setEndsAt(at(targetDate, end));
        visit.setStatus(status);
        persist(visit);

        var detail = stamped(new AppointmentDetail());
        detail.setAppointmentSchedule(visit);
        detail.setBarber(barber);
        detail.setTaskDescription(stage.getName());
        detail.setStartsAt(visit.getStartsAt());
        detail.setEndsAt(visit.getEndsAt());
        detail.setStatus(status);
        persist(detail);
        em.flush();
        return detail;
    }

    private Certification saveCert(String name, String status, LocalDate expiresOn) {
        var cert = stamped(new Certification());
        cert.setBarber(barber);
        cert.setName(name);
        cert.setIssuer("4M1W Academy");
        cert.setIssuedOn(LocalDate.of(2025, 1, 1));
        cert.setExpiresOn(expiresOn);
        cert.setCertificateUrl("https://certs.example.com/" + UUID.randomUUID());
        cert.setVerificationStatus(status);
        persist(cert);
        em.flush();
        return cert;
    }

    private BarberPortfolio savePortfolio(String title, String imageUrl, String status, int sortOrder) {
        var item = stamped(new BarberPortfolio());
        item.setBarber(barber);
        item.setTitle(title);
        item.setImageUrl(imageUrl);
        item.setCaption("Tác phẩm mẫu");
        item.setSortOrder(sortOrder);
        item.setStatus(status);
        persist(item);
        em.flush();
        return item;
    }

    private static BadgeRuleForm badgeForm(String name, int minReviews, BigDecimal minAvg, int rankOrder, String status) {
        var form = new BadgeRuleForm();
        form.setName(name);
        form.setMinimumReviewCount(minReviews);
        form.setMinimumAverageRating(minAvg);
        form.setRankOrder(rankOrder);
        form.setStatus(status);
        return form;
    }
    private <T> T persist(T entity) {
        em.persist(entity);
        return entity;
    }
}
