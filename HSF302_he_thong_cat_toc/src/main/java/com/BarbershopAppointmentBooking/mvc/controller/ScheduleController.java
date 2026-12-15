package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.dto.*;
import com.BarbershopAppointmentBooking.mvc.dto.response.ScheduleViews.*;
import com.BarbershopAppointmentBooking.mvc.dto.request.ScheduleRequests;
import com.BarbershopAppointmentBooking.mvc.service.ScheduleService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.*;

@RestController @RequestMapping("/api/schedule")
public class ScheduleController {
    private final ScheduleService scheduleService;

    public ScheduleController(ScheduleService scheduleService) {
        this.scheduleService = scheduleService;
    }
    @GetMapping("/catalog") public Catalog catalog() {return scheduleService.getCatalog();}
    @GetMapping("/admin/branches") public List<BranchDto> branches() {return scheduleService.getBranches();}
    @PutMapping("/admin/branches/{id}/status") public BranchDto branchStatus(@PathVariable Long id,@Valid @RequestBody ScheduleRequests.BranchStatus input) {return scheduleService.changeBranchStatus(id,input);}
    @GetMapping("/availability") public ScheduleAvailabilityDto availability(@RequestParam Long branchId,@RequestParam Long barberId,@RequestParam Long stageId,@RequestParam LocalDate date) {return scheduleService.getAvailability(branchId,barberId,stageId,date);}
    @GetMapping("/admin/weekly-hours") public List<BranchOpeningHourDto> weeklyHours(@RequestParam Long branchId) {return scheduleService.getWeeklyHours(branchId);}
    @PostMapping("/admin/weekly-hours") public void weeklyHours(@Valid @RequestBody ScheduleRequests.WeeklyHours input) {scheduleService.saveWeeklyHours(input);}
    @GetMapping("/admin/hours") public List<HoursView> hours(@RequestParam Long branchId,@RequestParam LocalDate from,@RequestParam LocalDate to) {return scheduleService.getHours(branchId,from,to);}
    @PostMapping("/admin/branches") public BranchDto branch(@Valid @RequestBody ScheduleRequests.BranchInput input) {return scheduleService.saveBranch(null,input);}
    @PutMapping("/admin/branches/{id}") public BranchDto branch(@PathVariable Long id,@Valid @RequestBody ScheduleRequests.BranchInput input) {return scheduleService.saveBranch(id,input);}
    @PostMapping("/admin/hours") public BranchScheduleDto hours(@Valid @RequestBody ScheduleRequests.Hours input) {return scheduleService.saveHours(null,input);}
    @PutMapping("/admin/hours/{id}") public BranchScheduleDto hours(@PathVariable Long id,@Valid @RequestBody ScheduleRequests.Hours input) {return scheduleService.saveHours(id,input);}
    @DeleteMapping("/admin/hours/{id}") public void cancelHours(@PathVariable Long id) {scheduleService.cancelHours(id);}
    @PostMapping("/admin/rosters") public void roster(@Valid @RequestBody ScheduleRequests.Roster input) {scheduleService.replaceRoster(input);}
    @PostMapping("/admin/daily-rosters") public List<DailyRosterView> assignDailyRosters(@Valid @RequestBody ScheduleRequests.DailyRoster input) {return scheduleService.assignDailyRosters(input);}
    @PutMapping("/admin/daily-rosters") public DailyRosterView replaceDuty(@Valid @RequestBody ScheduleRequests.DutyReplacement input) {return scheduleService.replaceDailyRosterBarber(input);}
    @GetMapping("/admin/daily-rosters") public List<DailyRosterView> dailyRosters(@RequestParam Long branchId,@RequestParam LocalDate from,@RequestParam LocalDate to) {return scheduleService.getDailyRosters(branchId,from,to);}
    @GetMapping("/admin/rosters") public List<TemplateView> templates(@RequestParam Long barberId) {return scheduleService.getTemplates(barberId);}
    @PostMapping("/admin/personal") public void personal(@Valid @RequestBody ScheduleRequests.Personal input) {scheduleService.addPersonal(input);}
    @DeleteMapping("/admin/personal/{id}") public void personal(@PathVariable Long id) {scheduleService.cancelPersonal(id);}
    @GetMapping("/admin/calendar") public List<CalendarView> calendar(@RequestParam Long barberId,@RequestParam LocalDate from,@RequestParam LocalDate to) {return scheduleService.getCalendar(barberId,from,to);}
    @GetMapping("/barber/calendar") public List<CalendarView> barberCalendar(@RequestAttribute("authenticatedAccountId") Long accountId,@RequestParam LocalDate from,@RequestParam LocalDate to) {return scheduleService.getCalendar(accountId,from,to);}
    @GetMapping("/admin/leaves") public List<LeaveView> adminLeaves() {return scheduleService.getLeaves(null);}
    @GetMapping("/barber/leaves") public List<LeaveView> barberLeaves(@RequestAttribute("authenticatedAccountId") Long accountId) {return scheduleService.getLeaves(accountId);}
    @PostMapping("/barber/leaves") public BarberLeaveDto requestLeave(@RequestAttribute("authenticatedAccountId") Long accountId,@Valid @RequestBody ScheduleRequests.Leave input) {return scheduleService.requestLeave(accountId,input);}
    @DeleteMapping("/barber/leaves/{id}") public void cancelLeave(@PathVariable Long id,@RequestAttribute("authenticatedAccountId") Long accountId) {scheduleService.cancelPendingLeave(id,accountId);}
    @PostMapping("/admin/leaves/{id}/decision") public void decide(@PathVariable Long id,@RequestAttribute("authenticatedAccountId") Long accountId,@Valid @RequestBody ScheduleRequests.Decision input) {scheduleService.decideLeave(id,accountId,input);}
    @GetMapping("/admin/conflicts") public List<ConflictView> conflicts(@RequestParam List<Long> ids) {return scheduleService.getConflicts(ids);}
}
