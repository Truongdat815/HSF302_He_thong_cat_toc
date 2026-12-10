# TV5 End-to-End Analysis, Specification & Plan (`feat/payment-report`)

**Project:** `HSF302_he_thong_cat_toc` (Spring Boot 4.2 + Java 21 + JPA/Hibernate + Thymeleaf + PostgreSQL/Supabase)  
**Branch:** `feat/payment-report` (branched from `origin/dev` @ `35742be`, which descends from `main` @ `82a22c2`)  
**Scope:** TV5 Flows (`F13`, `F23`, `F24`, `F25`, `F26`, `F28`, `F29`), 8 owned tables (`payment`, `payment_allocation`, `review`, `badge_rule`, `barber_portfolio`, `article`, `article_service`, `notification`), and cross-module contracts (`ReviewQueryService`, `CustomerMetricsService`, `NotificationService`, `ScheduleService.paymentRecorded`).

---

## 1. Architecture & Codebase Constraints (Verified on `origin/dev`)

1. **Automated Layer Fitness (`ScheduleDtoContractTest`):** Every `@Service` bean in `com.BarbershopAppointmentBooking.mvc` MUST reside in `mvc.service.impl`, be named `<Name>Impl`, and implement interface `mvc.service.<Name>`. Scheduled configs use `@Configuration` in `mvc.config` (not `@Service`), and shared helpers like `CurrentActorResolver` use `@Component` in `mvc.utils`.
2. **Entity Name Collision:** Entity `mvc.entity.ArticleService` already exists -> name the service interface `ArticleManagementService` + `ArticleManagementServiceImpl`.
3. **`ScheduleExceptionHandler` (`@RestControllerAdvice`):** Scoped to `mvc.controller`, converts `IllegalArgumentException`, `MethodArgumentNotValidException`, `ScheduleException`, etc. into JSON. TV5 MVC controllers throw and catch `Tv5ValidationException` (`mvc.exception`) cleanly as flash messages or `BindingResult` errors, and always place `BindingResult` immediately after `@Valid @ModelAttribute`.
4. **`spring.jpa.open-in-view=false`:** Never pass lazy JPA entities to Thymeleaf; assemble immutable view DTOs/records inside `@Transactional(readOnly = true)` methods.
5. **No `@DynamicInsert` on Entities:** Explicitly initialize `createdAt`, `updatedAt`, `status`, `type`, `attemptCount`, `sortOrder` using the injected `Clock` bean (`ScheduleConfiguration.scheduleClock()` -> `OffsetDateTime.now(clock)`).
6. **Composite `@MapsId` Persistence (`PaymentAllocation`, `ArticleService`):** Call `saveAndFlush(parent)` first, then populate both `@EmbeddedId` fields and both `@MapsId` references before saving.
7. **Deadlock-Safe Lock Order (`F23` + `F19`):** TV3 locks `Branch` (`PESSIMISTIC_WRITE`) first. `PaymentServiceImpl` locks `Branch` first (`BranchRepository.findByIdForUpdate`), flushes `Payment` + `PaymentAllocation` with `paidAt = OffsetDateTime.now(clock)`, then invokes `ScheduleService.paymentRecorded(appointmentId)` in the same transaction.
8. **Exact `BigDecimal` Badge Evaluation & `rankOrder` Convention (`F25`):**
   - `BarberLevelRepository` orders `ASC` (`1 = highest`). `BadgeRule` follows the identical convention: `ORDER BY rankOrder ASC, id ASC` (`1` = highest tier, e.g. `Kéo Vàng`, `2` = `Kéo Bạc`).
   - Evaluate via exact `BigDecimal` cross-multiplication (`BigDecimal.valueOf(ratingSum).compareTo(minAvg.multiply(BigDecimal.valueOf(reviewCount))) >= 0`), avoiding IEEE-754 `Double` rounding drift while preserving `BarberStatsDto(Double avgRating, long reviewCount, String badgeName)` for TV2.
9. **Public Profile Lock Safety (`F13`):** Never invoke write-locking `ScheduleService.getAvailableSlots(...)` inside `GET /customer/barbers/{id}` page render; read weekly schedule from `ScheduleTemplate` (`status = 'ACTIVE'`) and expose on-demand `GET /api/barbers/{id}/available-slots?date=YYYY-MM-DD`.
10. **H2 `MODE=PostgreSQL` & PostgreSQL JDBC Compatibility (`BR13`):** Never mix `Appointment` + `AppointmentSchedule`/`AppointmentDetail` + `Payment`/`PaymentAllocation` in one aggregate query; avoid nullable JPQL params (`:branchId is null or ...`) and DB-specific timezone/truncation SQL functions.

