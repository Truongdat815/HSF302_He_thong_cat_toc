package com.BarbershopAppointmentBooking.mvc;

import com.BarbershopAppointmentBooking.mvc.entity.*;
import com.BarbershopAppointmentBooking.mvc.repository.BranchScheduleRepository;
import com.BarbershopAppointmentBooking.mvc.service.ScheduleService;
import jakarta.persistence.EntityManager;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

@TestConfiguration(proxyBeanMethods = false)
public class LocalDemoDataConfig {
    private static final String ACTIVE = "ACTIVE";
    static final String SEEDED_BCRYPT_HASH = "$2a$10$A0VOGfnobHfftWhxjPEG6.CulOM85cNHVUV1PHdkDjBiVXq1DIvmC";

    @Bean
    ApplicationRunner seedLocalDemoData(EntityManager em,
                                        TransactionTemplate tx,
                                        ScheduleService scheduleService,
                                        BranchScheduleRepository branchScheduleRepository,
                                        Clock clock) {
        return args -> tx.executeWithoutResult(status -> {
            long existingBranches = em.createQuery("select count(b) from Branch b", Long.class).getSingleResult();
            if (existingBranches > 0) {
                return;
            }

            OffsetDateTime now = OffsetDateTime.now(clock);
            ZoneId zone = ZoneId.of("Asia/Ho_Chi_Minh");
            LocalDate today = LocalDate.now(clock.withZone(zone));

            Branch b1 = branch(em, "4M1W Quận 1", "128 Nguyễn Huệ, Quận 1, TP.HCM", "02838221100", "q1@4m1w.vn", now);
            Branch b2 = branch(em, "4M1W Thủ Đức", "45 Võ Văn Ngân, Thủ Đức, TP.HCM", "02838990022", "td@4m1w.vn", now);

            for (int d = -7; d <= 14; d++) {
                LocalDate day = today.plusDays(d);
                branchHours(branchScheduleRepository, b1, day, zone, now);
                branchHours(branchScheduleRepository, b2, day, zone, now);
            }

            Admin admin = new Admin();
            admin.setAccount(account(em, "Quản trị viên 4M1W", "0900000001", "admin@4m1w.vn", now));
            admin.setCreatedAt(now);
            admin.setUpdatedAt(now);
            em.persist(admin);

            BarberLevel masterLevel = barberLevel(em, "Master Barber", 1, "Thợ bậc thầy trên 6 năm kinh nghiệm", now);
            BarberLevel seniorLevel = barberLevel(em, "Senior Barber", 2, "Thợ chính tạo kiểu chuyên sâu", now);

            Specialty fadeSpec = specialty(em, "Skin Fade", "Cắt fade chuyển sắc mịn", now);
            Specialty beardSpec = specialty(em, "Chăm sóc râu", "Tạo dáng râu và khăn nóng", now);
            Specialty permSpec = specialty(em, "Uốn & Nhuộm", "Tạo phom xoăn và nhuộm thời trang", now);

            Barber tuan = barber(em, "Nguyễn Minh Tuấn", "0901112201", "tuan@4m1w.vn", b1, masterLevel,
                    "/img/barber-tuan.jpg", "Chuyên Skin Fade, Classic Pompadour và tạo kiểu quý ông.",
                    today.minusYears(8), "https://www.instagram.com/4m1w.tuan", now);
            Barber minh = barber(em, "Trần Đức Minh", "0901112202", "minh@4m1w.vn", b1, seniorLevel,
                    "/img/barber-minh.jpg", "Thế mạnh Textured Crop, Side Part và uốn phồng Hàn Quốc.",
                    today.minusYears(5), "https://www.instagram.com/4m1w.minh", now);
            Barber hoang = barber(em, "Lê Huy Hoàng", "0901112203", "hoang@4m1w.vn", b2, seniorLevel,
                    "/img/barber-hoang.jpg", "Chuyên cắt tạo kiểu công sở và cạo râu thư giãn.",
                    today.minusYears(4), null, now);

            linkSpecialty(em, tuan, fadeSpec);
            linkSpecialty(em, tuan, beardSpec);
            linkSpecialty(em, minh, fadeSpec);
            linkSpecialty(em, minh, permSpec);
            linkSpecialty(em, hoang, beardSpec);

            for (Barber barber : List.of(tuan, minh, hoang)) {
                for (short dow = 1; dow <= 7; dow++) {
                    ScheduleTemplate work = new ScheduleTemplate();
                    work.setBarber(barber);
                    work.setDayOfWeek(dow);
                    work.setStartsLocal(LocalTime.of(8, 0));
                    work.setEndsLocal(LocalTime.of(20, 0));
                    work.setType("WORKING");
                    work.setEffectiveFrom(today.minusDays(7));
                    work.setEffectiveTo(today.plusDays(30));
                    work.setStatus(ACTIVE);
                    work.setCreatedAt(now);
                    work.setUpdatedAt(now);
                    em.persist(work);
                }
            }

            ServiceCategory catCut = category(em, "Cắt tóc thiết kế", "Tư vấn dáng mặt và cắt tạo kiểu", now);
            ServiceCategory catCombo = category(em, "Gói Combo", "Trọn gói cắt gội thư giãn", now);
            ServiceCategory catBeard = category(em, "Chăm sóc râu", "Cạo râu khăn nóng và dưỡng ẩm", now);
            ServiceCategory catChem = category(em, "Uốn & Nhuộm", "Thay đổi cấu trúc và màu tóc", now);

            Service svcCut = service(em, b1, catCut, "Cắt tóc Classic Skin Fade",
                    "Tư vấn form đầu, cắt fade chuẩn đường nét, xả sạch và vuốt sáp hoàn thiện.",
                    new BigDecimal("120000.00"), "/img/work-skin-fade.jpg", false, now);
            ServiceStage stCut = stage(em, svcCut, "Cắt & Tạo kiểu", 1, 45, 0, now);

            Service svcCombo = service(em, b1, catCombo, "Gentleman Combo 2 Bước",
                    "Gội xả thảo dược kết hợp cắt thiết kế và massage vai gáy.",
                    new BigDecimal("250000.00"), "/img/work-pompadour.jpg", true, now);
            ServiceStage stCombo1 = stage(em, svcCombo, "Gội thảo dược thư giãn", 1, 15, 0, now);
            ServiceStage stCombo2 = stage(em, svcCombo, "Cắt thiết kế & Sấy tạo kiểu", 2, 45, 0, now);

            Service svcBeard = service(em, b1, catBeard, "Cạo râu & Đắp khăn nóng",
                    "Làm mềm râu với tinh dầu bạc hà và dao cạo cổ điển.",
                    new BigDecimal("90000.00"), "/img/work-beard-shave.jpg", false, now);
            ServiceStage stBeard = stage(em, svcBeard, "Cạo râu khăn nóng", 1, 30, 0, now);

            Service svcDye = service(em, b1, catChem, "Nhuộm Khói Bạc Thời Trang",
                    "Tẩy nhẹ phục hồi keratin và lên màu khói bạc bền màu.",
                    new BigDecimal("450000.00"), "/img/work-dye-silver.jpg", false, now);
            ServiceStage stDye = stage(em, svcDye, "Xử lý màu & Phục hồi", 1, 60, 0, now);

            Service svcB2Cut = service(em, b2, catCut, "Textured Crop Thủ Đức",
                    "Cắt tỉa layer tự nhiên dễ chăm sóc hàng ngày.",
                    new BigDecimal("110000.00"), "/img/work-textured-crop.jpg", false, now);
            ServiceStage stB2Cut = stage(em, svcB2Cut, "Cắt Textured Crop", 1, 45, 0, now);

            levelPrice(em, svcCut, masterLevel, new BigDecimal("150000.00"), now);
            levelPrice(em, svcCombo, masterLevel, new BigDecimal("280000.00"), now);
            levelPrice(em, svcBeard, masterLevel, new BigDecimal("100000.00"), now);
            levelPrice(em, svcCut, seniorLevel, new BigDecimal("120000.00"), now);

            for (Service s : List.of(svcCut, svcCombo, svcBeard, svcDye)) {
                linkBarberService(em, tuan, s);
                linkBarberService(em, minh, s);
            }
            linkBarberService(em, hoang, svcB2Cut);

            cert(em, tuan, "Chứng nhận Master Barber Quốc Tế", "4M1W Academy",
                    today.minusYears(2), today.plusYears(2), "https://example.com/cert-master", "VERIFIED", now);
            cert(em, tuan, "Chứng chỉ Tạo kiểu Classic (Đã hết hạn)", "Old Guild",
                    today.minusYears(4), today.minusDays(10), null, "VERIFIED", now);
            cert(em, tuan, "Khóa Nhuộm Nâng Cao (Chờ duyệt)", "Color Lab",
                    today.minusMonths(1), today.plusYears(1), null, "PENDING", now);

            portfolio(em, tuan, "Skin Fade Góc Cạnh", "/img/work-skin-fade.jpg",
                    "Đường chuyển sắc mượt kết hợp Textured Top.", 0, "PUBLISHED", now);
            portfolio(em, tuan, "Classic Pompadour", "/img/work-pompadour.jpg",
                    "Tạo phồng cổ điển giữ nếp cả ngày.", 1, "PUBLISHED", now);
            portfolio(em, tuan, "Cạo Râu Khăn Nóng (Chờ duyệt)", "/img/work-beard-shave.jpg",
                    "Tác phẩm mới tải lên đang chờ quản lý duyệt hiển thị.", 2, "DRAFT", now);

            Customer c1 = customer(em, "Anh Hoàng Nam", "0912345601", "nam@example.com", tuan, now);
            Customer c2 = customer(em, "Anh Hữu Phước", "0912345602", "phuoc@example.com", minh, now);
            Customer c3 = customer(em, "Anh Gia Bảo", "0912345603", "bao@example.com", hoang, now);

            badgeRule(em, "Kéo Vàng", 30, new BigDecimal("4.80"), 1, ACTIVE, now);
            badgeRule(em, "Kéo Bạc", 10, new BigDecimal("4.50"), 2, ACTIVE, now);
            badgeRule(em, "Thợ Yêu Thích", 2, new BigDecimal("4.50"), 3, ACTIVE, now);

            OffsetDateTime twoDaysAgo = today.minusDays(2).atTime(17, 0).atZone(zone).toOffsetDateTime();
            Appointment done1 = appointment(em, "BH-DONE-001", c1, b1, "COMPLETED", "Anh Hoàng Nam", "0912345601",
                    twoDaysAgo.minusHours(2), now);
            AppointmentService done1Line = appService(em, done1, svcCombo, 1, tuan, new BigDecimal("280000.00"),
                    "Gentleman Combo 2 Bước", "COMPLETED", now);
            AppointmentSchedule done1Sch1 = appSchedule(em, done1Line, stCombo1, twoDaysAgo, twoDaysAgo.plusMinutes(15), "COMPLETED", now);
            AppointmentDetail done1Det1 = appDetail(em, done1Sch1, tuan, "Gội thảo dược thư giãn",
                    twoDaysAgo, twoDaysAgo.plusMinutes(15), "COMPLETED", now);
            AppointmentSchedule done1Sch2 = appSchedule(em, done1Line, stCombo2, twoDaysAgo.plusMinutes(15), twoDaysAgo.plusMinutes(60), "COMPLETED", now);
            AppointmentDetail done1Det2 = appDetail(em, done1Sch2, tuan, "Cắt thiết kế & Sấy tạo kiểu",
                    twoDaysAgo.plusMinutes(15), twoDaysAgo.plusMinutes(60), "COMPLETED", now);

            review(em, done1Det1, new BigDecimal("5.0"), "Gội thư giãn rất êm, nhân viên chu đáo.", "PUBLISHED", twoDaysAgo.plusHours(2));

            Payment payDone1 = payment(em, done1, null, new BigDecimal("280000.00"), "BANK_TRANSFER", "COLLECTION",
                    "SUCCEEDED", "TXN-DEMO-001", "idem-demo-done1", twoDaysAgo.plusHours(1), now);
            allocation(em, payDone1, done1Line, new BigDecimal("280000.00"));

            OffsetDateTime oneDayAgo = today.minusDays(1).atTime(18, 0).atZone(zone).toOffsetDateTime();
            Appointment done2 = appointment(em, "BH-DONE-002", c1, b1, "COMPLETED", "Anh Hoàng Nam", "0912345601",
                    oneDayAgo.minusHours(3), now);
            AppointmentService done2Line1 = appService(em, done2, svcCut, 1, tuan, new BigDecimal("150000.00"),
                    "Cắt tóc Classic Skin Fade", "COMPLETED", now);
            AppointmentService done2Line2 = appService(em, done2, svcBeard, 2, tuan, new BigDecimal("100000.00"),
                    "Cạo râu & Đắp khăn nóng", "COMPLETED", now);
            AppointmentSchedule done2Sch1 = appSchedule(em, done2Line1, stCut, oneDayAgo, oneDayAgo.plusMinutes(45), "COMPLETED", now);
            AppointmentDetail done2Det1 = appDetail(em, done2Sch1, tuan, "Cắt & Tạo kiểu",
                    oneDayAgo, oneDayAgo.plusMinutes(45), "COMPLETED", now);
            AppointmentSchedule done2Sch2 = appSchedule(em, done2Line2, stBeard, oneDayAgo.plusMinutes(45), oneDayAgo.plusMinutes(75), "COMPLETED", now);
            appDetail(em, done2Sch2, tuan, "Cạo râu khăn nóng", oneDayAgo.plusMinutes(45), oneDayAgo.plusMinutes(75), "COMPLETED", now);

            review(em, done2Det1, new BigDecimal("5.0"), "Đường fade rất mịn, tóc mọc ra vẫn giữ phom đẹp.", "PUBLISHED", oneDayAgo.plusHours(2));

            Payment payDone2 = payment(em, done2, null, new BigDecimal("250000.00"), "CASH", "COLLECTION",
                    "SUCCEEDED", "TXN-DEMO-002", "idem-demo-done2", oneDayAgo.plusHours(1), now);
            allocation(em, payDone2, done2Line1, new BigDecimal("150000.00"));
            allocation(em, payDone2, done2Line2, new BigDecimal("100000.00"));

            Payment refundDone2 = payment(em, done2, payDone2, new BigDecimal("50000.00"), "CASH", "REFUND",
                    "SUCCEEDED", "REF-DEMO-002", "idem-demo-refund2", oneDayAgo.plusHours(2), now);
            allocation(em, refundDone2, done2Line2, new BigDecimal("50000.00"));

            OffsetDateTime tomorrowMorning = today.plusDays(1).atTime(10, 0).atZone(zone).toOffsetDateTime();
            Appointment holdAppt = appointment(em, "BH-HOLD-001", c2, b1, "PENDING", "Anh Hữu Phước", "0912345602",
                    now, now);
            AppointmentService holdLine = appService(em, holdAppt, svcCombo, 1, tuan, new BigDecimal("280000.00"),
                    "Gentleman Combo 2 Bước", "PENDING", now);
            AppointmentSchedule holdSch = appSchedule(em, holdLine, stCombo1, tomorrowMorning, tomorrowMorning.plusMinutes(15), "PENDING", now);
            AppointmentDetail holdDet = appDetail(em, holdSch, tuan, "Gội thảo dược thư giãn",
                    tomorrowMorning, tomorrowMorning.plusMinutes(15), "PENDING", now);
            em.flush();
            scheduleService.reserveBooking(holdDet.getId());
            scheduleService.createBookingHold(holdAppt.getId(), new BigDecimal("100000.00"));

            OffsetDateTime todayAfternoon = today.atTime(17, 30).atZone(zone).toOffsetDateTime();
            Appointment confAppt = appointment(em, "BH-CONF-001", c3, b2, "CONFIRMED", "Anh Gia Bảo", "0912345603",
                    now, now);
            AppointmentService confLine = appService(em, confAppt, svcB2Cut, 1, hoang, new BigDecimal("110000.00"),
                    "Textured Crop Thủ Đức", "CONFIRMED", now);
            AppointmentSchedule confSch = appSchedule(em, confLine, stB2Cut, todayAfternoon, todayAfternoon.plusMinutes(45), "CONFIRMED", now);
            appDetail(em, confSch, hoang, "Cắt Textured Crop", todayAfternoon, todayAfternoon.plusMinutes(45), "CONFIRMED", now);

            OffsetDateTime cancTime = today.plusDays(2).atTime(14, 0).atZone(zone).toOffsetDateTime();
            Appointment cancAppt = appointment(em, "BH-CANC-001", c2, b1, "CANCELLED", "Anh Hữu Phước", "0912345602",
                    now.minusHours(4), now);
            cancAppt.setCancelledAt(now.minusHours(1));
            cancAppt.setCancellationReason("Khách bận công tác đột xuất");
            AppointmentService cancLine = appService(em, cancAppt, svcBeard, 1, minh, new BigDecimal("90000.00"),
                    "Cạo râu & Đắp khăn nóng", "CANCELLED", now);
            AppointmentSchedule cancSch = appSchedule(em, cancLine, stBeard, cancTime, cancTime.plusMinutes(30), "CANCELLED", now);
            appDetail(em, cancSch, minh, "Cạo râu khăn nóng", cancTime, cancTime.plusMinutes(30), "CANCELLED", now);

            Article a1 = article(em, admin, "Bí quyết giữ nếp Skin Fade cả tuần", "bi-quyet-giu-nep-skin-fade",
                    "Hướng dẫn cách gội, sấy tạo phồng và chọn sáp chuẩn cho mái tóc nam gọn gàng.",
                    "Để mái tóc Skin Fade giữ được đường nét sắc sảo, hãy sấy tóc ở nhiệt độ vừa phải theo hướng từ sau ra trước.\n\nChọn loại sáp có độ bóng mờ (matte clay) và lấy một lượng nhỏ bằng hạt đậu, xoa đều ra lòng bàn tay trước khi vuốt.",
                    "/img/work-skin-fade.jpg", "PUBLISHED", now.minusDays(3), now);
            linkArticleService(em, a1, svcCut);
            linkArticleService(em, a1, svcCombo);

            Article a2 = article(em, admin, "Quy trình cạo râu khăn nóng chuẩn quý ông", "quy-trinh-cao-rau-khan-nong",
                    "Trải nghiệm thư giãn giúp làm mềm nang lông và tránh kích ứng da mặt.",
                    "Bước đắp khăn ấm giúp lỗ chân lông giãn nở tự nhiên trước khi đi dao cạo.\n\nSau khi hoàn tất, thoa nước hoa hồng không cồn để làm dịu làn da ngay lập tức.",
                    "/img/work-beard-shave.jpg", "PUBLISHED", now.minusDays(1), now);
            linkArticleService(em, a2, svcBeard);

            article(em, admin, "Xu hướng tóc nam mùa lễ hội (Bản nháp)", "xu-huong-toc-nam-ban-nhap",
                    "Bài viết nội bộ đang biên tập, chưa công khai.",
                    "Nội dung thử nghiệm bản nháp.", "/img/work-pompadour.jpg", "DRAFT", null, now);

            notification(em, confSch, "EMAIL", "BOOKED", "bao@example.com",
                    "{\"appointmentCode\":\"BH-CONF-001\",\"type\":\"BOOKED\"}", now.minusMinutes(5), null,
                    "PENDING", 0, "notif-demo-pending-1", null, null, now);
            notification(em, cancSch, "SMS", "REMINDER", "0912345602",
                    "{\"appointmentCode\":\"BH-CANC-001\",\"type\":\"REMINDER\"}", now.minusMinutes(5), null,
                    "PENDING", 0, "notif-demo-stale-2", null, null, now);
            notification(em, done1Sch1, "EMAIL", "BOOKED", "nam@example.com",
                    "{\"appointmentCode\":\"BH-DONE-001\",\"type\":\"BOOKED\"}", now.minusHours(2), null,
                    "FAILED", 3, "notif-demo-failed-3", null, "SMTP gateway timeout", now);
            notification(em, done2Sch1, "EMAIL", "BOOKED", "nam@example.com",
                    "{\"appointmentCode\":\"BH-DONE-002\",\"type\":\"BOOKED\"}", now.minusDays(1), now.minusDays(1),
                    "SENT", 1, "notif-demo-sent-4", "LOCAL-DEMO-4", null, now);

            em.flush();
        });
    }

