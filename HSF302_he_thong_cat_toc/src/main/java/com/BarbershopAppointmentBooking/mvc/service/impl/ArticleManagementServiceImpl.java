package com.BarbershopAppointmentBooking.mvc.service.impl;

import com.BarbershopAppointmentBooking.mvc.dto.ArticleDto;
import com.BarbershopAppointmentBooking.mvc.dto.request.ArticleForm;
import com.BarbershopAppointmentBooking.mvc.dto.response.ArticleViews.AdminArticleRow;
import com.BarbershopAppointmentBooking.mvc.dto.response.ArticleViews.AdminPageData;
import com.BarbershopAppointmentBooking.mvc.dto.response.ArticleViews.ArticleCard;
import com.BarbershopAppointmentBooking.mvc.dto.response.ArticleViews.LinkedService;
import com.BarbershopAppointmentBooking.mvc.dto.response.ArticleViews.PublicDetailPage;
import com.BarbershopAppointmentBooking.mvc.dto.response.ArticleViews.PublicListPage;
import com.BarbershopAppointmentBooking.mvc.dto.response.ArticleViews.ServiceOption;
import com.BarbershopAppointmentBooking.mvc.entity.Admin;
import com.BarbershopAppointmentBooking.mvc.entity.Article;
import com.BarbershopAppointmentBooking.mvc.entity.ArticleService;
import com.BarbershopAppointmentBooking.mvc.entity.ArticleServiceId;
import com.BarbershopAppointmentBooking.mvc.entity.Service;
import com.BarbershopAppointmentBooking.mvc.entity.ServiceStage;
import com.BarbershopAppointmentBooking.mvc.exception.Tv5ValidationException;
import com.BarbershopAppointmentBooking.mvc.repository.AdminRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ArticleRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ArticleServiceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceRepository;
import com.BarbershopAppointmentBooking.mvc.repository.ServiceStageRepository;
import com.BarbershopAppointmentBooking.mvc.service.ArticleManagementService;
import com.BarbershopAppointmentBooking.mvc.utils.SlugUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@org.springframework.stereotype.Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ArticleManagementServiceImpl implements ArticleManagementService {
    private static final String ACTIVE = "ACTIVE";
    private static final String DRAFT = "DRAFT";
    private static final String PUBLISHED = "PUBLISHED";
    private static final String ARCHIVED = "ARCHIVED";
    private static final Set<String> ALLOWED_STATUSES = Set.of(DRAFT, PUBLISHED, ARCHIVED);
    private static final int PUBLIC_PAGE_SIZE = 6;
    private static final int RELATED_ARTICLE_LIMIT = 3;

    private final ArticleRepository articleRepository;
    private final ArticleServiceRepository articleServiceRepository;
    private final AdminRepository adminRepository;
    private final ServiceRepository serviceRepository;
    private final ServiceStageRepository serviceStageRepository;
    private final Clock clock;

    @Override
    public AdminPageData getAdminPage(String statusFilter, String keyword, Long editId, boolean showForm) {
        List<Article> allArticles = articleRepository.findAllByOrderByUpdatedAtDescIdDesc();
        Map<Long, List<ArticleService>> linksByArticle = loadLinksByArticle(allArticles);

        long totalCount = allArticles.size();
        long draftCount = allArticles.stream().filter(a -> DRAFT.equals(a.getStatus())).count();
        long publishedCount = allArticles.stream().filter(a -> PUBLISHED.equals(a.getStatus())).count();
        long archivedCount = allArticles.stream().filter(a -> ARCHIVED.equals(a.getStatus())).count();

        String normalizedStatus = normalizeStatusFilter(statusFilter);
        String normalizedKeyword = keyword == null ? "" : keyword.strip();

        List<AdminArticleRow> rows = allArticles.stream()
                .filter(article -> normalizedStatus.isEmpty() || normalizedStatus.equals(article.getStatus()))
                .map(article -> toAdminRow(article, linksByArticle.getOrDefault(article.getId(), List.of())))
                .filter(row -> matchesAdminKeyword(row, normalizedKeyword))
                .toList();

        List<ServiceOption> availableServices = loadActiveServiceOptions();
        ArticleForm form = new ArticleForm();
        boolean effectiveShowForm = showForm;
        if (editId != null) {
            Article target = articleRepository.findById(editId)
                    .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy bài viết."));
            form = toForm(target, articleServiceRepository.findByIdArticleId(editId));
            effectiveShowForm = true;
        }

        return new AdminPageData(
                rows,
                availableServices,
                form,
                editId,
                effectiveShowForm,
                normalizedStatus,
                normalizedKeyword,
                totalCount,
                draftCount,
                publishedCount,
                archivedCount
        );
    }

    @Override
    @Transactional
    public ArticleDto createArticle(Long adminId, ArticleForm form) {
        if (form == null) {
            throw new Tv5ValidationException("Dữ liệu bài viết không hợp lệ.");
        }
        if (adminId == null) {
            throw new Tv5ValidationException("Không tìm thấy tài khoản quản trị đang hoạt động.");
        }
        Admin admin = adminRepository.findByIdAndAccountStatus(adminId, ACTIVE)
                .orElseThrow(() -> new Tv5ValidationException("Tài khoản quản trị không hợp lệ hoặc đã ngừng hoạt động."));

        ValidatedPayload payload = validatePayload(form, null);
        if (articleRepository.existsBySlug(payload.slug())) {
            throw new Tv5ValidationException("Đường dẫn (slug) bài viết đã tồn tại.");
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        Article article = new Article();
        article.setAdmin(admin);
        article.setTitle(payload.title());
        article.setSlug(payload.slug());
        article.setSummary(payload.summary());
        article.setContent(payload.content());
        article.setCoverImageUrl(payload.coverImageUrl());
        article.setStatus(payload.status());
        article.setPublishedAt(PUBLISHED.equals(payload.status()) ? now : null);
        article.setCreatedAt(now);
        article.setUpdatedAt(now);

        Article saved = articleRepository.saveAndFlush(article);
        saveArticleServices(saved, payload.services());
        return ArticleDto.convertToDto(saved);
    }

    @Override
    @Transactional
    public ArticleDto updateArticle(Long id, ArticleForm form) {
        if (id == null) {
            throw new Tv5ValidationException("Không tìm thấy bài viết.");
        }
        if (form == null) {
            throw new Tv5ValidationException("Dữ liệu bài viết không hợp lệ.");
        }
        Article article = articleRepository.findById(id)
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy bài viết."));

        ValidatedPayload payload = validatePayload(form, article.getStatus());
        if (articleRepository.existsBySlugAndIdNot(payload.slug(), id)) {
            throw new Tv5ValidationException("Đường dẫn (slug) bài viết đã tồn tại.");
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        if (PUBLISHED.equals(payload.status()) && article.getPublishedAt() == null) {
            article.setPublishedAt(now);
        }
        article.setTitle(payload.title());
        article.setSlug(payload.slug());
        article.setSummary(payload.summary());
        article.setContent(payload.content());
        article.setCoverImageUrl(payload.coverImageUrl());
        article.setStatus(payload.status());
        article.setUpdatedAt(now);

        Article saved = articleRepository.saveAndFlush(article);
        articleServiceRepository.deleteByIdArticleId(saved.getId());
        articleServiceRepository.flush();
        saveArticleServices(saved, payload.services());
        return ArticleDto.convertToDto(saved);
    }

    @Override
    @Transactional
    public ArticleDto updateStatus(Long id, String status) {
        if (id == null) {
            throw new Tv5ValidationException("Không tìm thấy bài viết.");
        }
        Article article = articleRepository.findById(id)
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy bài viết."));
        String normalizedStatus = validateStatus(status);
        OffsetDateTime now = OffsetDateTime.now(clock);
        if (PUBLISHED.equals(normalizedStatus) && article.getPublishedAt() == null) {
            article.setPublishedAt(now);
        }
        article.setStatus(normalizedStatus);
        article.setUpdatedAt(now);
        return ArticleDto.convertToDto(articleRepository.saveAndFlush(article));
    }

    @Override
    public PublicListPage getPublishedArticles(String keyword, Long serviceId, int page) {
        List<Article> published = articleRepository.findByStatusOrderByPublishedAtDescIdDesc(PUBLISHED);
        Map<Long, List<ArticleService>> linksByArticle = loadLinksByArticle(published);
        Map<Long, Long> durations = loadDurationsForActiveLinks(linksByArticle.values());

        String normalizedKeyword = keyword == null ? "" : keyword.strip();
        List<ArticleCard> filtered = published.stream()
                .map(article -> toArticleCard(article, linksByArticle.getOrDefault(article.getId(), List.of()), durations))
                .filter(card -> serviceId == null || card.services().stream().anyMatch(svc -> serviceId.equals(svc.id())))
                .filter(card -> matchesPublicKeyword(card, normalizedKeyword))
                .toList();

        int totalItems = filtered.size();
        int totalPages = (totalItems + PUBLIC_PAGE_SIZE - 1) / PUBLIC_PAGE_SIZE;
        int current = totalPages == 0 ? 1 : Math.max(1, Math.min(page, totalPages));
        int from = (current - 1) * PUBLIC_PAGE_SIZE;
        int to = Math.min(totalItems, from + PUBLIC_PAGE_SIZE);
        int start = totalItems == 0 ? 0 : from + 1;

        return new PublicListPage(
                filtered.subList(from, to),
                loadActiveServiceOptions(),
                normalizedKeyword,
                serviceId,
                current,
                totalPages,
                totalItems,
                start,
                to
        );
    }

    @Override
    public PublicDetailPage getPublishedArticleBySlug(String slug) {
        if (slug == null || slug.isBlank()) {
            throw new Tv5ValidationException("Không tìm thấy bài viết.");
        }
        Article article = articleRepository.findBySlugAndStatus(slug.strip(), PUBLISHED)
                .orElseThrow(() -> new Tv5ValidationException("Không tìm thấy bài viết."));

        List<Article> otherPublished = articleRepository.findByStatusOrderByPublishedAtDescIdDesc(PUBLISHED).stream()
                .filter(candidate -> !article.getId().equals(candidate.getId()))
                .toList();

        List<Article> batch = new ArrayList<>(otherPublished.size() + 1);
        batch.add(article);
        batch.addAll(otherPublished);

        Map<Long, List<ArticleService>> linksByArticle = loadLinksByArticle(batch);
        Map<Long, Long> durations = loadDurationsForActiveLinks(linksByArticle.values());

        ArticleCard currentCard = toArticleCard(article, linksByArticle.getOrDefault(article.getId(), List.of()), durations);
        Set<Long> currentServiceIds = currentCard.services().stream()
                .map(LinkedService::id)
                .collect(Collectors.toSet());

        List<ArticleCard> candidates = otherPublished.stream()
                .map(other -> toArticleCard(other, linksByArticle.getOrDefault(other.getId(), List.of()), durations))
                .toList();

        List<ArticleCard> related = new ArrayList<>(RELATED_ARTICLE_LIMIT);
        if (!currentServiceIds.isEmpty()) {
            for (ArticleCard candidate : candidates) {
                if (candidate.services().stream().anyMatch(svc -> currentServiceIds.contains(svc.id()))) {
                    related.add(candidate);
                    if (related.size() == RELATED_ARTICLE_LIMIT) {
                        break;
                    }
                }
            }
        }
        if (related.size() < RELATED_ARTICLE_LIMIT) {
            Set<Long> chosenIds = related.stream().map(ArticleCard::id).collect(Collectors.toSet());
            for (ArticleCard candidate : candidates) {
                if (!chosenIds.contains(candidate.id())) {
                    related.add(candidate);
                    if (related.size() == RELATED_ARTICLE_LIMIT) {
                        break;
                    }
                }
            }
        }

        return new PublicDetailPage(currentCard, currentCard.services(), related);
    }

    private ValidatedPayload validatePayload(ArticleForm form, String fallbackStatus) {
        String title = form.getTitle() == null ? "" : form.getTitle().strip();
        if (title.isEmpty()) {
            throw new Tv5ValidationException("Vui lòng nhập tiêu đề bài viết.");
        }
        if (title.length() > 200) {
            throw new Tv5ValidationException("Tiêu đề tối đa 200 ký tự.");
        }

        String content = form.getContent() == null ? "" : form.getContent().strip();
        if (content.isEmpty()) {
            throw new Tv5ValidationException("Vui lòng nhập nội dung bài viết.");
        }

        String summary = form.getSummary() == null || form.getSummary().isBlank()
                ? null
                : form.getSummary().strip();

        String coverImageUrl = validateAndNormalizeCoverImageUrl(form.getCoverImageUrl());
        String rawSlug = (form.getSlug() == null || form.getSlug().isBlank()) ? title : form.getSlug();
        String slug = SlugUtils.toSlug(rawSlug);
        String rawStatus = (form.getStatus() == null || form.getStatus().isBlank())
                ? (fallbackStatus == null ? DRAFT : fallbackStatus)
                : form.getStatus();
        String status = validateStatus(rawStatus);
        List<Service> selectedServices = validateSelectedServices(form.getServiceIds());

        return new ValidatedPayload(title, slug, summary, content, coverImageUrl, status, selectedServices);
    }

    private String validateStatus(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            throw new Tv5ValidationException("Trạng thái bài viết không hợp lệ.");
        }
        String normalized = rawStatus.strip().toUpperCase(Locale.ROOT);
        if (!ALLOWED_STATUSES.contains(normalized)) {
            throw new Tv5ValidationException("Trạng thái bài viết không hợp lệ.");
        }
        return normalized;
    }

    private String validateAndNormalizeCoverImageUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return null;
        }
        String url = rawUrl.strip();
        if (url.length() > 2048) {
            throw new Tv5ValidationException("Đường dẫn ảnh bìa tối đa 2048 ký tự.");
        }
        for (int i = 0; i < url.length(); i++) {
            char ch = url.charAt(i);
            if (Character.isWhitespace(ch) || Character.isISOControl(ch) || ch == '<' || ch == '>' || ch == '"') {
                throw new Tv5ValidationException("Ảnh bìa chứa ký tự không hợp lệ.");
            }
        }
        String lower = url.toLowerCase(Locale.ROOT);
        if (lower.startsWith("/img/")) {
            if (url.length() <= 5 || url.charAt(5) == '/' || url.contains("..") || url.contains("\\")) {
                throw new Tv5ValidationException("Ảnh bìa chỉ chấp nhận URL https://, http:// hoặc /img/...");
            }
            return url;
        }
        if (lower.startsWith("https://") || lower.startsWith("http://")) {
            URI uri;
            try {
                uri = URI.create(url);
            } catch (IllegalArgumentException ex) {
                throw new Tv5ValidationException("Đường dẫn ảnh bìa không hợp lệ.");
            }
            String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            if ((!"https".equals(scheme) && !"http".equals(scheme))
                    || uri.getHost() == null || uri.getHost().isBlank()) {
                throw new Tv5ValidationException("Ảnh bìa chỉ chấp nhận URL https://, http:// hoặc /img/...");
            }
            return url;
        }
        throw new Tv5ValidationException("Ảnh bìa chỉ chấp nhận URL https://, http:// hoặc /img/...");
    }

    private List<Service> validateSelectedServices(Set<Long> serviceIds) {
        if (serviceIds == null || serviceIds.isEmpty()) {
            return List.of();
        }
        Set<Long> uniqueIds = serviceIds.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (uniqueIds.isEmpty()) {
            return List.of();
        }
        List<Service> found = serviceRepository.findAllById(uniqueIds);
        if (found.size() != uniqueIds.size()) {
            throw new Tv5ValidationException("Chỉ được liên kết dịch vụ đang hoạt động.");
        }
        Map<Long, Service> byId = found.stream().collect(Collectors.toMap(Service::getId, s -> s));
        List<Service> ordered = new ArrayList<>(uniqueIds.size());
        for (Long id : uniqueIds) {
            Service svc = byId.get(id);
            if (!isServiceActive(svc)) {
                throw new Tv5ValidationException("Chỉ được liên kết dịch vụ đang hoạt động.");
            }
            ordered.add(svc);
        }
        return ordered;
    }

    private void saveArticleServices(Article saved, List<Service> services) {
        if (services.isEmpty()) {
            return;
        }
        List<ArticleService> links = new ArrayList<>(services.size());
        for (Service svc : services) {
            ArticleServiceId key = new ArticleServiceId();
            key.setArticleId(saved.getId());
            key.setServiceId(svc.getId());
            ArticleService link = new ArticleService();
            link.setId(key);
            link.setArticle(saved);
            link.setService(svc);
            links.add(link);
        }
        articleServiceRepository.saveAllAndFlush(links);
    }

    private Map<Long, List<ArticleService>> loadLinksByArticle(List<Article> articles) {
        if (articles.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = articles.stream().map(Article::getId).toList();
        return articleServiceRepository.findByIdArticleIdIn(ids).stream()
                .collect(Collectors.groupingBy(link -> link.getId().getArticleId()));
    }

    private Map<Long, Long> loadDurationsForActiveLinks(Collection<List<ArticleService>> linkGroups) {
        Set<Long> serviceIds = linkGroups.stream()
                .flatMap(Collection::stream)
                .map(ArticleService::getService)
                .filter(ArticleManagementServiceImpl::isServiceActive)
                .map(Service::getId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (serviceIds.isEmpty()) {
            return Map.of();
        }
        return serviceStageRepository.findByServiceIdInOrderBySequenceOrderAsc(serviceIds).stream()
                .collect(Collectors.groupingBy(
                        stage -> stage.getService().getId(),
                        Collectors.summingLong(ServiceStage::getEstimatedDurationMinutes)
                ));
    }

    private List<ServiceOption> loadActiveServiceOptions() {
        return serviceRepository.findByStatusAndBranchStatusAndServiceCategoryStatusOrderByIdAsc(ACTIVE, ACTIVE, ACTIVE)
                .stream()
                .map(ArticleManagementServiceImpl::toServiceOption)
                .toList();
    }

    private static AdminArticleRow toAdminRow(Article article, List<ArticleService> links) {
        List<ServiceOption> linked = links.stream()
                .map(ArticleService::getService)
                .sorted(Comparator.comparing(Service::getName, String.CASE_INSENSITIVE_ORDER).thenComparing(Service::getId))
                .map(ArticleManagementServiceImpl::toServiceOption)
                .toList();
        return new AdminArticleRow(ArticleDto.convertToDto(article), resolveAuthorName(article), linked);
    }

    private static ArticleCard toArticleCard(Article article, List<ArticleService> links, Map<Long, Long> durations) {
        Map<Long, LinkedService> deduplicated = new LinkedHashMap<>();
        links.stream()
                .map(ArticleService::getService)
                .filter(ArticleManagementServiceImpl::isServiceActive)
                .sorted(Comparator.comparing(Service::getName, String.CASE_INSENSITIVE_ORDER).thenComparing(Service::getId))
                .forEach(svc -> deduplicated.putIfAbsent(
                        svc.getId(),
                        new LinkedService(
                                svc.getId(),
                                svc.getName(),
                                svc.getBranch().getId(),
                                svc.getBranch().getName(),
                                svc.getServiceCategory().getName(),
                                svc.getBasePrice(),
                                durations.getOrDefault(svc.getId(), 0L),
                                svc.getImageUrl()
                        )
                ));
        return new ArticleCard(
                article.getId(),
                article.getTitle(),
                article.getSlug(),
                article.getSummary(),
                article.getContent(),
                article.getCoverImageUrl(),
                article.getStatus(),
                resolveAuthorName(article),
                article.getPublishedAt(),
                article.getUpdatedAt(),
                List.copyOf(deduplicated.values())
        );
    }

    private static ServiceOption toServiceOption(Service svc) {
        return new ServiceOption(
                svc.getId(),
                svc.getName(),
                svc.getBranch() == null ? "" : svc.getBranch().getName(),
                svc.getServiceCategory() == null ? "" : svc.getServiceCategory().getName(),
                svc.getBasePrice(),
                isServiceActive(svc)
        );
    }

    private static ArticleForm toForm(Article article, List<ArticleService> links) {
        ArticleForm form = new ArticleForm();
        form.setTitle(article.getTitle());
        form.setSlug(article.getSlug());
        form.setSummary(article.getSummary());
        form.setContent(article.getContent());
        form.setCoverImageUrl(article.getCoverImageUrl());
        form.setStatus(article.getStatus());
        form.setServiceIds(links.stream()
                .map(link -> link.getId().getServiceId())
                .collect(Collectors.toCollection(LinkedHashSet::new)));
        return form;
    }

    private static String resolveAuthorName(Article article) {
        if (article.getAdmin() != null
                && article.getAdmin().getAccount() != null
                && article.getAdmin().getAccount().getFullName() != null
                && !article.getAdmin().getAccount().getFullName().isBlank()) {
            return article.getAdmin().getAccount().getFullName();
        }
        return "Ban biên tập 4M1W";
    }

    private static boolean isServiceActive(Service svc) {
        return svc != null
                && ACTIVE.equals(svc.getStatus())
                && svc.getBranch() != null && ACTIVE.equals(svc.getBranch().getStatus())
                && svc.getServiceCategory() != null && ACTIVE.equals(svc.getServiceCategory().getStatus());
    }

    private static String normalizeStatusFilter(String statusFilter) {
        if (statusFilter == null || statusFilter.isBlank()) {
            return "";
        }
        String upper = statusFilter.strip().toUpperCase(Locale.ROOT);
        return ALLOWED_STATUSES.contains(upper) ? upper : "";
    }

    private static boolean matchesAdminKeyword(AdminArticleRow row, String keyword) {
        if (keyword.isEmpty()) {
            return true;
        }
        String lower = keyword.toLowerCase(Locale.ROOT);
        return contains(lower, row.article().getTitle(), row.article().getSlug(), row.article().getSummary())
                || row.services().stream().anyMatch(svc -> contains(lower, svc.name(), svc.branchName()));
    }

    private static boolean matchesPublicKeyword(ArticleCard card, String keyword) {
        if (keyword.isEmpty()) {
            return true;
        }
        String lower = keyword.toLowerCase(Locale.ROOT);
        return contains(lower, card.title(), card.summary(), card.content())
                || card.services().stream().anyMatch(svc -> contains(lower, svc.name(), svc.categoryName()));
    }

    private static boolean contains(String lowerKeyword, String... fields) {
        for (String field : fields) {
            if (field != null && field.toLowerCase(Locale.ROOT).contains(lowerKeyword)) {
                return true;
            }
        }
        return false;
    }

    private record ValidatedPayload(
            String title,
            String slug,
            String summary,
            String content,
            String coverImageUrl,
            String status,
            List<Service> services
    ) {
    }
}
