package com.BarbershopAppointmentBooking.mvc.config;

import com.BarbershopAppointmentBooking.mvc.security.AuthenticatedAccountFilter;
import com.BarbershopAppointmentBooking.mvc.security.RoleRedirectSuccessHandler;
import com.BarbershopAppointmentBooking.mvc.security.Roles;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.csrf.MissingCsrfTokenException;
import org.springframework.security.web.csrf.XorCsrfTokenRequestAttributeHandler;
import org.springframework.security.web.session.HttpSessionEventPublisher;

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

    /** Theo dõi session đang đăng nhập để có thể buộc đăng xuất ngay khi Admin khóa tài khoản. */
    @Bean
    public SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    /** Báo cho SessionRegistry khi session hết hạn hoặc bị hủy, tránh giữ session cũ trong bộ nhớ. */
    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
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
                        "/customer/articles/**", "/").permitAll()
                .requestMatchers("/booking/success/**", "/booking/fragments/reassignment-slots", "/booking/fragments/slots")
                    .hasAnyRole(Roles.CUSTOMER, Roles.ADMIN)
                .requestMatchers("/booking", "/booking/**",
                        "/customer/booking-step3-time", "/customer/booking-step3-time.html",
                        "/my-appointments", "/my-appointments/**",
                        "/customer/dashboard", "/customer/dashboard.html",
                        "/customer/profile", "/customer/profile.html",
                        "/reviews", "/reviews/**").hasRole(Roles.CUSTOMER)
                .requestMatchers("/admin/**", "/swagger-ui/**", "/swagger-ui.html",
                        "/v3/api-docs", "/v3/api-docs/**", "/v3/api-docs.yaml").hasRole(Roles.ADMIN)
                .requestMatchers("/barber/**").hasRole(Roles.BARBER)
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .usernameParameter("phoneNumber")
                .passwordParameter("password")
                .successHandler(new RoleRedirectSuccessHandler())
                .failureUrl("/login?error")
                .permitAll())
            // Không giới hạn số thiết bị; session bị đánh dấu hết hạn (tài khoản vừa bị khóa) sẽ bị đăng xuất ở request kế tiếp.
            .sessionManagement(session -> session
                .maximumSessions(-1)
                .sessionRegistry(sessionRegistry())
                .expiredUrl("/login?locked"))
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .permitAll())
            .exceptionHandling(ex -> {
                AccessDeniedHandlerImpl defaultDenied = new AccessDeniedHandlerImpl();
                ex.authenticationEntryPoint(new LoginUrlAuthenticationEntryPoint("/login"))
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