    private static Branch branch(EntityManager em, String name, String address, String phone, String email, OffsetDateTime now) {
        Branch b = new Branch();
        b.setName(name);
        b.setAddress(address);
        b.setPhone(phone);
        b.setEmail(email);
        b.setTimezone("Asia/Ho_Chi_Minh");
        b.setCancellationNoticeMinutes(120);
        b.setStatus(ACTIVE);
        b.setCreatedAt(now);
        b.setUpdatedAt(now);
        em.persist(b);
        em.flush();
        return b;
    }

    private static void branchHours(BranchScheduleRepository repo, Branch branch, LocalDate day, ZoneId zone, OffsetDateTime now) {
        BranchSchedule bs = new BranchSchedule();
        bs.setBranch(branch);
        bs.setStartsAt(day.atTime(8, 0).atZone(zone).toOffsetDateTime());
        bs.setEndsAt(day.atTime(21, 0).atZone(zone).toOffsetDateTime());
        bs.setType("OPEN");
        bs.setStatus(ACTIVE);
        bs.setCreatedAt(now);
        bs.setUpdatedAt(now);
        repo.save(bs);
    }

    private static Account account(EntityManager em, String name, String phone, String email, OffsetDateTime now) {
        Account a = new Account();
        a.setFullName(name);
        a.setPhone(phone);
        a.setEmail(email);
        a.setPasswordHash(SEEDED_BCRYPT_HASH);
        a.setStatus(ACTIVE);
        a.setCreatedAt(now);
        a.setUpdatedAt(now);
        em.persist(a);
        em.flush();
        return a;
    }

