package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.request.ComboForm;
import com.BarbershopAppointmentBooking.mvc.dto.request.ScheduleRequests;
import com.BarbershopAppointmentBooking.mvc.entity.AppointmentService;
import com.BarbershopAppointmentBooking.mvc.entity.BarberPayRate;
import com.BarbershopAppointmentBooking.mvc.entity.Branch;
import com.BarbershopAppointmentBooking.mvc.entity.Payment;
import com.BarbershopAppointmentBooking.mvc.entity.Service;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import com.BarbershopAppointmentBooking.mvc.exception.CatalogValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceStageRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:admin-service-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS barbershop")
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN") // TV1: các trang /admin/** cần đăng nhập ADMIN
@ActiveProfiles("test")
@Transactional
class AdminServiceIntegrationTest {
    @Autowired EntityManager em;

    private static final String URL = "/admin/services";

    @Autowired MockMvc mvc;
    @Autowired ScheduleService schedules;
    @Autowired ServiceRepository services;
    @Autowired ServiceStageRepository stages;
    @Autowired ServiceManagementService catalog;
    @Autowired PlatformTransactionManager transactions;
    @Autowired Clock clock;

    private ScheduleIntegrationTest fixture;

    @BeforeEach
    void setup() {
        fixture = newFixture();
    }

