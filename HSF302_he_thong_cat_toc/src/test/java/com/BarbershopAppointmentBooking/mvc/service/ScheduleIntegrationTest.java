package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.dto.*;
import com.BarbershopAppointmentBooking.mvc.dto.request.ScheduleRequests;
import com.BarbershopAppointmentBooking.mvc.entity.*;
import com.BarbershopAppointmentBooking.mvc.exception.ScheduleException;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.BeanWrapperImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.*;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @ActiveProfiles("test") @AutoConfigureMockMvc @Transactional
@Import(ScheduleIntegrationTest.TimeConfig.class)
class ScheduleIntegrationTest {
    @TestConfiguration static class TimeConfig {
        @Bean @Primary Clock testClock() { return Clock.fixed(Instant.parse("2026-12-09T01:00:00Z"),ZoneOffset.UTC); }
    }
    @Autowired EntityManager em;
    @Autowired ScheduleService scheduleService;
    @Autowired Clock clock;
    @Autowired MockMvc mvc;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactionManager;
    Branch branch; Barber barber; Admin admin; Customer customer;
    com.BarbershopAppointmentBooking.mvc.entity.Service service;
    ServiceStage stage;
    final LocalDate date=LocalDate.of(2026,12,10);

    <T> T stamped(T entity) {
        var wrapper=new BeanWrapperImpl(entity);
        var now=OffsetDateTime.now(clock);
        if(wrapper.isWritableProperty("createdAt"))wrapper.setPropertyValue("createdAt",now);
        if(wrapper.isWritableProperty("updatedAt"))wrapper.setPropertyValue("updatedAt",now);
        return entity;
    }
    Account account(String name) {
        var a=stamped(new Account());a.setFullName(name);a.setPhone(UUID.randomUUID().toString().substring(0,15));
        a.setPasswordHash("unused-schedule-test-fixture");a.setStatus("ACTIVE");return persist(a);
    }
    @BeforeEach void setup() {
        branch=em.find(Branch.class, scheduleService.saveBranch(null,new ScheduleRequests.BranchInput("Test","Address","0123456789",null,"Asia/Ho_Chi_Minh",120)).getId());
        barber=stamped(new Barber());barber.setAccount(account("Barber"));barber.setBranch(branch);barber.setStatus("ACTIVE");persist(barber);
        admin=stamped(new Admin());admin.setAccount(account("Admin"));persist(admin);
        customer=stamped(new Customer());customer.setAccount(account("Customer"));persist(customer);
        var category=stamped(new ServiceCategory());category.setName("Hair");category.setStatus("ACTIVE");persist(category);
        service=stamped(new com.BarbershopAppointmentBooking.mvc.entity.Service());service.setBranch(branch);service.setServiceCategory(category);
        service.setName("Haircut");service.setBasePrice(new BigDecimal("100000"));service.setIsCombo(false);service.setStatus("ACTIVE");persist(service);
        stage=stamped(new ServiceStage());stage.setService(service);stage.setName("Cut");stage.setSequenceOrder(1);stage.setEstimatedDurationMinutes(60);
        stage.setMinimumGapMinutes(0);stage.setIsRequired(true);persist(stage);em.flush();
        var skill=new BarberService();var skillId=new BarberServiceId();skillId.setBarberId(barber.getId());skillId.setServiceId(service.getId());
        skill.setId(skillId);skill.setBarber(barber);skill.setService(service);persist(skill);em.flush();
    }
    OffsetDateTime at(LocalDate d,String time) { return d.atTime(LocalTime.parse(time)).atZone(ZoneId.of(branch.getTimezone())).toOffsetDateTime(); }
    ScheduleRequests.Shift shift(LocalDate d,String type,String from,String to) {return new ScheduleRequests.Shift(d.getDayOfWeek().getValue(),LocalTime.parse(from),LocalTime.parse(to),type);}
    void roster(LocalDate d,String start,String end,boolean lunch) {
        scheduleService.saveHours(null,new ScheduleRequests.Hours(branch.getId(),d.atTime(7,0),d.atTime(20,0),"OPEN",null));
        var shifts=new ArrayList<ScheduleRequests.Shift>();shifts.add(shift(d,"WORKING",start,end));
        if(lunch)shifts.add(shift(d,"BREAK","12:00","13:00"));
        scheduleService.replaceRoster(new ScheduleRequests.Roster(barber.getId(),d,d,shifts));
    }
    AppointmentDetail detail(String start,String end) {
        var a=stamped(new Appointment());a.setAppointmentCode(UUID.randomUUID().toString());a.setBranch(branch);a.setCustomer(customer);
        a.setStatus("PENDING");a.setContactName("Customer");a.setContactPhone("0123456789");a.setCancelNoticeMinutes(120);a.setPolicyAcceptedAt(OffsetDateTime.now(clock));persist(a);
        var line=stamped(new AppointmentService());line.setAppointment(a);line.setService(service);line.setLineNo(1);line.setPricingBarber(barber);
        line.setAgreedPrice(new BigDecimal("100000"));line.setServiceNameSnapshot("Haircut");line.setStatus("PENDING");persist(line);
        var visit=stamped(new AppointmentSchedule());visit.setAppointmentService(line);visit.setServiceStage(stage);visit.setStartsAt(at(date,start));visit.setEndsAt(at(date,end));visit.setStatus("PENDING");persist(visit);
        var d=stamped(new AppointmentDetail());d.setAppointmentSchedule(visit);d.setBarber(barber);d.setTaskDescription("Cut");d.setStartsAt(visit.getStartsAt());d.setEndsAt(visit.getEndsAt());d.setStatus("PENDING");persist(d);em.flush();return d;
    }
    List<String> starts(LocalDate d,int duration) {return scheduleService.getAvailableSlots(branch.getId(),barber.getId(),d,duration).slots().stream().map(s->s.start().toLocalTime().toString()).toList();}
    @Test void fullDurationAndTouchingBookingBoundary() {
        roster(date,"09:00","17:00",true);var d=detail("10:00","11:00");scheduleService.reserveBooking(d.getId());
        var slots=starts(date,60);
        assertTrue(slots.containsAll(List.of("09:00","11:00","13:00","16:00")));
        assertFalse(slots.contains("09:30"));assertFalse(slots.contains("11:30"));assertFalse(slots.contains("16:30"));
        var overlapping=detail("10:30","11:30");
        assertThrows(ScheduleException.class,()->scheduleService.reserveBooking(overlapping.getId()));
    }
    @Test void repeatedQueriesDoNotGenerateDuplicateShifts() {
        roster(date,"09:00","17:00",true);starts(date,45);starts(date,45);
        assertEquals(2,em.createQuery("from BarberSchedule s where s.barber.id=:id", BarberSchedule.class).setParameter("id", barber.getId()).getResultList().size());
        assertTrue(starts(date,45).contains("16:00"));assertFalse(starts(date,45).contains("16:30"));
    }
    @Test void dailyRosterSelectsTwoOfFiveAndOnlyThoseTwoAcceptBookings() {
        roster(date,"09:00","17:00",false);
        var barbers = new ArrayList<>(List.of(barber));
        for (int n = 2; n <= 5; n++) {
            var other = stamped(new Barber());
            other.setAccount(account("Barber " + n)); other.setBranch(branch); other.setStatus("ACTIVE");
            em.persist(other);
            barbers.add(other);
            scheduleService.replaceRoster(new ScheduleRequests.Roster(other.getId(), date, date,
                    List.of(shift(date,"WORKING","09:00","17:00"))));
        }
        var leave = scheduleService.requestLeave(barber.getId(), new ScheduleRequests.Leave(
                date.atTime(9,0), date.atTime(17,0), "Vắng cả ca"));
        scheduleService.decideLeave(leave.getId(), admin.getId(), new ScheduleRequests.Decision("APPROVED", null));

        var input = new ScheduleRequests.DailyRoster(branch.getId(), date, date);
        var assigned = scheduleService.assignDailyRosters(input);
        assertEquals(List.of("Barber 2", "Barber 3"), assigned.getFirst().barbers());
        assertEquals(assigned, scheduleService.assignDailyRosters(input));
        assertEquals(2, barbers.stream().filter(b -> !scheduleService.getAvailableSlots(
                branch.getId(), b.getId(), date, 60).slots().isEmpty()).count());
    }