    private static BarberLevel barberLevel(EntityManager em, String name, int rankOrder, String desc, OffsetDateTime now) {
        BarberLevel lvl = new BarberLevel();
        lvl.setName(name);
        lvl.setRankOrder(rankOrder);
        lvl.setDescription(desc);
        lvl.setStatus(ACTIVE);
        lvl.setCreatedAt(now);
        lvl.setUpdatedAt(now);
        em.persist(lvl);
        return lvl;
    }

    private static Specialty specialty(EntityManager em, String name, String desc, OffsetDateTime now) {
        Specialty s = new Specialty();
        s.setName(name);
        s.setDescription(desc);
        s.setStatus(ACTIVE);
        s.setCreatedAt(now);
        s.setUpdatedAt(now);
        em.persist(s);
        em.flush();
        return s;
    }

    private static Barber barber(EntityManager em, String name, String phone, String email, Branch branch,
                                 BarberLevel level, String avatarUrl, String bio, LocalDate startedOn,
                                 String igUrl, OffsetDateTime now) {
        Account acc = account(em, name, phone, email, now);
        Barber b = new Barber();
        b.setAccount(acc);
        b.setBranch(branch);
        b.setBarberLevel(level);
        b.setAvatarUrl(avatarUrl);
        b.setBio(bio);
        b.setCareerStartedOn(startedOn);
        b.setInstagramUrl(igUrl);
        b.setStatus(ACTIVE);
        b.setCreatedAt(now);
        b.setUpdatedAt(now);
        em.persist(b);
        em.flush();
        return b;
    }