---

## 2. User Stories

| ID | Actor | Flow | User Story |
|---|---|---|---|
| **US-C1** | Customer | `F13` | View public barber profile (`/customer/barbers/{id}`), dynamic badge, avg rating, 1–5 star breakdown, `VERIFIED` non-expired certifications, `PUBLISHED` portfolio gallery, level-resolved service prices, weekly working hours, and `PUBLISHED` customer reviews. |
| **US-C2** | Customer | `F13` | Pick a date (up to 14 days ahead) on the barber profile to check live available slots via `/api/barbers/{id}/available-slots` and jump to `/booking?barberId={id}&branchId={branchId}&date=...`. |
| **US-C3** | Customer | `F24` | Submit 1–5 star rating and comment for each `COMPLETED` `appointment_detail` from `/my-appointments` (`POST /reviews`), with duplicate guard and visible reviewed status. |
| **US-C4** | Customer | `F26` | Browse `PUBLISHED` articles at `/customer/articles`, read `/customer/articles/{slug}`, and click active linked service booking CTAs (`/booking?serviceId=...&branchId=...`). |
| **US-A1** | Admin | `F28` | Monitor `/admin/dashboard` with live operational KPIs, 7-day booking trend SVG, top barbers, actionable moderation/outbox alerts, and recent appointments with quick payment links. |
| **US-A2** | Admin | `F28` | Filter `/admin/reports` by date presets/range and branch to inspect net revenue (`COLLECTION - REFUND`), AOV, returning customer rate, BR13-safe category revenue, peak hours, status breakdown, top services, and top barbers. |
| **US-A3** | Admin | `F23` + `F19` | Record `COLLECTION` payments from `/admin/payments` or `/admin/appointments` with `idempotency_key`, service-line allocations (`SUM == amount`), greedy auto-allocate helper, overpayment guard, and immediate F19 deposit confirmation feedback. |
| **US-A4** | Admin | `F23` | Record partial or full `REFUND` payments against an existing `SUCCEEDED` `COLLECTION` (`original_payment_id`) with payment-level and per-service refund caps. |
| **US-A5** | Admin | `F24` + `F32` | Moderate customer reviews (`PUBLISHED` <-> `HIDDEN`, no delete) and publish/archive barber portfolio photos (`DRAFT` -> `PUBLISHED`/`ARCHIVED`) at `/admin/reviews`. |
| **US-A6** | Admin | `F25` | Configure `badge_rule` thresholds (`minimumReviewCount`, `minimumAverageRating`, `rankOrder`, `status`) at `/admin/badges` with a live preview of qualifying barbers. |
| **US-A7** | Admin | `F26` | Manage `article` CRUD, normalized unique slugs, status (`DRAFT`/`PUBLISHED`/`ARCHIVED`), and multi-service links (`article_service`) at `/admin/articles`. |
| **US-A8** | Admin | `F29` | Inspect `notification` outbox at `/admin/notifications`, trigger immediate batch dispatch, retry `FAILED` rows, or cancel `PENDING` rows. |
| **US-S1** | System | `F29` | Scheduled dispatcher runs `NotificationService.processDueNotifications()`, cancels stale notifications on cancelled schedules, and caps retries at 3 with backoff. |
| **US-S2** | System | `F25` | `ReviewQueryServiceImpl` dynamically computes `badgeName` on `BarberStatsDto` for TV2 (`customer/home`, `customer/barbers`) and TV5 (`customer/barber-profile`). |
| **US-S3** | System | `F23` + `F19` | `PaymentServiceImpl` invokes `ScheduleService.paymentRecorded(appointmentId)` atomically on `COLLECTION` `SUCCEEDED`. |
| **US-S4** | System | `F28` + `F31` | `CustomerMetricsService` returns `BR13`-safe completed visit count and net spend for single and batch customer lookups. |

---

## 3. Business Rules Matrix