    @Test void dailyRosterReportsDateWithoutTwoEligibleBarbers() {
        roster(date,"09:00","17:00",false);
        var input = new ScheduleRequests.DailyRoster(branch.getId(), date, date);
        var error = assertThrows(ScheduleException.class, () -> scheduleService.assignDailyRosters(input));
        assertTrue(error.getMessage().contains(date.toString()));
        assertTrue(scheduleService.getDailyRosters(branch.getId(), date, date).isEmpty());
    }
    @Test void bookingHorizonIsEnforcedToTheInstant() {
        var last=LocalDate.of(2026,12,23);roster(last,"07:00","10:00",false);
        assertEquals(List.of("07:00","07:30","08:00"),starts(last,30));
        assertThrows(ScheduleException.class,()->starts(last.plusDays(1),30));
    }
    @Test void pendingLeaveDoesNotBlockApprovedLeaveDoesAndAdminCanRevoke() {
        roster(date,"09:00","17:00",false);
        var leave=scheduleService.requestLeave(barber.getId(),new ScheduleRequests.Leave(date.atTime(10,0),date.plusDays(1).atTime(10,0),"Family"));
        assertTrue(starts(date,60).contains("10:00"));
        scheduleService.decideLeave(leave.getId(),admin.getId(),new ScheduleRequests.Decision("APPROVED","OK"));
        assertFalse(starts(date,60).contains("10:00"));
        scheduleService.decideLeave(leave.getId(),admin.getId(),new ScheduleRequests.Decision("CANCELLED","Withdrawn"));
        assertTrue(starts(date,60).contains("10:00"));
    }
    @Test void overlappingPendingLeaveIsRejected() {
        scheduleService.requestLeave(barber.getId(),new ScheduleRequests.Leave(date.atTime(10,0),date.atTime(12,0),"Family"));
        assertThrows(ScheduleException.class,()->scheduleService.requestLeave(barber.getId(),new ScheduleRequests.Leave(date.atTime(11,0),date.atTime(13,0),"Other")));
    }
    @Test void leaveApprovalReturnsAffectedBookingWithoutCancellingIt() {
        roster(date,"09:00","17:00",false);var d=detail("10:00","11:00");scheduleService.reserveBooking(d.getId());
        var leave=scheduleService.requestLeave(barber.getId(),new ScheduleRequests.Leave(date.atTime(10,0),date.atTime(12,0),"Family"));
        var ex=assertThrows(ScheduleException.class,()->scheduleService.decideLeave(leave.getId(),admin.getId(),new ScheduleRequests.Decision("APPROVED",null)));
        assertEquals(List.of(d.getId()),ex.getAffectedDetailIds());assertEquals("PENDING",d.getStatus());assertEquals("PENDING",leave.getStatus());
    }
    @Test void rosterChangeProtectsBookings() {
        roster(date,"09:00","17:00",false);var d=detail("10:00","11:00");scheduleService.reserveBooking(d.getId());
        var ex=assertThrows(ScheduleException.class,()->scheduleService.replaceRoster(new ScheduleRequests.Roster(barber.getId(),date,date,List.of(shift(date,"WORKING","13:00","17:00")))));
        assertEquals(List.of(d.getId()),ex.getAffectedDetailIds());
    }
    @Test void rejectsOverlappingShiftsAndBreakOutsideWork() {
        scheduleService.saveHours(null,new ScheduleRequests.Hours(branch.getId(),date.atTime(7,0),date.atTime(20,0),"OPEN",null));
        assertThrows(ScheduleException.class,()->scheduleService.replaceRoster(new ScheduleRequests.Roster(barber.getId(),date,date,List.of(shift(date,"WORKING","09:00","12:00"),shift(date,"WORKING","11:00","13:00")))));
        assertThrows(ScheduleException.class,()->scheduleService.replaceRoster(new ScheduleRequests.Roster(barber.getId(),date,date,List.of(shift(date,"WORKING","09:00","12:00"),shift(date,"BREAK","12:00","13:00")))));
        assertDoesNotThrow(()->scheduleService.replaceRoster(new ScheduleRequests.Roster(barber.getId(),date,date,List.of(shift(date,"WORKING","09:00","12:00"),shift(date,"WORKING","13:00","17:00")))));
    }
    @Test void expiredUnpaidHoldReleasesImmediatelyOnAvailabilityQuery() {
        roster(date,"09:00","17:00",false);var d=detail("10:00","11:00");scheduleService.reserveBooking(d.getId());
        var hold=scheduleService.createBookingHold(d.getAppointmentSchedule().getAppointmentService().getAppointment().getId(),new BigDecimal("50000"));
        assertEquals(Duration.ofMinutes(15),Duration.between(hold.getCreatedAt(),hold.getExpiresAt()));
        var deadline=hold.getExpiresAt();scheduleService.createBookingHold(hold.getAppointmentId(),new BigDecimal("50000"));assertEquals(deadline,hold.getExpiresAt());
        hold.setCreatedAt(OffsetDateTime.now(clock).minusMinutes(15));hold.setExpiresAt(OffsetDateTime.now(clock));BookingHoldDto.convertToDto(em.merge(hold.convertToEntity(em)));em.flush();
        assertTrue(starts(date,60).contains("10:00"));assertEquals("EXPIRED",em.find(BookingHold.class, hold.getId()).getStatus());assertEquals("CANCELLED",d.getStatus());
    }
    @Test void paidHoldAndPendingWithoutPaymentHoldRemainBlocked() {
        roster(date,"09:00","17:00",false);var d=detail("10:00","11:00");scheduleService.reserveBooking(d.getId());
        var hold=scheduleService.createBookingHold(d.getAppointmentSchedule().getAppointmentService().getAppointment().getId(),new BigDecimal("50000"));
        hold.setCreatedAt(OffsetDateTime.now(clock).minusMinutes(15));hold.setExpiresAt(OffsetDateTime.now(clock));BookingHoldDto.convertToDto(em.merge(hold.convertToEntity(em)));
        var p=stamped(new Payment());p.setAppointment(em.find(Appointment.class, hold.getAppointmentId()));p.setAmount(new BigDecimal("50000"));p.setMethod("CASH");p.setType("COLLECTION");p.setStatus("SUCCEEDED");p.setIdempotencyKey(UUID.randomUUID().toString());p.setPaidAt(OffsetDateTime.now(clock).minusSeconds(1));persist(p);
        var other=detail("14:00","15:00");scheduleService.reserveBooking(other.getId());
        var slots=starts(date,60);assertFalse(slots.contains("10:00"));assertFalse(slots.contains("14:00"));assertEquals("PAID",em.find(BookingHold.class, hold.getId()).getStatus());
    }
    @Test void managementRequiresSharedAuthenticationAndScheduleLoginIsAbsent() throws Exception {
        // TV1 đã ghép Spring Security: chưa đăng nhập thì API trả 401, trang chuyển về /login, sai role trả 403.
        mvc.perform(get("/api/schedule/admin/leaves")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/schedule/admin/rosters").with(csrf()).contentType("application/json").content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/schedule/admin/rosters").contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/schedule/barber/leaves")).andExpect(status().isUnauthorized());
        mvc.perform(get("/admin/schedules")).andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", org.hamcrest.Matchers.containsString("/login")));
        mvc.perform(get("/api/schedule/admin/leaves").with(user("customer").roles("CUSTOMER"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/schedule/barber/leaves").with(user("admin").roles("ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/schedule/admin/leaves").with(user("admin").roles("ADMIN"))).andExpect(status().isOk());
        mvc.perform(get("/api/schedule/auth").with(user("admin").roles("ADMIN"))).andExpect(status().isNotFound());
        mvc.perform(post("/api/schedule/auth/login").with(csrf()).with(user("admin").roles("ADMIN"))).andExpect(status().isNotFound());
        mvc.perform(post("/api/schedule/auth/logout").with(csrf()).with(user("admin").roles("ADMIN"))).andExpect(status().isNotFound());
        mvc.perform(get("/login")).andExpect(status().isOk());
    }
    @Test void publicSlotsUseCatalogDurationAndDoNotExposeCustomerData() throws Exception {
        mvc.perform(get("/customer/booking-step3-time").with(user("customer").roles("CUSTOMER"))).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/booking/step3"));
        roster(date,"09:00","17:00",false);
        mvc.perform(get("/api/schedule/availability").with(user("customer").roles("CUSTOMER")).param("branchId",branch.getId().toString()).param("barberId",barber.getId().toString())
                .param("stageId",stage.getId().toString()).param("date",date.toString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.slots[0].start").exists()).andExpect(jsonPath("$.customerName").doesNotExist());
    }
    @Test void replacingRosterPreservesHistoryAndSavesDtoUpdates() {
        roster(date,"09:00","17:00",false);starts(date,60);
        scheduleService.replaceRoster(new ScheduleRequests.Roster(barber.getId(),date,date,List.of(shift(date,"WORKING","13:00","17:00"))));
        assertEquals(List.of("13:00","13:30","14:00","14:30","15:00","15:30","16:00"),starts(date,60));
        assertEquals(1,em.createQuery("from ScheduleTemplate t where t.barber.id=:id and t.status='INACTIVE'", ScheduleTemplate.class).setParameter("id", barber.getId()).getResultList().size());
        assertEquals(1,em.createQuery("from BarberSchedule s where s.barber.id=:id and s.status='CANCELLED'", BarberSchedule.class).setParameter("id", barber.getId()).getResultList().size());
    }
    @Test
    @org.springframework.test.annotation.DirtiesContext(methodMode=org.springframework.test.annotation.DirtiesContext.MethodMode.AFTER_METHOD)
    void conflictingHoursChangeRollsBackAcrossServiceBoundary() {
        roster(date,"09:00","17:00",false);
        var detail=detail("10:00","11:00");
        scheduleService.reserveBooking(detail.getId());
        var hoursId=scheduleService.getHours(branch.getId(),date,date).getFirst().id();
        Long detailId=detail.getId();
        org.springframework.test.context.transaction.TestTransaction.flagForCommit();
        org.springframework.test.context.transaction.TestTransaction.end();

        var conflict=assertThrows(ScheduleException.class,()->scheduleService.cancelHours(hoursId));
        assertEquals(List.of(detailId),conflict.getAffectedDetailIds());
        new org.springframework.transaction.support.TransactionTemplate(transactionManager).executeWithoutResult(tx -> {
            assertEquals("ACTIVE",em.find(BranchSchedule.class, hoursId).getStatus());
            assertEquals("PENDING",em.find(AppointmentDetail.class, detailId).getStatus());
        });
    }
    @Test
    @org.springframework.test.annotation.DirtiesContext(methodMode=org.springframework.test.annotation.DirtiesContext.MethodMode.AFTER_METHOD)
    void concurrentReservationsAllowOnlyOneBooking() throws Exception {
        roster(date,"09:00","17:00",false);
        var first=detail("10:00","11:00");var second=detail("10:00","11:00");Long barberId=barber.getId();
        org.springframework.test.context.transaction.TestTransaction.flagForCommit();
        org.springframework.test.context.transaction.TestTransaction.end();
        var gate=new java.util.concurrent.CountDownLatch(1);
        var executor=java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var futures=new ArrayList<java.util.concurrent.Future<Boolean>>();
            for(Long id:List.of(first.getId(),second.getId()))futures.add(executor.submit(()->{
                gate.await();
                try {scheduleService.reserveBooking(id);return true;}catch(ScheduleException ex){return false;}
            }));
            gate.countDown();int successes=0;
            for(var future:futures)if(future.get(15,java.util.concurrent.TimeUnit.SECONDS))successes++;
            assertEquals(1,successes);
            new org.springframework.transaction.support.TransactionTemplate(transactionManager).executeWithoutResult(tx ->
                    assertEquals(1,em.createQuery("from BarberSchedule s where s.barber.id=:id and s.type='BOOKING' and s.status='ACTIVE'", BarberSchedule.class).setParameter("id", barberId).getResultList().size()));
        } finally {executor.shutdownNow();}
    }

    Payment collection(BookingHoldDto hold, String amount, String status, OffsetDateTime paidAt) {
        var payment=stamped(new Payment()); payment.setAppointment(em.find(Appointment.class, hold.getAppointmentId()));
        payment.setAmount(new BigDecimal(amount)); payment.setMethod("CASH"); payment.setType("COLLECTION");
        payment.setStatus(status); payment.setIdempotencyKey(UUID.randomUUID().toString()); payment.setPaidAt(paidAt);
        return persist(payment);
    }
    @Test void sufficientDepositAutomaticallyConfirmsAllTasksAndRetryNeverRegressesProgress() {
        roster(date,"09:00","17:00",false);
        var first=detail("10:00","11:00"); var second=detail("14:00","15:00");
        var booking=first.getAppointmentSchedule().getAppointmentService().getAppointment();
        second.getAppointmentSchedule().getAppointmentService().setAppointment(booking); em.flush();
        scheduleService.reserveBooking(first.getId()); scheduleService.reserveBooking(second.getId());
        var hold=scheduleService.createBookingHold(booking.getId(),new BigDecimal("50000"));
        collection(hold,"20000","SUCCEEDED",OffsetDateTime.now(clock));
        scheduleService.paymentRecorded(booking.getId());
        assertEquals("PENDING",booking.getStatus()); assertEquals("PENDING",first.getStatus());
        collection(hold,"30000","SUCCEEDED",OffsetDateTime.now(clock));
        scheduleService.paymentRecorded(booking.getId());
        assertEquals("PAID",em.find(BookingHold.class, hold.getId()).getStatus());
        assertEquals("CONFIRMED",booking.getStatus());
        for(var task:List.of(first,second)) {
            assertEquals("CONFIRMED",task.getStatus());
            assertEquals("CONFIRMED",task.getAppointmentSchedule().getStatus());
            assertEquals("CONFIRMED",task.getAppointmentSchedule().getAppointmentService().getStatus());
        }
        first.setStatus("IN_PROGRESS"); first.getAppointmentSchedule().setStatus("IN_PROGRESS");
        first.getAppointmentSchedule().getAppointmentService().setStatus("IN_PROGRESS");booking.setStatus("IN_PROGRESS");em.flush();
        scheduleService.paymentRecorded(booking.getId()); scheduleService.expireBookingHolds(branch.getId());
        assertEquals("IN_PROGRESS",first.getStatus()); assertEquals("IN_PROGRESS",booking.getStatus());
        assertEquals(2,em.createQuery("from BarberSchedule s where s.type='BOOKING' and s.status='ACTIVE' and s.barber.id=:id", BarberSchedule.class).setParameter("id", barber.getId()).getResultList().size());
    }
    @Test void failedPreHoldAndFutureDatedPaymentsDoNotConfirmBooking() {
        roster(date,"09:00","17:00",false);var task=detail("10:00","11:00");scheduleService.reserveBooking(task.getId());
        var hold=scheduleService.createBookingHold(task.getAppointmentSchedule().getAppointmentService().getAppointment().getId(),new BigDecimal("50000"));
        collection(hold,"50000","FAILED",OffsetDateTime.now(clock));
        collection(hold,"50000","SUCCEEDED",hold.getCreatedAt().minusSeconds(1));
        collection(hold,"50000","SUCCEEDED",OffsetDateTime.now(clock).plusSeconds(1));
        scheduleService.paymentRecorded(hold.getAppointmentId());
        assertEquals("WAITING",em.find(BookingHold.class, hold.getId()).getStatus());assertEquals("PENDING",task.getStatus());
    }

    @Test void historicalRefundDoesNotCountTowardsUnconfirmedDeposit() {
        roster(date,"09:00","17:00",false);
        var task = detail("10:00","11:00");
        scheduleService.reserveBooking(task.getId());
        var booking = task.getAppointmentSchedule().getAppointmentService().getAppointment();
        var hold = scheduleService.createBookingHold(booking.getId(), new BigDecimal("50000"));
        var now = OffsetDateTime.now(clock);
        var original = collection(hold,"30000","SUCCEEDED",now);
        var refund = stamped(new Payment());
        refund.setAppointment(booking);
        refund.setOriginalPayment(original);
        refund.setAmount(new BigDecimal("30000"));
        refund.setMethod("CASH");
        refund.setType("REFUND");
        refund.setStatus("SUCCEEDED");
        refund.setIdempotencyKey(UUID.randomUUID().toString());
        refund.setPaidAt(now);
        persist(refund);

        collection(hold,"20000","SUCCEEDED",now);
        scheduleService.paymentRecorded(booking.getId());
        assertEquals("PENDING", booking.getStatus());
        collection(hold,"30000","SUCCEEDED",now);
        scheduleService.paymentRecorded(booking.getId());
        assertEquals("CONFIRMED", booking.getStatus());
    }
    @Test void paymentAtDeadlineExpiresAndLaterCallbacksCannotResurrectBooking() {
        roster(date,"09:00","17:00",false);var task=detail("10:00","11:00");scheduleService.reserveBooking(task.getId());
        var hold=scheduleService.createBookingHold(task.getAppointmentSchedule().getAppointmentService().getAppointment().getId(),new BigDecimal("50000"));
        hold.setCreatedAt(OffsetDateTime.now(clock).minusMinutes(15));hold.setExpiresAt(OffsetDateTime.now(clock));
        BookingHoldDto.convertToDto(em.merge(hold.convertToEntity(em)));
        collection(hold,"50000","SUCCEEDED",hold.getExpiresAt());scheduleService.paymentRecorded(hold.getAppointmentId());
        assertEquals("EXPIRED",em.find(BookingHold.class, hold.getId()).getStatus());assertEquals("CANCELLED",task.getStatus());
        collection(hold,"50000","SUCCEEDED",hold.getExpiresAt().minusSeconds(1));scheduleService.paymentRecorded(hold.getAppointmentId());
        assertEquals("EXPIRED",em.find(BookingHold.class, hold.getId()).getStatus());assertEquals("CANCELLED",task.getStatus());
    }
    @Test void depositDoesNotRestoreManuallyCancelledAppointment() {
        roster(date,"09:00","17:00",false);var task=detail("10:00","11:00");scheduleService.reserveBooking(task.getId());
        var booking=task.getAppointmentSchedule().getAppointmentService().getAppointment();
        var hold=scheduleService.createBookingHold(booking.getId(),new BigDecimal("50000"));
        booking.setStatus("CANCELLED");task.setStatus("CANCELLED");scheduleService.releaseBooking(task.getId());
        collection(hold,"50000","SUCCEEDED",OffsetDateTime.now(clock));scheduleService.paymentRecorded(booking.getId());
        assertEquals("CANCELLED",booking.getStatus());assertEquals("CANCELLED",task.getStatus());
        assertEquals("PAID",em.find(BookingHold.class, hold.getId()).getStatus());
        assertEquals(0,em.createQuery("from BarberSchedule s where s.appointmentDetail.id=:id and s.status='ACTIVE'", BarberSchedule.class).setParameter("id", task.getId()).getResultList().size());
    }
    @Test void depositAmountMustFitDatabaseExactlyAndRetriesKeepOriginalHold() {
        var task=detail("10:00","11:00");
        Long appointmentId=task.getAppointmentSchedule().getAppointmentService().getAppointment().getId();
        for (String amount:List.of("0","-1","0.001","50000.001","1000000000000"))
            assertThrows(ScheduleException.class,()->scheduleService.createBookingHold(appointmentId,new BigDecimal(amount)));
        assertThrows(ScheduleException.class,()->scheduleService.createBookingHold(appointmentId,null));
        assertTrue(em.createQuery("from BookingHold h where h.appointment.id=:id", BookingHold.class).setParameter("id", appointmentId).getResultList().isEmpty());
        var hold=scheduleService.createBookingHold(appointmentId,new BigDecimal("50000.000"));
        assertEquals(new BigDecimal("50000.00"),hold.getRequiredAmount());
        var retry=scheduleService.createBookingHold(appointmentId,new BigDecimal("60000"));
        assertEquals(hold.getId(),retry.getId());assertEquals(hold.getExpiresAt(),retry.getExpiresAt());
        assertEquals(0,hold.getRequiredAmount().compareTo(retry.getRequiredAmount()));
        assertEquals("WAITING",retry.getStatus());assertEquals("PENDING",task.getStatus());
    }

    @Test void depositCannotConfirmAnUnlockedAssignment() {
        roster(date,"09:00","17:00",false);var task=detail("10:00","11:00");
        var hold=scheduleService.createBookingHold(task.getAppointmentSchedule().getAppointmentService().getAppointment().getId(),new BigDecimal("50000"));
        collection(hold,"50000","SUCCEEDED",OffsetDateTime.now(clock));
        var error=assertThrows(ScheduleException.class,()->scheduleService.paymentRecorded(hold.getAppointmentId()));
        assertEquals(List.of(task.getId()),error.getAffectedDetailIds());assertEquals("PENDING",task.getStatus());
        assertEquals("WAITING",em.find(BookingHold.class, hold.getId()).getStatus());
    }

    @Test
    @org.springframework.test.annotation.DirtiesContext(methodMode=org.springframework.test.annotation.DirtiesContext.MethodMode.AFTER_METHOD)
    void concurrentCallbacksAndCleanupAgreeOnOnTimeDeposit() throws Exception {
        roster(date,"09:00","17:00",false);var task=detail("10:00","11:00");scheduleService.reserveBooking(task.getId());
        var hold=scheduleService.createBookingHold(task.getAppointmentSchedule().getAppointmentService().getAppointment().getId(),new BigDecimal("50000"));
        hold.setCreatedAt(OffsetDateTime.now(clock).minusMinutes(15));hold.setExpiresAt(OffsetDateTime.now(clock));
        BookingHoldDto.convertToDto(em.merge(hold.convertToEntity(em)));
        collection(hold,"50000","SUCCEEDED",hold.getExpiresAt().minusSeconds(1));
        Long branchId=branch.getId(),detailId=task.getId(),appointmentId=hold.getAppointmentId();
        org.springframework.test.context.transaction.TestTransaction.flagForCommit();
        org.springframework.test.context.transaction.TestTransaction.end();
        var gate=new java.util.concurrent.CountDownLatch(1);
        var executor=java.util.concurrent.Executors.newFixedThreadPool(3);
        try {
            var futures=new ArrayList<java.util.concurrent.Future<?>>();
            for(int i=0;i<3;i++) {
                boolean cleanup=i==2;
                futures.add(executor.submit(()->{
                    gate.await();
                    if(cleanup)scheduleService.expireBookingHolds(branchId);else scheduleService.paymentRecorded(appointmentId);
                    return null;
                }));
            }
            gate.countDown();
            for(var future:futures)future.get(15,java.util.concurrent.TimeUnit.SECONDS);
            new org.springframework.transaction.support.TransactionTemplate(transactionManager).executeWithoutResult(tx->{
                assertEquals("PAID",em.find(BookingHold.class, hold.getId()).getStatus());
                assertEquals("CONFIRMED",em.find(Appointment.class, appointmentId).getStatus());
                assertEquals("CONFIRMED",em.find(AppointmentDetail.class, detailId).getStatus());
                assertEquals(1,em.createQuery("from BarberSchedule s where s.appointmentDetail.id=:id and s.status='ACTIVE'", BarberSchedule.class).setParameter("id", detailId).getResultList().size());
            });
        } finally {executor.shutdownNow();}
    }

    @Test void barberCanCancelOwnPendingLeaveButNotApprovedOrOthers() {
        var leave = scheduleService.requestLeave(barber.getId(),
                new ScheduleRequests.Leave(date.atTime(9, 0), date.atTime(12, 0), "Việc gia đình"));
        assertThrows(ScheduleException.class, () -> scheduleService.cancelPendingLeave(leave.getId(), barber.getId() + 999L));
        scheduleService.cancelPendingLeave(leave.getId(), barber.getId());
        assertEquals("CANCELLED", em.find(BarberLeave.class, leave.getId()).getStatus());
        assertThrows(ScheduleException.class, () -> scheduleService.cancelPendingLeave(leave.getId(), barber.getId()));

        var approved = scheduleService.requestLeave(barber.getId(),
                new ScheduleRequests.Leave(date.atTime(13, 0), date.atTime(16, 0), "Khám bệnh"));
        scheduleService.decideLeave(approved.getId(), admin.getId(), new ScheduleRequests.Decision("APPROVED", "OK"));
        assertThrows(ScheduleException.class, () -> scheduleService.cancelPendingLeave(approved.getId(), barber.getId()));
    }
    private <T> T persist(T entity) {
        em.persist(entity);
        return entity;
    }
}