    @Test
    void scopesServicesAndBarbersToOneBranchAcrossPages() throws Exception {
        var other = newFixture();
        other.service.setName("Dịch vụ cơ sở khác");
        other.barber.getAccount().setFullName("Thợ cơ sở khác");
        em.flush();
        var session = new org.springframework.mock.web.MockHttpSession();
        String first = fixture.branch.getId().toString();
        String second = other.branch.getId().toString();
        mvc.perform(get(URL).session(session).param("branchId", first))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Haircut")))
                .andExpect(content().string(not(containsString(other.service.getName()))));
        mvc.perform(get("/admin/barbers/new").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Haircut")))
                .andExpect(content().string(not(containsString(other.service.getName()))))
                .andExpect(content().string(not(containsString("Thợ cơ sở khác"))));
        mvc.perform(get(URL + "/{id}/stages", other.service.getId()).session(session))
                .andExpect(status().isNotFound());
        mvc.perform(post("/admin/barbers/{id}/status", other.barber.getId()).session(session).with(csrf())
                        .param("active", "false").param("branchId", first))
                .andExpect(status().isNotFound());
        mvc.perform(get("/admin/barbers").session(session).param("branchId", second).param("q", "cơ sở"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Thợ cơ sở khác")));
        mvc.perform(get(URL + "/combos/new").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(other.service.getName())))
                .andExpect(content().string(not(containsString("Haircut"))));
        mvc.perform(post(URL + "/{id}/status", fixture.service.getId()).session(session).with(csrf())
                        .param("active", "false").param("branchId", first))
                .andExpect(status().isConflict());
        assertThat(fixture.service.getStatus()).isEqualTo("ACTIVE");
        assertThat(other.barber.getStatus()).isEqualTo("ACTIVE");
    }

    @Test
    void editsAllStagesInOneDialogAndReturnsUpdatedContentWithoutRedirects() throws Exception {
        String path = URL + "/" + fixture.service.getId() + "/stages";
        String branch = fixture.branch.getId().toString();
        String header = "X-Stage-Dialog";
        mvc.perform(post(path).with(csrf()).header(header, "true").param("branchId", branch)
                        .param("name", "Gội dưỡng").param("sequenceOrder", "2")
                        .param("estimatedDurationMinutes", "15").param("minimumGapMinutes", "5")
                        .param("commissionBaseAmount", "12345").param("required", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Đã thêm công đoạn.")));
        var second = stages.findByServiceIdOrderBySequenceOrderAsc(fixture.service.getId()).getLast();
        mvc.perform(get(path).header(header, "true").param("branchId", branch).param("edit", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<html"))))
                .andExpect(content().string(containsString("data-name=\"Cut\"")))
                .andExpect(content().string(containsString("data-name=\"Gội dưỡng\"")))
                .andExpect(content().string(containsString("data-commission-base-amount=\"12345")))
                .andExpect(content().string(not(containsString("restrictBarbers"))))
                .andExpect(content().string(not(containsString("eligibleBarberIds"))))
                .andExpect(content().string(not(containsString("Thợ đủ chuyên môn"))));
        String edit = path + "/" + second.getId() + "/edit";
        mvc.perform(post(edit).with(csrf()).header(header, "true").param("branchId", branch)
                        .param("name", "Dưỡng tóc").param("sequenceOrder", "1")
                        .param("estimatedDurationMinutes", "10").param("minimumGapMinutes", "0"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Thứ tự công đoạn đã được sử dụng")))
                .andExpect(model().attribute("stageForm", org.hamcrest.Matchers.hasProperty(
                        "name", org.hamcrest.Matchers.is("Dưỡng tóc"))));
        mvc.perform(post(edit).with(csrf()).header(header, "true").param("branchId", branch)
                        .param("name", "Dưỡng tóc").param("sequenceOrder", "2").param("_required", "on")
                        .param("estimatedDurationMinutes", "10").param("minimumGapMinutes", "0"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-minutes=\"70\"")))
                .andExpect(content().string(containsString("data-name=\"Dưỡng tóc\"")));
        assertThat(second.getIsRequired()).isFalse();
        assertThat(fixture.stage.getName()).isEqualTo("Cut");
        mvc.perform(post(path + "/" + second.getId() + "/delete").with(csrf()).header(header, "true")
                        .param("branchId", branch))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("data-minutes=\"60\"")))
                .andExpect(content().string(not(containsString("Dưỡng tóc"))));
    }

    @Test
    void showsStagesReadOnlyUntilEditAndRoutesGeneratedStagesToCombo() throws Exception {
        var combo = createComboWith(singleService("Gội dưỡng", 20));
        String path = URL + "/" + fixture.service.getId() + "/stages";
        mvc.perform(get(path)).andExpect(status().isOk())
                .andExpect(content().string(containsString("<dialog")))
                .andExpect(content().string(containsString("Chỉnh sửa")))
                .andExpect(content().string(not(containsString("Lưu công đoạn"))));
        mvc.perform(get(path).param("edit", "true")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Lưu công đoạn")));
        mvc.perform(get(URL + "/{id}/stages", combo.getId())).andExpect(status().isOk())
                .andExpect(content().string(containsString("Công đoạn được tạo từ các dịch vụ trong gói.")))
                .andExpect(content().string(containsString("/admin/services/combos/" + combo.getId() + "/edit")))
                .andExpect(content().string(not(containsString("Lưu công đoạn"))));
    }

    @Test
    void createsInactiveSingleServiceAndRequiresOneStageBeforeActivation() throws Exception {
        mvc.perform(get(URL + "/new"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Thêm dịch vụ mới")));
        mvc.perform(post(URL).with(csrf()).param("name", "Dịch vụ kiểm thử").param("combo", "true")
                        .param("basePrice", "120000")
                        .param("branchId", fixture.branch.getId().toString())
                        .param("serviceCategoryId", fixture.service.getServiceCategory().getId().toString()))
                .andExpect(status().is3xxRedirection());

        var service = services.findAll().stream()
                .filter(item -> item.getName().equals("Dịch vụ kiểm thử")).findFirst().orElseThrow();
        String detail = URL + "/" + service.getId();
        assertThat(service.getIsCombo()).isFalse();
        assertThat(service.getStatus()).isEqualTo("INACTIVE");

        mvc.perform(post(detail + "/status").with(csrf()).param("active", "true"))
                .andExpect(flash().attribute("failure", containsString("ít nhất một công đoạn")));
        mvc.perform(get(detail + "/stages"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Chưa có công đoạn.")));
        mvc.perform(post(detail + "/stages").with(csrf()).param("name", "Gội")
                        .param("sequenceOrder", "1").param("estimatedDurationMinutes", "15")
                        .param("minimumGapMinutes", "0"))
                .andExpect(redirectedUrl(detail + "/stages"));

        mvc.perform(post(detail + "/status").with(csrf()).param("active", "true"))
                .andExpect(flash().attributeExists("notice"));
        assertThat(service.getStatus()).isEqualTo("ACTIVE");

        var stage = stages.findByServiceIdOrderBySequenceOrderAsc(service.getId()).getFirst();
        mvc.perform(post(detail + "/stages/" + stage.getId() + "/delete").with(csrf()))
                .andExpect(flash().attribute("failure", containsString("ít nhất một công đoạn")));
        assertThat(stages.existsById(stage.getId())).isTrue();
    }

    @Test
    void rejectsDecimalMoneyBecauseVndHasNoFraction() throws Exception {
        var child = singleService("Gội kiểm tra số lẻ", 20);
        String branchId = fixture.branch.getId().toString();
        String categoryId = fixture.service.getServiceCategory().getId().toString();

        mvc.perform(post(URL).with(csrf()).param("name", "Dịch vụ giá lẻ")
                        .param("branchId", branchId).param("serviceCategoryId", categoryId)
                        .param("basePrice", "150000.5"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("serviceForm", "basePrice"))
                .andExpect(content().string(containsString("Giá phải là số nguyên VNĐ, không có số lẻ.")));

        mvc.perform(post(URL + "/combos").with(csrf()).param("name", "Combo giá lẻ")
                        .param("branchId", branchId).param("serviceCategoryId", categoryId)
                        .param("serviceIds", fixture.service.getId().toString(), child.getId().toString())
                        .param("basePrice", "99999.99"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("comboForm", "basePrice"));

        mvc.perform(post(URL + "/{id}/stages/{stageId}/edit", fixture.service.getId(), fixture.stage.getId())
                        .with(csrf()).param("name", "Công đoạn giá lẻ")
                        .param("sequenceOrder", "1").param("estimatedDurationMinutes", "20")
                        .param("minimumGapMinutes", "0").param("commissionBaseAmount", "100.5"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("stageForm", "commissionBaseAmount"));

        assertThat(services.findAll()).extracting(Service::getName)
                .doesNotContain("Dịch vụ giá lẻ", "Combo giá lẻ");
    }

    @Test
    void rejectsNegativeServiceComboAndStagePrices() throws Exception {
        var child = singleService("Gội kiểm tra giá", 20);
        String branchId = fixture.branch.getId().toString();
        String categoryId = fixture.service.getServiceCategory().getId().toString();

        mvc.perform(post(URL).with(csrf()).param("name", "Dịch vụ giá âm")
                        .param("branchId", branchId).param("serviceCategoryId", categoryId)
                        .param("basePrice", "-1000"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("serviceForm", "basePrice"));

        mvc.perform(post(URL + "/combos").with(csrf()).param("name", "Combo giá âm")
                        .param("branchId", branchId).param("serviceCategoryId", categoryId)
                        .param("serviceIds", fixture.service.getId().toString(), child.getId().toString())
                        .param("basePrice", "-1000"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("comboForm", "basePrice"))
                .andExpect(content().string(containsString("id=\"combo-price-server-error\"")))
                .andExpect(content().string(containsString("Giá không được âm.")));

        mvc.perform(post(URL + "/{id}/stages/{stageId}/edit", fixture.service.getId(), fixture.stage.getId())
                        .with(csrf()).param("name", "Công đoạn giá âm")
                        .param("sequenceOrder", "1").param("estimatedDurationMinutes", "20")
                        .param("minimumGapMinutes", "0").param("commissionBaseAmount", "-10"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("stageForm", "commissionBaseAmount"));

        assertThat(services.findAll()).extracting(Service::getName)
                .doesNotContain("Dịch vụ giá âm", "Combo giá âm");
        assertThat(stages.findById(fixture.stage.getId()).orElseThrow().getName()).isNotEqualTo("Công đoạn giá âm");
    }

    @Test
    void formatsTheSameServicePriceForStaffAndCustomers() throws Exception {
        var service = singleService("Cắt kiểm tra giá", 20);
        // Tiền hiển thị không có phần lẻ: 150.000,50 làm tròn thành 150.001 VNĐ ở cả trang thợ/admin và trang khách.
        service.setBasePrice(new BigDecimal("150000.50"));
        em.flush();

        mvc.perform(get(URL).param("branchId", fixture.branch.getId().toString())).andExpect(status().isOk())
                .andExpect(content().string(containsString("150.001 VNĐ")))
                .andExpect(content().string(not(containsString("150.000,5"))));
        mvc.perform(get("/customer/services").param("q", "Cắt kiểm tra giá")).andExpect(status().isOk())
                .andExpect(content().string(containsString("150.001 VNĐ")))
                .andExpect(content().string(not(containsString("150.000,5"))));

        service.setBasePrice(BigDecimal.ZERO);
        em.flush();

        mvc.perform(get(URL).param("branchId", fixture.branch.getId().toString())).andExpect(status().isOk())
                .andExpect(content().string(containsString("Miễn phí")));
        mvc.perform(get("/customer/services").param("q", "Cắt kiểm tra giá")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Miễn phí")));
    }

    @Test
    void createsEditsAndPublishesComboWithSelectedServices() throws Exception {
        var washing = singleService("Gội dưỡng", 20);
        var styling = singleService("Tạo kiểu", 30);
        String first = fixture.service.getId().toString();
        String second = washing.getId().toString();
        String third = styling.getId().toString();
        mvc.perform(get(URL + "/combos/new").param("branchId", fixture.branch.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tạo gói Combo mới")))
                .andExpect(content().string(not(containsString(">0 VNĐ<"))))
                .andExpect(content().string(containsString("Gội dưỡng")));

        mvc.perform(comboPost(URL + "/combos", "Combo thử", first, first))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("ít nhất 2 dịch vụ lẻ khác nhau")));
        mvc.perform(comboPost(URL + "/combos", "Combo thử", first, second))
                .andExpect(redirectedUrl(URL + "?tab=combos"));
        em.flush();
        em.clear();

        var combo = services.findAll().stream()
                .filter(item -> item.getName().equals("Combo thử")).findFirst().orElseThrow();
        assertThat(combo.getIsCombo()).isTrue();
        assertThat(combo.getStatus()).isEqualTo("INACTIVE");
        assertThat(combo.getComboItems()).extracting(Service::getId)
                .containsExactly(fixture.service.getId(), washing.getId());
        var initialStages = stages.findByServiceIdOrderBySequenceOrderAsc(combo.getId());
        assertThat(initialStages).extracting(ServiceStage::getEstimatedDurationMinutes)
                .containsExactly(fixture.stage.getEstimatedDurationMinutes(), 20);

        String edit = URL + "/combos/" + combo.getId() + "/edit";
        mvc.perform(get(URL + "/" + combo.getId() + "/edit"))
                .andExpect(redirectedUrl(edit));
        mvc.perform(get(edit))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Chỉnh sửa gói Combo")));
        mvc.perform(comboPost(edit, "Combo cập nhật", first, third))
                .andExpect(redirectedUrl(URL + "?tab=combos"));
        assertThat(stages.findByServiceIdOrderBySequenceOrderAsc(combo.getId()))
                .extracting(ServiceStage::getEstimatedDurationMinutes)
                .containsExactly(fixture.stage.getEstimatedDurationMinutes(), 30);
        assertThat(combo.getComboItems()).extracting(Service::getId)
                .containsExactly(fixture.service.getId(), styling.getId());

        mvc.perform(post(URL + "/" + combo.getId() + "/status").with(csrf()).param("active", "true"))
                .andExpect(flash().attributeExists("notice"));
        assertThat(combo.getStatus()).isEqualTo("ACTIVE");
        mvc.perform(get("/customer/services").param("q", "Combo cập nhật"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Combo cập nhật")));

        var withoutDiscount = catalog.getComboEditForm(combo.getId());
        withoutDiscount.setBasePrice(new BigDecimal("1000000"));
        catalog.updateCombo(combo.getId(), withoutDiscount);
        mvc.perform(get(URL).param("branchId", fixture.branch.getId().toString()).param("tab", "combos")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Không giảm giá")));
    }

    @Test
    void blocksActivationAndTransferOfActiveCatalogItemsToAClosedBranch() throws Exception {
        var draftBranch = schedules.saveBranch(null, new ScheduleRequests.BranchInput(
                "Chi nhánh tạm ngừng", "Địa chỉ kiểm thử", "0123456789", null, "Asia/Ho_Chi_Minh", 120));
        var closed = em.find(Branch.class, draftBranch.getId());
        closed.setStatus("INACTIVE");
        em.flush();

        var single = singleService("Dịch vụ kiểm tra chuyển chi nhánh", 30);
        var serviceEdit = catalog.getEditForm(single.getId());
        serviceEdit.setBranchId(closed.getId());
        assertThatThrownBy(() -> catalog.update(single.getId(), serviceEdit))
                .isInstanceOf(CatalogValidationException.class)
                .hasMessageContaining("Chi nhánh đang ngừng hoạt động");
        assertThat(catalog.get(single.getId()).getBranchId()).isEqualTo(fixture.branch.getId());

        var combo = createComboWith(single);
        catalog.setActive(combo.getId(), true);
        var comboEdit = catalog.getComboEditForm(combo.getId());
        comboEdit.setBranchId(closed.getId());
        assertThatThrownBy(() -> catalog.updateCombo(combo.getId(), comboEdit))
                .isInstanceOf(CatalogValidationException.class)
                .hasMessageContaining("Chi nhánh đang ngừng hoạt động");

        catalog.setActive(single.getId(), false);
        fixture.branch.setStatus("INACTIVE");
        em.flush();
        mvc.perform(post(URL + "/{id}/status", single.getId()).with(csrf()).param("active", "true"))
                .andExpect(flash().attribute("failure", containsString("Chi nhánh đang ngừng hoạt động")));
        assertThat(catalog.get(single.getId()).getStatus()).isEqualTo("INACTIVE");

        serviceEdit.setName("Bản nháp ở chi nhánh tạm ngừng");
        Long draftId = catalog.create(serviceEdit);
        assertThat(catalog.get(draftId).getStatus()).isEqualTo("INACTIVE");
        assertThat(catalog.get(draftId).getBranchId()).isEqualTo(closed.getId());
    }

    @Test
    void showsSavedComboTimingUntilAnAdminRefreshesTheStages() throws Exception {
        var firstStage = catalog.getStageEditForm(fixture.service.getId(), fixture.stage.getId());
        firstStage.setEstimatedDurationMinutes(30);
        catalog.saveStage(fixture.service.getId(), fixture.stage.getId(), firstStage);
        var child = singleService("Gội có khoảng nghỉ", 30);
        changeChildStage(child, 30, 20);
        var combo = createComboWith(child);
        var savedIds = stages.findByServiceIdOrderBySequenceOrderAsc(combo.getId()).stream()
                .map(ServiceStage::getId).toList();

        changeChildStage(child, 45, 20);
        String edit = URL + "/combos/" + combo.getId() + "/edit";
        mvc.perform(get(edit)).andExpect(status().isOk())
                .andExpect(content().string(containsString("data-saved-duration=\"60\"")))
                .andExpect(content().string(containsString("data-saved-slot-duration=\"80\"")))
                .andExpect(content().string(containsString("Cập nhật công đoạn từ dịch vụ lẻ")));
        mvc.perform(comboPost(edit, "Combo giữ công đoạn", fixture.service.getId().toString(), child.getId().toString()))
                .andExpect(redirectedUrl(URL + "?tab=combos"));
        assertThat(stages.findByServiceIdOrderBySequenceOrderAsc(combo.getId())).extracting(ServiceStage::getId)
                .containsExactlyElementsOf(savedIds);
        assertThat(catalog.getComboStages(combo.getId()).changed()).isTrue();

        mvc.perform(comboPost(edit, "Combo cập nhật công đoạn", child.getId().toString(), fixture.service.getId().toString())
                        .param("refreshStages", "true"))
                .andExpect(redirectedUrl(URL + "?tab=combos"));
        var updated = catalog.getComboStages(combo.getId());
        assertThat(updated.duration()).isEqualTo(75);
        assertThat(updated.slotDuration()).isEqualTo(95);
        assertThat(updated.changed()).isFalse();
        assertThat(stages.findByServiceIdOrderBySequenceOrderAsc(combo.getId()))
                .extracting(ServiceStage::getEstimatedDurationMinutes).containsExactly(30, 45);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void protectsComboStagesWithAnAppointmentOrCommissionRate(boolean withAppointment) throws Exception {
        var child = singleService("Gội cần giữ lịch sử", 30);
        var combo = createComboWith(child);
        var savedStage = stages.findByServiceIdOrderBySequenceOrderAsc(combo.getId()).getFirst();
        if (withAppointment) {
            comboInvoice(combo, savedStage, "09:00", "10:00");
        } else {
            var rate = new BarberPayRate();
            rate.setBarber(fixture.barber);
            rate.setStage(savedStage);
            rate.setCommissionPercent(new BigDecimal("20"));
            rate.setEffectiveFrom(LocalDate.now(clock));
            rate.setUpdatedAt(OffsetDateTime.now(clock));
            em.persist(rate);
        }
        em.flush();
        changeChildStage(child, 45, 0);
        String edit = URL + "/combos/" + combo.getId() + "/edit";
        mvc.perform(get(edit)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Hãy tạo gói mới")));
        assertThat(catalog.getComboStages(combo.getId()).canRefresh()).isFalse();
        mvc.perform(comboPost(edit, combo.getName(), fixture.service.getId().toString(), child.getId().toString())
                        .param("refreshStages", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Combo đã có lịch hẹn hoặc tỷ lệ hoa hồng")));
        assertThat(stages.existsById(savedStage.getId())).isTrue();
        assertThat(catalog.getComboStages(combo.getId()).changed()).isTrue();
    }

    private Service createComboWith(Service child) {
        var form = new ComboForm();
        form.setName("Combo kiểm thử với " + child.getName());
        form.setBranchId(fixture.branch.getId());
        form.setServiceCategoryId(fixture.service.getServiceCategory().getId());
        form.setBasePrice(new BigDecimal("120000"));
        form.setServiceIds(List.of(fixture.service.getId(), child.getId()));
        return services.findById(catalog.createCombo(form)).orElseThrow();
    }

    private void changeChildStage(Service child, int minutes, int gap) {
        var id = stages.findByServiceIdOrderBySequenceOrderAsc(child.getId()).getFirst().getId();
        var form = catalog.getStageEditForm(child.getId(), id);
        form.setEstimatedDurationMinutes(minutes);
        form.setMinimumGapMinutes(gap);
        catalog.saveStage(child.getId(), id, form);
    }

    @Test
    void changingComboPriceRepricesOnlyInvoicesWithoutSuccessfulCollections() throws Exception {
        var child = singleService("Gội kiểm thử hóa đơn", 20);
        mvc.perform(comboPost(URL + "/combos", "Combo kiểm thử hóa đơn",
                        fixture.service.getId().toString(), child.getId().toString()))
                .andExpect(redirectedUrl(URL + "?tab=combos"));
        var combo = services.findAll().stream().filter(item -> item.getName().equals("Combo kiểm thử hóa đơn"))
                .findFirst().orElseThrow();
        var stage = stages.findByServiceIdOrderBySequenceOrderAsc(combo.getId()).getFirst();

        var unpaid = comboInvoice(combo, stage, "09:00", "10:00");
        var partlyPaid = comboInvoice(combo, stage, "10:00", "11:00");
        var payment = fixture.stamped(new Payment());
        payment.setAppointment(partlyPaid.getAppointment());
        payment.setAmount(new BigDecimal("5000"));
        payment.setMethod("CASH");
        payment.setType("COLLECTION");
        payment.setStatus("SUCCEEDED");
        payment.setIdempotencyKey("combo-price-partial-payment");
        payment.setPaidAt(java.time.OffsetDateTime.now(clock));
        em.persist(payment);
        em.flush();

        var edit = catalog.getComboEditForm(combo.getId());
        edit.setBasePrice(new BigDecimal("21000"));
        catalog.updateCombo(combo.getId(), edit);
        assertThat(unpaid.getAgreedPrice()).isEqualByComparingTo("21000");
        assertThat(partlyPaid.getAgreedPrice()).isEqualByComparingTo("15000");

        edit.setBasePrice(BigDecimal.ZERO);
        catalog.updateCombo(combo.getId(), edit);
        assertThat(unpaid.getAgreedPrice()).isEqualByComparingTo("0");
        assertThat(partlyPaid.getAgreedPrice()).isEqualByComparingTo("15000");
        mvc.perform(get(URL).param("branchId", fixture.branch.getId().toString()).param("tab", "combos")).andExpect(status().isOk())
                .andExpect(content().string(containsString("Miễn phí")));
    }

    private AppointmentService comboInvoice(Service combo, ServiceStage stage, String start, String end) {
        var schedule = fixture.detail(start, end).getAppointmentSchedule();
        schedule.setServiceStage(stage);
        var line = schedule.getAppointmentService();
        line.setService(combo);
        line.setServiceNameSnapshot(combo.getName());
        line.setAgreedPrice(combo.getBasePrice());
        return line;
    }

    private MockHttpServletRequestBuilder comboPost(
            String url, String name, String... serviceIds) {
        return post(url).with(csrf()).param("name", name).param("basePrice", "15000")
                .param("branchId", fixture.branch.getId().toString())
                .param("serviceCategoryId", fixture.service.getServiceCategory().getId().toString())
                .param("serviceIds", serviceIds);
    }

    private Service singleService(String name, int minutes) {
        var service = fixture.stamped(new Service());
        service.setName(name);
        service.setBranch(fixture.branch);
        service.setServiceCategory(fixture.service.getServiceCategory());
        service.setBasePrice(BigDecimal.valueOf(50000));
        service.setStatus("ACTIVE");
        service.setIsCombo(false);
        em.persist(service);
        var stage = fixture.stamped(new ServiceStage());
        stage.setService(service);
        stage.setName(name);
        stage.setSequenceOrder(1);
        stage.setEstimatedDurationMinutes(minutes);
        stage.setMinimumGapMinutes(0);
        stage.setIsRequired(true);
        em.persist(stage);
        em.flush();
        return service;
    }

    @Test
    void rejectsDuplicateOrderAndPreservesStageUsedByAppointment() throws Exception {
        fixture.detail("09:00", "10:00");
        String stagePath = URL + "/" + fixture.service.getId() + "/stages";
        mvc.perform(post(stagePath).with(csrf()).param("name", "Công đoạn trùng")
                        .param("sequenceOrder", "1").param("estimatedDurationMinutes", "20")
                        .param("minimumGapMinutes", "0"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Thứ tự công đoạn đã được sử dụng")));
        mvc.perform(post(stagePath + "/" + fixture.stage.getId() + "/delete").with(csrf()))
                .andExpect(flash().attribute("failure", containsString("đã được lịch hẹn sử dụng")));
        assertThat(stages.existsById(fixture.stage.getId())).isTrue();
    }

    @Test
    void activationAndLastStageDeletionCannotBothSucceed() throws Exception {
        var transaction = new TransactionTemplate(transactions);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        var candidate = transaction.execute(status -> {
            var data = newFixture();
            catalog.setActive(data.service.getId(), false);
            return data;
        });

        Long id = candidate.service.getId();
        Long stageId = candidate.stage.getId();
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var activation = workers.submit(() -> attempt(ready, start, () -> catalog.setActive(id, true)));
            var deletion = workers.submit(() -> attempt(ready, start, () -> catalog.deleteStage(id, stageId)));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            boolean activated = activation.get(10, TimeUnit.SECONDS);
            assertThat(deletion.get(10, TimeUnit.SECONDS)).isEqualTo(!activated);
            assertThat(catalog.get(id).getStatus()).isEqualTo(activated ? "ACTIVE" : "INACTIVE");
            assertThat(stages.existsById(stageId)).isEqualTo(activated);
        }
    }

    private boolean attempt(CountDownLatch ready, CountDownLatch start, Runnable operation) throws InterruptedException {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Timed out waiting for concurrent requests");
        }
        try {
            operation.run();
            return true;
        } catch (CatalogValidationException ex) {
            return false;
        }
    }

    private ScheduleIntegrationTest newFixture() {
        var data = new ScheduleIntegrationTest();
        data.em = em;
        data.scheduleService = schedules;
        data.clock = clock;
        data.setup();
        return data;
    }
}
