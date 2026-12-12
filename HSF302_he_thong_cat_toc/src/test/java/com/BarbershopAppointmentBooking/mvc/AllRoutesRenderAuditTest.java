package com.BarbershopAppointmentBooking.mvc;

import com.BarbershopAppointmentBooking.mvc.entity.Account;
import com.BarbershopAppointmentBooking.mvc.repository.AccountRepository;
import com.BarbershopAppointmentBooking.mvc.security.AccountPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:crawl-audit;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS barbershop")
@Import(LocalDemoDataConfig.class)
@ActiveProfiles("test")
@AutoConfigureMockMvc
class AllRoutesRenderAuditTest {

    @Autowired private MockMvc mvc;
    @Autowired private AccountRepository accounts;

    private static final Pattern HREF_PATTERN = Pattern.compile("href=\"([^\"]+)\"");

    private UsernamePasswordAuthenticationToken authOf(String phone, String role) {
        Account acc = accounts.findAll().stream()
                .filter(a -> phone.equals(a.getPhone()))
                .findFirst().orElseThrow();
        AccountPrincipal ud = new AccountPrincipal(acc.getId(), acc.getPhone(), acc.getPasswordHash(), acc.getFullName(), role, true);
        return new UsernamePasswordAuthenticationToken(ud, null, ud.getAuthorities());
    }

    @Test
    void crawlAllRenderedLinksPerRole() throws Exception {
        List<String> issues = new ArrayList<>();
        crawl("GUEST", null, List.of("/", "/login", "/register", "/forgot-password", "/customer/services", "/customer/barbers", "/customer/articles", "/booking"), issues);
        crawl("CUSTOMER", authOf("0912345601", "CUSTOMER"), List.of("/", "/customer/dashboard", "/customer/profile", "/my-appointments", "/customer/services", "/customer/barbers", "/customer/articles", "/booking"), issues);
        crawl("BARBER", authOf("0901112201", "BARBER"), List.of("/barber/dashboard", "/barber/schedule", "/barber/calendar", "/barber/profile"), issues);
        crawl("ADMIN", authOf("0900000001", "ADMIN"), List.of("/admin/dashboard", "/admin/appointments", "/admin/payments", "/admin/schedules", "/admin/barbers", "/admin/services", "/admin/service-categories", "/admin/catalog-settings", "/admin/customers", "/admin/reviews", "/admin/badges", "/admin/articles", "/admin/reports", "/admin/notifications"), issues);

        System.out.println("=== CRAWL ISSUES: " + issues.size() + " ===");
        issues.forEach(System.out::println);
        org.assertj.core.api.Assertions.assertThat(issues).isEmpty();
    }

    private void crawl(String role, UsernamePasswordAuthenticationToken auth, List<String> seeds, List<String> issues) throws Exception {
        Set<String> visited = new HashSet<>();
        Queue<String[]> queue = new ArrayDeque<>();
        for (String s : seeds) {
            if (visited.add(s)) queue.add(new String[]{s, "SEED"});
        }
        int limit = 120;
        while (!queue.isEmpty() && visited.size() <= limit) {
            String[] item = queue.poll();
            String url = item[0];
            String from = item[1];
            try {
                var req = get(url);
                if (auth != null) req = req.with(authentication(auth));
                MvcResult res = mvc.perform(req).andReturn();
                int status = res.getResponse().getStatus();
                Exception ex = res.getResolvedException();
                if (status >= 400 || ex != null) {
                    issues.add("[" + role + "] " + status + " " + url + " (linked from " + from + ")"
                            + (ex != null ? " -> " + ex.getClass().getSimpleName() + ": " + ex.getMessage() : ""));
                    continue;
                }
                if (status == 200) {
                    String ct = res.getResponse().getContentType();
                    if (ct == null || !ct.contains("text/html")) continue;
                    String html = res.getResponse().getContentAsString();
                    Matcher m = HREF_PATTERN.matcher(html);
                    while (m.find()) {
                        String href = m.group(1).replace("&amp;", "&").trim();
                        if (href.isEmpty() || href.startsWith("#") || href.startsWith("http") || href.startsWith("mailto:") || href.startsWith("tel:") || href.startsWith("javascript:")) continue;
                        if (href.startsWith("/css/") || href.startsWith("/js/") || href.startsWith("/img/") || href.startsWith("/favicon") || href.startsWith("/uploads/")) continue;
                        if (href.startsWith("/logout")) continue;
                        // strip fragment
                        int hash = href.indexOf('#');
                        if (hash >= 0) href = href.substring(0, hash);
                        if (href.isEmpty()) continue;
                        if (!href.startsWith("/")) {
                            issues.add("[" + role + "] RELATIVE-HREF " + href + " (on " + url + ")");
                            continue;
                        }
                        if (visited.add(href)) {
                            queue.add(new String[]{href, url});
                        }
                    }
                }
            } catch (Exception e) {
                Throwable root = e;
                while (root.getCause() != null) root = root.getCause();
                issues.add("[" + role + "] CRASH " + url + " (linked from " + from + ") -> " + root.getClass().getSimpleName() + ": " + root.getMessage());
            }
        }
    }
}
