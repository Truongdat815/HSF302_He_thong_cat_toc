package com.BarbershopAppointmentBooking.mvc.config;

import com.BarbershopAppointmentBooking.mvc.security.AuthenticatedAccountFilter;
import com.BarbershopAppointmentBooking.mvc.security.RoleRedirectSuccessHandler;
import com.BarbershopAppointmentBooking.mvc.security.Roles;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.csrf.MissingCsrfTokenException;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AnyRequestMatcher;

/**
 * Phân quyền chung (BR14). Thứ tự luật có ý nghĩa: luật đầu tiên khớp sẽ được dùng.
 * Trang mới của thành viên khác mà cần công khai phải thêm vào nhóm permitAll ở đây.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            // Tạo token CSRF ngay đầu request (không trì hoãn). Nếu để Thymeleaf tạo giữa lúc render trang dài,
            // response đã gửi một phần nên không tạo được session: "Cannot create a session after the response has been committed".
            .csrf(csrf -> csrf.csrfTokenRequestHandler(eagerCsrfTokenHandler()))
            .authorizeHttpRequests(auth -> auth
                // Hạ tầng và trang xác thực
                .requestMatchers("/error", "/login", "/register", "/auth/login", "/auth/register",
                        "/forgot-password", "/reset-password",
                        "/favicon.svg", "/css/**", "/js/**", "/img/**").permitAll()
                // Trang khám phá công khai của TV2
                .requestMatchers(HttpMethod.GET, "/customer", "/customer/", "/customer/home", "/customer/home.html",
                        "/customer/services", "/customer/services.html",
                        "/customer/barbers", "/customer/barbers.html").permitAll()
                // Trang công khai của TV5: hồ sơ thợ, bài viết, giờ trống của thợ
                .requestMatchers(HttpMethod.GET, "/customer/barbers/**", "/customer/barber-profile",
                        "/customer/barber-profile.html", "/customer/articles", "/customer/articles.html",
                        "/customer/articles/**", "/api/barbers/*/available-slots").permitAll()
                // Công khai theo yêu cầu của TV3
                .requestMatchers("/api/schedule/catalog", "/api/schedule/availability",
                        "/customer/booking-step3-time", "/customer/booking-step3-time.html").permitAll()
                // Đặt lịch: xem và chọn tự do, đăng nhập khi xác nhận
                .requestMatchers(HttpMethod.GET, "/", "/booking", "/booking/step2", "/booking/step3",
                        "/api/booking/slots", "/api/booking/quote").permitAll()
                .requestMatchers(HttpMethod.POST, "/booking/step1", "/booking/step2", "/booking/step3", "/booking/save-draft").permitAll()
                .requestMatchers("/booking/step4", "/booking/confirm", "/booking/confirm-multi-stage",
                        "/my-appointments", "/my-appointments/**",
                        "/customer/dashboard", "/customer/dashboard.html",
                        "/customer/profile", "/customer/profile.html",
                        "/reviews", "/reviews/**").hasRole(Roles.CUSTOMER)
                .requestMatchers("/booking/success/**", "/api/booking/reassignment-slots").hasAnyRole(Roles.CUSTOMER, Roles.ADMIN)
                // Quản trị
                .requestMatchers("/admin/**", "/api/admin/**", "/api/schedule/admin/**",
                        "/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").hasRole(Roles.ADMIN)
                // Cổng thợ
                .requestMatchers("/barber/**", "/api/barber/**", "/api/schedule/barber/**").hasRole(Roles.BARBER)
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("phoneNumber")
                .passwordParameter("password")
                .successHandler(new RoleRedirectSuccessHandler())
                .failureUrl("/login?error")
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .permitAll())
            // API trả 401 thay vì chuyển hướng sang trang đăng nhập; trang HTML chuyển về /login.
            .exceptionHandling(ex -> {
                AccessDeniedHandlerImpl defaultDenied = new AccessDeniedHandlerImpl();
                ex.defaultAuthenticationEntryPointFor(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
                        PathPatternRequestMatcher.withDefaults().matcher("/api/**"))
                  .defaultAuthenticationEntryPointFor(new LoginUrlAuthenticationEntryPoint("/login"),
                        AnyRequestMatcher.INSTANCE)
                  .accessDeniedHandler((request, response, accessDeniedException) -> {
                      if (accessDeniedException instanceof MissingCsrfTokenException) {
                          String path = request.getServletPath();
                          if ("/logout".equals(path)) {
                              response.sendRedirect(request.getContextPath() + "/login?logout");
                              return;
                          }
                          if ("/login".equals(path)) {
                              response.sendRedirect(request.getContextPath() + "/login");
                              return;
                          }
                      }
                      defaultDenied.handle(request, response, accessDeniedException);
                  });
            })
            .addFilterAfter(new AuthenticatedAccountFilter(), AnonymousAuthenticationFilter.class);
        return http.build();
    }

    private static XorCsrfTokenRequestAttributeHandler eagerCsrfTokenHandler() {
        XorCsrfTokenRequestAttributeHandler handler = new XorCsrfTokenRequestAttributeHandler();
        // null: nạp token ở mọi request; token vẫn có trong request attribute "_csrf" cho Thymeleaf và meta tag.
        handler.setCsrfRequestAttributeName(null);
        return handler;
    }
}