    private static void linkSpecialty(EntityManager em, Barber barber, Specialty specialty) {
        BarberSpecialty bs = new BarberSpecialty();
        BarberSpecialtyId id = new BarberSpecialtyId();
        id.setBarberId(barber.getId());
        id.setSpecialtyId(specialty.getId());
        bs.setId(id);
        bs.setBarber(barber);
        bs.setSpecialty(specialty);
        em.persist(bs);
    }

    private static ServiceCategory category(EntityManager em, String name, String desc, OffsetDateTime now) {
        ServiceCategory sc = new ServiceCategory();
        sc.setName(name);
        sc.setDescription(desc);
        sc.setStatus(ACTIVE);
        sc.setCreatedAt(now);
        sc.setUpdatedAt(now);
        em.persist(sc);
        return sc;
    }

    private static Service service(EntityManager em, Branch branch, ServiceCategory category, String name,
                                   String desc, BigDecimal price, String imageUrl, boolean combo, OffsetDateTime now) {
        Service s = new Service();
        s.setBranch(branch);
        s.setServiceCategory(category);
        s.setName(name);
        s.setDescription(desc);
        s.setBasePrice(price);
        s.setImageUrl(imageUrl);
        s.setIsCombo(combo);
        s.setStatus(ACTIVE);
        s.setCreatedAt(now);
        s.setUpdatedAt(now);
        em.persist(s);
        em.flush();
        return s;
    }

