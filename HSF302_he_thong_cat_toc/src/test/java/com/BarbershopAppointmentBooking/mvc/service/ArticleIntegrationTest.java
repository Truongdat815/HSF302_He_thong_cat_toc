package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.request.ArticleForm;
import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.entity.Admin;
import com.BarbershopAppointmentBooking.mvc.entity.Article;
import com.BarbershopAppointmentBooking.mvc.entity.Branch;
import com.BarbershopAppointmentBooking.mvc.entity.Service;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceCategory;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.ArticleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ArticleServiceRepository;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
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
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:article-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS barbershop")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN") // TV1: trang quản trị/khách cần đăng nhập đúng role
@Transactional
@Import(ArticleIntegrationTest.MutableClockConfig.class)
class ArticleIntegrationTest {
    @Autowired EntityManager em;

    private static final Instant INITIAL_INSTANT = Instant.parse("2026-12-10T02:00:00Z");

    @TestConfiguration
    static class MutableClockConfig {
        private final AtomicReference<Instant> currentInstant = new AtomicReference<>(INITIAL_INSTANT);

        @Bean
        @Primary
        Clock testArticleClock() {
            return new Clock() {
                @Override
                public ZoneId getZone() {
                    return ZoneOffset.UTC;
                }

                @Override
                public Clock withZone(ZoneId zone) {
                    return Clock.fixed(currentInstant.get(), zone);
                }

                @Override
                public Instant instant() {
                    return currentInstant.get();
                }
            };
        }

        void setInstant(Instant instant) {
            currentInstant.set(instant);
        }
    }

    @Autowired
    MockMvc mvc;
    @Autowired
    ArticleManagementService articleService;
    @Autowired
    ArticleRepository articleRepository;
    @Autowired
    ArticleServiceRepository articleServiceRepository;
    @Autowired
    Clock clock;
    @Autowired
    MutableClockConfig clockConfig;

    private Admin admin;
    private Branch activeBranch;
    private Branch inactiveBranch;
    private ServiceCategory activeCategory;
    private ServiceCategory inactiveCategory;
    private Service activeService1;
    private Service activeService2;
    private Service inactiveService;

    @BeforeEach
    void setup() {
        clockConfig.setInstant(INITIAL_INSTANT);

        Account adminAccount = createAccount("Nguyễn Quản Trị");
        admin = stamped(new Admin());
        admin.setAccount(adminAccount);
        persist(admin);

        activeBranch = createBranch("Chi nhánh Quận 1", "ACTIVE");
        inactiveBranch = createBranch("Chi nhánh Tạm Đóng", "INACTIVE");

        activeCategory = createCategory("Cắt & Tạo Kiểu", "ACTIVE");
        inactiveCategory = createCategory("Danh Mục Ẩn", "INACTIVE");

        activeService1 = createService("Cắt tóc Classic", activeBranch, activeCategory, new BigDecimal("120000"), "ACTIVE", 45);
        activeService2 = createService("Gội đầu dưỡng sinh", activeBranch, activeCategory, new BigDecimal("85000"), "ACTIVE", 30);
        inactiveService = createService("Dịch vụ Ngừng", activeBranch, activeCategory, new BigDecimal("90000"), "INACTIVE", 20);
        em.flush();
    }