| Rule ID | Flow | Rule Summary & Invariants |
|---|---|---|
| **BR-PAY-01..02 (`BR09`)** | `F23` | `type` in `{COLLECTION, REFUND}`, `status` in `{PENDING, SUCCEEDED, FAILED}`, `method` in `{CASH, BANK_TRANSFER, CARD, EWALLET}`. `amount > 0`, `NUMERIC(14,2)`. When `SUCCEEDED`, `SUM(allocation.amount) == payment.amount`; each line `> 0`, unique per payment, and belongs to `payment.appointment`. |
| **BR-PAY-03** | `F23` | `COLLECTION`: `original_payment_id == null`; reject `CANCELLED` appointments, `EXPIRED` holds, and `CANCELLED` service lines; per-service net collected `<= agreed_price`. |
| **BR-PAY-04** | `F23` | `REFUND`: must reference `SUCCEEDED` `COLLECTION` `original_payment_id` of same appointment; total refunds `<= originalPayment.amount`; per-line refund `<= min(origLineAlloc - priorOrigLineRefunds, lineNetPaid)`. |
| **BR-PAY-05** | `F23` | `idempotency_key` replay with identical canonical payload returns existing `Payment`; conflicting payload throws `Tv5ValidationException`. |
| **BR-PAY-06 (`F19`)** | `F23` | Lock `Branch` first; stamp `paidAt = OffsetDateTime.now(clock)`; `flush()`; call `ScheduleService.paymentRecorded(appointmentId)` for `COLLECTION` `SUCCEEDED`. |
| **BR-REV-01..02 (`BR12`)** | `F24` | Review only on `COMPLETED` `appointment_detail`, `rating` in `1..5`, unique 1 per detail, initial `PUBLISHED`; verify customer ownership when session customer present; Admin toggles `PUBLISHED`/`HIDDEN` only (no hard delete); `HIDDEN` excluded from all metrics and badges. |
| **BR-BDG-01..02 (`BR10`)** | `F25` | Dynamic badge from `PUBLISHED` reviews only; active rules ordered `rankOrder ASC, id ASC`; qualify iff `reviewCount > 0 && reviewCount >= minReviewCount && BigDecimal.valueOf(ratingSum).compareTo(minAvg.multiply(BigDecimal.valueOf(reviewCount))) >= 0`. |
| **BR-PRF-01..02** | `F13` | Barber, account, and branch must all be `ACTIVE`; show only `VERIFIED` non-expired certifications and `PUBLISHED` portfolio items ordered `sortOrder ASC, id ASC`. |
| **BR-ART-01** | `F26` | Unique `[a-z0-9-]+` slug; `admin_id` resolved server-side; `publishedAt` stamped on publish; link `ACTIVE` services on write; public routes render `PUBLISHED` articles and currently `ACTIVE` services only. |
| **BR-RPT-01..02 (`BR13`)** | `F28` | Strict grain separation between `Appointment`, `Payment`/`PaymentAllocation`, and `AppointmentDetail`. Category net revenue sums `COLLECTION - REFUND` allocations directly. |
| **BR-NTF-01** | `F29` | Idempotent `enqueue`; Jackson JSON payload; auto-cancel non-`CANCELLED` notifications if schedule is `CANCELLED`; max 3 attempts with +5m retry backoff before `FAILED`. |

---

## 4. Use Cases & Route Map

- **Use Cases:** `UC-01` Collection + F19 Auto-Confirm · `UC-02` Partial/Full Refund · `UC-03` Customer Review · `UC-04` Admin Review & Portfolio Moderation · `UC-05` Admin Badge Rules · `UC-06` Public Barber Profile & Slot Lookup · `UC-07` Admin Articles CMS · `UC-08` Customer Article Reader & Booking CTA · `UC-09` Dashboard, Reports & Customer Metrics · `UC-10` Notification Outbox Dispatch/Retry/Cancel.
- **Customer Routes:** `GET /customer/barbers/{id}` (aliases `/customer/barber-profile`, `/customer/barber-profile.html`), `GET /api/barbers/{id}/available-slots`, `POST /reviews`, `GET /customer/articles`, `GET /customer/articles/{slug}`.
- **Admin Routes:** `GET /admin/dashboard`, `GET /admin/reports`, `GET /admin/payments`, `GET /api/admin/payments/appointments/{appointmentId}/summary`, `POST /admin/payments`, `POST /admin/payments/{id}/refund`, `GET /admin/reviews`, `POST /admin/reviews/{id}/status`, `POST /admin/portfolios/{id}/status`, `GET|POST /admin/badges/**`, `GET|POST /admin/articles/**`, `GET|POST /admin/notifications/**`.