    private static ServiceStage stage(EntityManager em, Service service, String name, int seq,
                                      int durationMinutes, int minGap, OffsetDateTime now) {
        ServiceStage st = new ServiceStage();
        st.setService(service);
        st.setName(name);
        st.setSequenceOrder(seq);
        st.setEstimatedDurationMinutes(durationMinutes);
        st.setMinimumGapMinutes(minGap);
        st.setIsRequired(true);
        st.setCreatedAt(now);
        st.setUpdatedAt(now);
        em.persist(st);
        return st;
    }

    private static void levelPrice(EntityManager em, Service service, BarberLevel level, BigDecimal price, OffsetDateTime now) {
        ServiceLevelPrice slp = new ServiceLevelPrice();
        slp.setService(service);
        slp.setBarberLevel(level);
        slp.setPrice(price);
        slp.setStatus(ACTIVE);
        slp.setCreatedAt(now);
        slp.setUpdatedAt(now);
        em.persist(slp);
    }

    private static void linkBarberService(EntityManager em, Barber barber, Service service) {
        BarberService bs = new BarberService();
        BarberServiceId id = new BarberServiceId();
        id.setBarberId(barber.getId());
        id.setServiceId(service.getId());
        bs.setId(id);
        bs.setBarber(barber);
        bs.setService(service);
        em.persist(bs);
    }

