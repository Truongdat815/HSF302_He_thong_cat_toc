package com.BarbershopAppointmentBooking.mvc.controller;

import com.BarbershopAppointmentBooking.mvc.service.BarberPortalService;
import com.BarbershopAppointmentBooking.mvc.service.ScheduleService;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class SchedulePageController {
    private final BarberPortalService portal;
    private final ScheduleService schedules;
    public record Filter(Long branchId, Long barberId, LocalDate from, LocalDate to, String tab) {}

    @GetMapping("/admin/schedules")
    public String admin(Model model,HttpServletRequest request, Filter filter) { return page("ADMIN",model,request,filter); }
    @GetMapping({"/barber/schedule", "/barber/calendar"})
    public String barber(Model model,HttpServletRequest request, Filter filter) { return page("BARBER",model,request,filter); }
    @GetMapping("/customer/booking-step3-time")
    public String customer() { return "redirect:/booking/step3"; }
    private String page(String mode,Model model,HttpServletRequest request, Filter filter) {
        model.addAttribute("mode",mode); model.addAttribute("accountId",request.getAttribute("authenticatedAccountId"));
        model.addAttribute("schedulePage",true);
        boolean admin = "ADMIN".equals(mode);
        Long account = (Long) request.getAttribute("authenticatedAccountId");
        var catalog = schedules.getCatalog();
        var branches = admin ? schedules.getBranches() : catalog.branches();
        var branch = branches.stream().filter(b -> b.getId().equals(filter.branchId())).findFirst()
                .orElse(branches.isEmpty() ? null : branches.getFirst());
        Long branchId = branch == null ? null : branch.getId();
        var people = catalog.barbers().stream().filter(b -> b.branchId().equals(branchId)).toList();
        Long barberId = account;
        String zone;
        if (admin) {
            barberId = people.stream().map(b -> b.id()).filter(id -> id.equals(filter.barberId())).findFirst()
                    .orElse(people.isEmpty() ? null : people.getFirst().id());
            zone = branch == null ? "Asia/Ho_Chi_Minh" : branch.getTimezone();
        } else {
            var profile = portal.getProfile(account);
            model.addAttribute("profile", profile);
            zone = profile.timezone();
        }
        LocalDate from = filter.from() == null ? catalog.now().atZoneSameInstant(ZoneId.of(zone)).toLocalDate() : filter.from();
        LocalDate to = filter.to() == null ? from.plusDays(7) : filter.to();
        model.addAttribute("selection", new Filter(branchId, barberId, from, to, filter.tab()));
        model.addAttribute("scheduleBranches", admin ? branches : List.of());
        model.addAttribute("schedulePeople", admin ? catalog.barbers() : List.of());
        model.addAttribute("scheduleNow", catalog.now().toString());
        model.addAttribute("calendar", barberId == null ? List.of() : schedules.getCalendar(barberId, from, to));
        model.addAttribute("leaves", schedules.getLeaves(admin ? null : account));
        if (admin && branchId != null) {
            model.addAttribute("daily", schedules.getDailyRosters(branchId, from, to));
            model.addAttribute("weekly", schedules.getWeeklyHours(branchId));
            model.addAttribute("hours", schedules.getHours(branchId, from, to));
            model.addAttribute("templates", barberId == null ? List.of() : schedules.getTemplates(barberId));
        }
        return admin ? "admin/schedules" : "schedule/workspace";
    }
}