    @Test
    void adminCrudNormalizesVietnameseSlugsAndUpdatesLinkedServices() throws Exception {
        mvc.perform(get("/admin/articles").param("showForm", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tạo bài viết mới")));

        mvc.perform(post("/admin/articles").with(csrf())
                        .param("adminId", "999999")
                        .param("title", "Bí quyết giữ nếp tóc Đẹp chuẩn 2026")
                        .param("slug", "")
                        .param("summary", "Hướng dẫn chọn sáp vuốt tóc phù hợp.")
                        .param("content", "Bước 1: Sấy tạo phom.\nBước 2: Vuốt sáp đều tay.")
                        .param("coverImageUrl", "/img/hero-barbershop.jpg")
                        .param("status", "DRAFT")
                        .param("serviceIds", activeService1.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/articles"))
                .andExpect(flash().attributeExists("notice"));

        Article created = articleRepository.findBySlug("bi-quyet-giu-nep-toc-dep-chuan-2026").orElseThrow();
        assertThat(created.getAdmin().getId()).isEqualTo(admin.getId());
        assertThat(created.getStatus()).isEqualTo("DRAFT");
        assertThat(created.getPublishedAt()).isNull();
        assertThat(articleServiceRepository.findByIdArticleId(created.getId()))
                .extracting(link -> link.getId().getServiceId())
                .containsExactly(activeService1.getId());

        mvc.perform(get("/admin/articles").param("editId", created.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Chỉnh sửa bài viết")))
                .andExpect(content().string(containsString("bi-quyet-giu-nep-toc-dep-chuan-2026")));

        mvc.perform(post("/admin/articles/{id}/edit", created.getId()).with(csrf())
                        .param("title", "Kinh nghiệm Chăm Sóc Tóc Đẹp")
                        .param("slug", "  Đẹp   Chuẩn Quý Ông!! ")
                        .param("summary", "Cập nhật tóm tắt mới.")
                        .param("content", "Nội dung chi tiết đã cập nhật.")
                        .param("coverImageUrl", "https://cdn.example.com/articles/cover.jpg")
                        .param("status", "DRAFT")
                        .param("serviceIds", activeService1.getId().toString(), activeService2.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/articles"))
                .andExpect(flash().attributeExists("notice"));

        Article updated = articleRepository.findById(created.getId()).orElseThrow();
        assertThat(updated.getSlug()).isEqualTo("dep-chuan-quy-ong");
        assertThat(updated.getCoverImageUrl()).isEqualTo("https://cdn.example.com/articles/cover.jpg");
        assertThat(articleServiceRepository.findByIdArticleId(updated.getId()))
                .extracting(link -> link.getId().getServiceId())
                .containsExactlyInAnyOrder(activeService1.getId(), activeService2.getId());

        mvc.perform(get("/admin/articles/{id}/edit", updated.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Chỉnh sửa bài viết")));

        mvc.perform(post("/admin/articles/{id}/edit", updated.getId()).with(csrf())
                        .param("title", "Kinh nghiệm Chăm Sóc Tóc Đẹp")
                        .param("slug", "dep-chuan-quy-ong")
                        .param("content", "Nội dung bỏ dịch vụ liên kết.")
                        .param("status", "PUBLISHED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/articles"));

        Article publishedViaEdit = articleRepository.findById(updated.getId()).orElseThrow();
        assertThat(publishedViaEdit.getStatus()).isEqualTo("PUBLISHED");
        assertThat(publishedViaEdit.getPublishedAt()).isNotNull();
        assertThat(articleServiceRepository.findByIdArticleId(updated.getId())).isEmpty();

        mvc.perform(get("/admin/articles").param("status", "PUBLISHED").param("q", "Chăm Sóc"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Kinh nghiệm Chăm Sóc Tóc Đẹp")))
                .andExpect(content().string(containsString("/customer/articles/dep-chuan-quy-ong")));

        mvc.perform(get("/admin/articles/new"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tạo bài viết mới")));

        mvc.perform(post("/admin/articles").with(csrf())
                        .param("title", "")
                        .param("content", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Vui lòng nhập tiêu đề bài viết.")));
    }

    @Test
    void rejectsDuplicateSlugUnsafeCoverUrlAndInactiveServiceLinks() throws Exception {
        ArticleForm first = validForm("Chăm sóc râu chuẩn Barber", "cham-soc-rau", "PUBLISHED", Set.of(activeService1.getId()));
        articleService.createArticle(admin.getId(), first);
        var draft = articleService.createArticle(admin.getId(), validForm("Bài nháp", "bai-nhap-rieng", "DRAFT", Set.of()));

        mvc.perform(post("/admin/articles/{id}/edit", draft.getId()).with(csrf())
                        .param("title", "Bài cố tình trùng slug")
                        .param("slug", "cham-soc-rau")
                        .param("content", "Nội dung hợp lệ")
                        .param("status", "DRAFT"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Đường dẫn (slug) bài viết đã tồn tại.")));

        ArticleForm duplicateSlug = validForm("Chăm sóc râu 2", "Chăm Sóc Râu", "DRAFT", Set.of());
        assertThatThrownBy(() -> articleService.createArticle(admin.getId(), duplicateSlug))
                .isInstanceOf(Tv5ValidationException.class)
                .hasMessage("Đường dẫn (slug) bài viết đã tồn tại.");

        mvc.perform(post("/admin/articles").with(csrf())
                        .param("title", "Bài trùng slug")
                        .param("slug", "cham-soc-rau")
                        .param("content", "Nội dung hợp lệ")
                        .param("status", "DRAFT"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Đường dẫn (slug) bài viết đã tồn tại.")));

        ArticleForm jsUrl = validForm("Bài XSS URL", "bai-xss-url", "DRAFT", Set.of());
        jsUrl.setCoverImageUrl("javascript:alert(1)");
        assertThatThrownBy(() -> articleService.createArticle(admin.getId(), jsUrl))
                .isInstanceOf(Tv5ValidationException.class);

        ArticleForm dataUrl = validForm("Bài Data URL", "bai-data-url", "DRAFT", Set.of());
        dataUrl.setCoverImageUrl("data:text/html,<script>alert(1)</script>");
        assertThatThrownBy(() -> articleService.createArticle(admin.getId(), dataUrl))
                .isInstanceOf(Tv5ValidationException.class);

        mvc.perform(post("/admin/articles").with(csrf())
                        .param("title", "Bài ảnh không an toàn")
                        .param("content", "Nội dung")
                        .param("coverImageUrl", "javascript:alert(1)")
                        .param("status", "DRAFT"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("https://")));

        ArticleForm withInactiveSvc = validForm("Bài gắn dịch vụ tắt", "bai-dv-tat", "DRAFT", Set.of(inactiveService.getId()));
        assertThatThrownBy(() -> articleService.createArticle(admin.getId(), withInactiveSvc))
                .isInstanceOf(Tv5ValidationException.class);

        Service svcInInactiveBranch = createService("Cắt chi nhánh đóng", inactiveBranch, activeCategory, new BigDecimal("50000"), "ACTIVE", 20);
        Service svcInInactiveCategory = createService("Cắt danh mục đóng", activeBranch, inactiveCategory, new BigDecimal("50000"), "ACTIVE", 20);
        em.flush();

        ArticleForm withInactiveBranchSvc = validForm("Bài CN đóng", "bai-cn-dong", "DRAFT", Set.of(svcInInactiveBranch.getId()));
        assertThatThrownBy(() -> articleService.createArticle(admin.getId(), withInactiveBranchSvc))
                .isInstanceOf(Tv5ValidationException.class);

        ArticleForm withInactiveCatSvc = validForm("Bài DM đóng", "bai-dm-dong", "DRAFT", Set.of(svcInInactiveCategory.getId()));
        assertThatThrownBy(() -> articleService.createArticle(admin.getId(), withInactiveCatSvc))
                .isInstanceOf(Tv5ValidationException.class);
    }

    @Test
    void lifecycleDraftPublishArchiveStampsAndPreservesPublishedAtAndControlsCustomerVisibility() throws Exception {
        var draft = articleService.createArticle(
                admin.getId(),
                validForm("Xu hướng Undercut 2026", "xu-huong-undercut-2026", "DRAFT", Set.of(activeService1.getId()))
        );
        assertThat(draft.getPublishedAt()).isNull();

        mvc.perform(get("/customer/articles"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Xu hướng Undercut 2026"))));

        mvc.perform(get("/customer/articles/xu-huong-undercut-2026"))
                .andExpect(status().isNotFound());

        Instant publishInstant = Instant.parse("2026-12-10T05:30:00Z");
        clockConfig.setInstant(publishInstant);

        mvc.perform(post("/admin/articles/{id}/status", draft.getId()).with(csrf()).param("status", "PUBLISHED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/articles"))
                .andExpect(flash().attributeExists("notice"));

        Article publishedEntity = articleRepository.findById(draft.getId()).orElseThrow();
        assertThat(publishedEntity.getStatus()).isEqualTo("PUBLISHED");
        assertThat(publishedEntity.getPublishedAt()).isEqualTo(OffsetDateTime.ofInstant(publishInstant, ZoneOffset.UTC));

        mvc.perform(get("/customer/articles"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Xu hướng Undercut 2026")));

        mvc.perform(get("/customer/articles/xu-huong-undercut-2026"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cắt tóc Classic")))
                .andExpect(content().string(containsString("120.000 VNĐ")))
                .andExpect(content().string(containsString("45 phút")))
                .andExpect(content().string(containsString(
                        "/booking?serviceId=" + activeService1.getId() + "&amp;branchId=" + activeBranch.getId())));

        clockConfig.setInstant(Instant.parse("2026-12-11T09:00:00Z"));
        ArticleForm reEdit = validForm("Xu hướng Undercut 2026 (Bản sửa)", "xu-huong-undercut-2026", "PUBLISHED", Set.of(activeService1.getId()));
        articleService.updateArticle(draft.getId(), reEdit);

        Article reEditedEntity = articleRepository.findById(draft.getId()).orElseThrow();
        assertThat(reEditedEntity.getPublishedAt()).isEqualTo(OffsetDateTime.ofInstant(publishInstant, ZoneOffset.UTC));
        assertThat(reEditedEntity.getUpdatedAt()).isEqualTo(OffsetDateTime.ofInstant(Instant.parse("2026-12-11T09:00:00Z"), ZoneOffset.UTC));

        clockConfig.setInstant(Instant.parse("2026-12-12T10:00:00Z"));
        mvc.perform(post("/admin/articles/{id}/status", draft.getId()).with(csrf()).param("status", "ARCHIVED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("notice"));

        Article archivedEntity = articleRepository.findById(draft.getId()).orElseThrow();
        assertThat(archivedEntity.getStatus()).isEqualTo("ARCHIVED");
        assertThat(archivedEntity.getPublishedAt()).isEqualTo(OffsetDateTime.ofInstant(publishInstant, ZoneOffset.UTC));

        mvc.perform(get("/customer/articles"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Xu hướng Undercut 2026"))));

        mvc.perform(get("/customer/articles/xu-huong-undercut-2026"))
                .andExpect(status().isNotFound());

        mvc.perform(post("/admin/articles/{id}/status", draft.getId()).with(csrf()).param("status", "INVALID"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("failure"));
    }

    @Test
    void hidesDeactivatedLinkedServiceAndEscapesXssContent() throws Exception {
        ArticleForm form = new ArticleForm();
        form.setTitle("Bài viết <script>alert('title')</script> kiểm tra XSS");
        form.setSlug("bai-kiem-tra-xss");
        form.setSummary("Tóm tắt <script>alert('summary')</script>");
        form.setContent("Đoạn 1.\n<script>alert('xss')</script>\nĐoạn 2.");
        form.setStatus("PUBLISHED");
        form.setServiceIds(Set.of(activeService1.getId(), activeService2.getId()));
        articleService.createArticle(admin.getId(), form);

        activeService2.setStatus("INACTIVE");
        persist(activeService2);
        em.flush();

        mvc.perform(get("/customer/articles/bai-kiem-tra-xss"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cắt tóc Classic")))
                .andExpect(content().string(not(containsString("Gội đầu dưỡng sinh"))))
                .andExpect(content().string(not(containsString("<script>alert('xss')</script>"))))
                .andExpect(content().string(not(containsString("<script>alert('title')</script>"))))
                .andExpect(content().string(containsString("&lt;script&gt;alert(")));

        mvc.perform(get("/admin/articles"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("<script>alert('title')</script>"))))
                .andExpect(content().string(containsString("&lt;script&gt;alert(")));
    }

    @Test
    void paginatesPublishedArticlesFiltersByServiceAndShowsRelatedArticles() throws Exception {
        for (int i = 1; i <= 7; i++) {
            clockConfig.setInstant(INITIAL_INSTANT.plusSeconds(i * 60L));
            Set<Long> services = (i % 2 == 0) ? Set.of(activeService1.getId()) : Set.of(activeService2.getId());
            articleService.createArticle(
                    admin.getId(),
                    validForm("Cẩm nang số " + i, "cam-nang-so-" + i, "PUBLISHED", services)
            );
        }

        mvc.perform(get("/customer/articles.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("1-6")))
                .andExpect(content().string(containsString("7")));

        mvc.perform(get("/customer/articles").param("page", "2"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("7-7")))
                .andExpect(content().string(containsString("Cẩm nang số 1")));

        mvc.perform(get("/customer/articles").param("serviceId", activeService1.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cẩm nang số 2")))
                .andExpect(content().string(not(containsString("Cẩm nang số 1"))));

        var detail = articleService.getPublishedArticleBySlug("cam-nang-so-7");
        assertThat(detail.relatedArticles()).hasSize(3);
        assertThat(detail.relatedArticles())
                .extracting(card -> card.id())
                .doesNotContain(detail.article().id());
    }

    private ArticleForm validForm(String title, String slug, String status, Set<Long> serviceIds) {
        ArticleForm form = new ArticleForm();
        form.setTitle(title);
        form.setSlug(slug);
        form.setSummary("Tóm tắt: " + title);
        form.setContent("Nội dung chi tiết cho " + title);
        form.setCoverImageUrl("/img/hero-barbershop.jpg");
        form.setStatus(status);
        form.setServiceIds(serviceIds);
        return form;
    }

    private <T> T stamped(T entity) {
        BeanWrapperImpl wrapper = new BeanWrapperImpl(entity);
        OffsetDateTime now = OffsetDateTime.now(clock);
        if (wrapper.isWritableProperty("createdAt")) {
            wrapper.setPropertyValue("createdAt", now);
        }
        if (wrapper.isWritableProperty("updatedAt")) {
            wrapper.setPropertyValue("updatedAt", now);
        }
        return entity;
    }

    private Account createAccount(String fullName) {
        Account account = stamped(new Account());
        account.setFullName(fullName);
        account.setPhone(UUID.randomUUID().toString().substring(0, 15));
        account.setPasswordHash("unused-test-hash");
        account.setStatus("ACTIVE");
        return persist(account);
    }

    private Branch createBranch(String name, String status) {
        Branch branch = stamped(new Branch());
        branch.setName(name);
        branch.setAddress("142 Lý Tự Trọng, Quận 1");
        branch.setPhone("0901234567");
        branch.setTimezone("Asia/Ho_Chi_Minh");
        branch.setCancellationNoticeMinutes(120);
        branch.setStatus(status);
        return persist(branch);
    }

    private ServiceCategory createCategory(String name, String status) {
        ServiceCategory category = stamped(new ServiceCategory());
        category.setName(name);
        category.setStatus(status);
        return persist(category);
    }

    private Service createService(String name, Branch branch, ServiceCategory category, BigDecimal price, String status, int duration) {
        Service service = stamped(new Service());
        service.setBranch(branch);
        service.setServiceCategory(category);
        service.setName(name);
        service.setBasePrice(price);
        service.setIsCombo(false);
        service.setStatus(status);
        persist(service);

        ServiceStage stage = stamped(new ServiceStage());
        stage.setService(service);
        stage.setName("Thực hiện " + name);
        stage.setSequenceOrder(1);
        stage.setEstimatedDurationMinutes(duration);
        stage.setMinimumGapMinutes(0);
        stage.setIsRequired(true);
        persist(stage);
        return service;
    }
    private <T> T persist(T entity) {
        em.persist(entity);
        return entity;
    }
}