    private static void cert(EntityManager em, Barber barber, String name, String issuer, LocalDate issuedOn,
                             LocalDate expiresOn, String url, String status, OffsetDateTime now) {
        Certification c = new Certification();
        c.setBarber(barber);
        c.setName(name);
        c.setIssuer(issuer);
        c.setIssuedOn(issuedOn);
        c.setExpiresOn(expiresOn);
        c.setCertificateUrl(url);
        c.setVerificationStatus(status);
        c.setCreatedAt(now);
        c.setUpdatedAt(now);
        em.persist(c);
    }

    private static void portfolio(EntityManager em, Barber barber, String title, String imageUrl, String caption,
                                  int sortOrder, String status, OffsetDateTime now) {
        BarberPortfolio p = new BarberPortfolio();
        p.setBarber(barber);
        p.setTitle(title);
        p.setImageUrl(imageUrl);
        p.setCaption(caption);
        p.setSortOrder(sortOrder);
        p.setStatus(status);
        p.setCreatedAt(now);
        p.setUpdatedAt(now);
        em.persist(p);
    }

    private static Customer customer(EntityManager em, String name, String phone, String email,
                                     Barber favorite, OffsetDateTime now) {
        Customer c = new Customer();
        c.setAccount(account(em, name, phone, email, now));
        c.setFavoriteBarber(favorite);
        c.setCreatedAt(now);
        c.setUpdatedAt(now);
        em.persist(c);
        return c;
    }

    private static void badgeRule(EntityManager em, String name, int minReviews, BigDecimal minAvg,
                                  int rankOrder, String status, OffsetDateTime now) {
        BadgeRule rule = new BadgeRule();
        rule.setName(name);
        rule.setMinimumReviewCount(minReviews);
        rule.setMinimumAverageRating(minAvg);
        rule.setRankOrder(rankOrder);
        rule.setStatus(status);
        rule.setCreatedAt(now);
        rule.setUpdatedAt(now);
        em.persist(rule);
    }

    private static Appointment appointment(EntityManager em, String code, Customer customer, Branch branch,
                                           String status, String contactName, String contactPhone,
                                           OffsetDateTime createdAt, OffsetDateTime updatedAt) {
        Appointment a = new Appointment();
        a.setAppointmentCode(code);
        a.setCustomer(customer);
        a.setBranch(branch);
        a.setStatus(status);
        a.setContactName(contactName);
        a.setContactPhone(contactPhone);
        a.setCancelNoticeMinutes(120);
        a.setPolicyAcceptedAt(createdAt);
        a.setCreatedAt(createdAt);
        a.setUpdatedAt(updatedAt);
        em.persist(a);
        em.flush();
        return a;
    }

    private static AppointmentService appService(EntityManager em, Appointment appt, Service service, int lineNo,
                                                 Barber pricingBarber, BigDecimal agreedPrice, String snapshot,
                                                 String status, OffsetDateTime now) {
        AppointmentService line = new AppointmentService();
        line.setAppointment(appt);
        line.setService(service);
        line.setLineNo(lineNo);
        line.setPricingBarber(pricingBarber);
        line.setAgreedPrice(agreedPrice);
        line.setServiceNameSnapshot(snapshot);
        line.setStatus(status);
        line.setCreatedAt(appt.getCreatedAt());
        line.setUpdatedAt(now);
        em.persist(line);
        return line;
    }

    private static AppointmentSchedule appSchedule(EntityManager em, AppointmentService line, ServiceStage stage,
                                                   OffsetDateTime start, OffsetDateTime end, String status,
                                                   OffsetDateTime now) {
        AppointmentSchedule s = new AppointmentSchedule();
        s.setAppointmentService(line);
        s.setServiceStage(stage);
        s.setStartsAt(start);
        s.setEndsAt(end);
        s.setStatus(status);
        s.setCreatedAt(line.getCreatedAt());
        s.setUpdatedAt(now);
        em.persist(s);
        em.flush();
        return s;
    }

    private static AppointmentDetail appDetail(EntityManager em, AppointmentSchedule sch, Barber barber,
                                               String task, OffsetDateTime start, OffsetDateTime end,
                                               String status, OffsetDateTime now) {
        AppointmentDetail d = new AppointmentDetail();
        d.setAppointmentSchedule(sch);
        d.setBarber(barber);
        d.setTaskDescription(task);
        d.setStartsAt(start);
        d.setEndsAt(end);
        d.setStatus(status);
        d.setCreatedAt(sch.getCreatedAt());
        d.setUpdatedAt(now);
        em.persist(d);
        return d;
    }

    private static void review(EntityManager em, AppointmentDetail detail, BigDecimal rating, String comment,
                               String status, OffsetDateTime createdAt) {
        Review r = new Review();
        r.setAppointmentDetail(detail);
        r.setRating(rating);
        r.setComment(comment);
        r.setStatus(status);
        r.setCreatedAt(createdAt);
        r.setUpdatedAt(createdAt);
        em.persist(r);
    }

    private static Payment payment(EntityManager em, Appointment appt, Payment original, BigDecimal amount,
                                   String method, String type, String status, String ref, String idem,
                                   OffsetDateTime paidAt, OffsetDateTime now) {
        Payment p = new Payment();
        p.setAppointment(appt);
        p.setOriginalPayment(original);
        p.setAmount(amount);
        p.setMethod(method);
        p.setType(type);
        p.setStatus(status);
        p.setTransactionReference(ref);
        p.setIdempotencyKey(idem);
        p.setPaidAt(paidAt);
        p.setCreatedAt(paidAt);
        p.setUpdatedAt(now);
        em.persist(p);
        em.flush();
        return p;
    }

    private static void allocation(EntityManager em, Payment payment, AppointmentService line, BigDecimal amount) {
        PaymentAllocation pa = new PaymentAllocation();
        PaymentAllocationId id = new PaymentAllocationId();
        id.setPaymentId(payment.getId());
        id.setAppointmentServiceId(line.getId());
        pa.setId(id);
        pa.setPayment(payment);
        pa.setAppointmentService(line);
        pa.setAmount(amount);
        em.persist(pa);
    }

    private static Article article(EntityManager em, Admin admin, String title, String slug, String summary,
                                   String content, String coverUrl, String status, OffsetDateTime publishedAt,
                                   OffsetDateTime now) {
        Article a = new Article();
        a.setAdmin(admin);
        a.setTitle(title);
        a.setSlug(slug);
        a.setSummary(summary);
        a.setContent(content);
        a.setCoverImageUrl(coverUrl);
        a.setStatus(status);
        a.setPublishedAt(publishedAt);
        a.setCreatedAt(now);
        a.setUpdatedAt(now);
        em.persist(a);
        em.flush();
        return a;
    }

    private static void linkArticleService(EntityManager em, Article article, Service service) {
        ArticleService link = new ArticleService();
        ArticleServiceId id = new ArticleServiceId();
        id.setArticleId(article.getId());
        id.setServiceId(service.getId());
        link.setId(id);
        link.setArticle(article);
        link.setService(service);
        em.persist(link);
    }

    private static void notification(EntityManager em, AppointmentSchedule sch, String channel, String type,
                                     String destination, String payload, OffsetDateTime scheduledAt,
                                     OffsetDateTime sentAt, String status, int attempts, String idem,
                                     String providerRef, String lastError, OffsetDateTime now) {
        Notification n = new Notification();
        n.setAppointmentSchedule(sch);
        n.setChannel(channel);
        n.setType(type);
        n.setDestination(destination);
        n.setPayload(payload);
        n.setScheduledAt(scheduledAt);
        n.setSentAt(sentAt);
        n.setStatus(status);
        n.setAttemptCount(attempts);
        n.setIdempotencyKey(idem);
        n.setProviderReference(providerRef);
        n.setLastError(lastError);
        n.setCreatedAt(now);
        n.setUpdatedAt(now);
        em.persist(n);
    }
}
