package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.controller.BarberPortalController;
import com.BarbershopAppointmentBooking.mvc.controller.BarberPortalPageController;
import com.BarbershopAppointmentBooking.mvc.dto.*;
import com.BarbershopAppointmentBooking.mvc.dto.request.BarberPortalRequests;
import com.BarbershopAppointmentBooking.mvc.entity.*;
import com.BarbershopAppointmentBooking.mvc.exception.ScheduleException;
import com.BarbershopAppointmentBooking.mvc.exception.ScheduleExceptionHandler;
import jakarta.persistence.EntityManager;
import java.io.IOException;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.thymeleaf.spring6.view.ThymeleafViewResolver;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties="spring.datasource.url=jdbc:h2:mem:barber-portal-tests;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;INIT=CREATE SCHEMA IF NOT EXISTS barbershop")
@ActiveProfiles("test") @AutoConfigureMockMvc @Transactional
@Import(ScheduleIntegrationTest.TimeConfig.class)
class BarberPortalIntegrationTest {
    @Autowired EntityManager em;

    @Autowired ScheduleService schedules;
    @Autowired BarberPortalService portal;
    @Autowired BookingService bookings;
    @Autowired Clock clock;
    @Autowired MockMvc mvc;
    @Autowired ThymeleafViewResolver views;
    @MockitoBean CloudinaryImageService images;
    ScheduleIntegrationTest fixture;

    @BeforeEach void setup() throws IOException {
        fixture=new ScheduleIntegrationTest();fixture.em = em;fixture.scheduleService=schedules;fixture.clock=clock;fixture.setup();
        when(images.uploadImage(any())).thenReturn("https://res.cloudinary.com/test/image/upload/example.jpg");
    }
    MockMultipartFile image() {
        return new MockMultipartFile("image","hair.jpg","image/jpeg",new byte[]{(byte)255,(byte)216,(byte)255,1,2,3});
    }
    BarberPortalRequests.PortfolioMetadata metadata(String title) {return new BarberPortalRequests.PortfolioMetadata(title,"Caption");}
    BarberPortfolioDto photo(String title) {return portal.addPortfolio(fixture.barber.getId(),new BarberPortalRequests.PortfolioUpload(metadata(title),image()));}
    Barber anotherBarber() {
        var b=fixture.stamped(new Barber());b.setAccount(fixture.account("Other barber"));b.setBranch(fixture.branch);b.setStatus("ACTIVE");return persist(b);
    }
    @Test void profileUpdatesOnlyAllowedFieldsAndRejectsUnsafeInstagram() {
        Long id=fixture.barber.getId(), branchId=fixture.branch.getId();
        var result=portal.updateProfile(id,new BarberPortalRequests.Profile(" My work ","https://www.instagram.com/mywork"));
        assertEquals("My work",result.bio());assertEquals(branchId,fixture.barber.getBranch().getId());
        assertEquals("Barber",fixture.barber.getAccount().getFullName());assertEquals("ACTIVE",fixture.barber.getStatus());
        assertThrows(ScheduleException.class,()->portal.updateProfile(id,new BarberPortalRequests.Profile("changed","javascript:alert(1)")));
        assertEquals("My work",em.find(Barber.class, id).getBio());
    }
    @Test void avatarAndPortfolioPersistUploadedUrlsThroughDtos() throws IOException {
        Long id=fixture.barber.getId();var result=portal.uploadAvatar(id,new BarberPortalRequests.ImageUpload(image()));
        assertEquals("https://res.cloudinary.com/test/image/upload/example.jpg",result.avatarUrl());
        var item=photo("Fade");assertNotNull(item.getId());assertEquals("DRAFT",item.getStatus());
        assertEquals(id,item.getBarberId());assertEquals(0,item.getSortOrder());
        var edited=portal.updatePortfolio(id,item.getId(),metadata("New title"));assertEquals("New title",edited.getTitle());
        verify(images,times(2)).uploadImage(any());
    }
    @Test void portfolioOrderingRequiresExactOwnedListAndRemovalIsScoped() {
        var first=photo("First");var second=photo("Second");Long id=fixture.barber.getId();
        var reordered=portal.reorderPortfolio(id,new BarberPortalRequests.PortfolioOrder(List.of(second.getId(),first.getId())));
        assertEquals(List.of(second.getId(),first.getId()),reordered.stream().map(BarberPortfolioDto::getId).toList());
        assertEquals(List.of(0,1),reordered.stream().map(BarberPortfolioDto::getSortOrder).toList());
        assertThrows(ScheduleException.class,()->portal.reorderPortfolio(id,new BarberPortalRequests.PortfolioOrder(List.of(first.getId(),first.getId()))));
        assertThrows(ScheduleException.class,()->portal.reorderPortfolio(id,new BarberPortalRequests.PortfolioOrder(List.of(first.getId()))));
        var stranger=anotherBarber();
        assertThrows(ScheduleException.class,()->portal.updatePortfolio(stranger.getId(),first.getId(),metadata("Hijack")));
        assertThrows(ScheduleException.class,()->portal.removePortfolio(stranger.getId(),first.getId()));
        assertEquals("First",em.find(BarberPortfolio.class, first.getId()).getTitle());
        portal.removePortfolio(id,second.getId());assertEquals(List.of(first.getId()),portal.getPortfolio(id).stream().map(BarberPortfolioDto::getId).toList());
    }
    @Test void invalidImagesAreRejectedBeforeCloudinaryAndFailureKeepsOldAvatar() throws IOException {
        Long id=fixture.barber.getId();fixture.barber.setAvatarUrl("https://example.com/old.jpg");
        var fake=new MockMultipartFile("image","fake.png","image/png","not an image".getBytes());
        var large=new MockMultipartFile("image","large.jpg","image/jpeg",new byte[5*1024*1024+1]);
        assertThrows(ScheduleException.class,()->portal.uploadAvatar(id,new BarberPortalRequests.ImageUpload(fake)));
        assertThrows(ScheduleException.class,()->portal.uploadAvatar(id,new BarberPortalRequests.ImageUpload(large)));
        verifyNoInteractions(images);
        when(images.uploadImage(any())).thenThrow(new IOException("provider unavailable"));
        assertThrows(ScheduleException.class,()->portal.uploadAvatar(id,new BarberPortalRequests.ImageUpload(image())));
        assertEquals("https://example.com/old.jpg",em.find(Barber.class, id).getAvatarUrl());
        assertThrows(ScheduleException.class,()->photo("Failure"));assertTrue(portal.getPortfolio(id).isEmpty());
    }
    @Test void dashboardUsesOwnAssignmentsAndBranchLocalDayAndDetailsEnforceOwnership() {
        fixture.roster(fixture.date,"09:00","17:00",false);
        var own=fixture.detail("10:00","11:00");schedules.reserveBooking(own.getId());
        var stranger=anotherBarber();var other=fixture.detail("14:00","15:00");other.setBarber(stranger);em.flush();
        var dashboard=portal.getDashboard(fixture.barber.getId(),fixture.date);
        assertEquals("Asia/Ho_Chi_Minh",dashboard.timezone());assertEquals(1,dashboard.total());assertEquals(1,dashboard.pending());
        assertEquals(own.getId(),dashboard.tasks().getFirst().id());
        assertTrue(portal.getDashboard(fixture.barber.getId(),fixture.date.minusDays(1)).tasks().isEmpty());
        assertThrows(ScheduleException.class,()->portal.getTask(fixture.barber.getId(),other.getId()));
        assertEquals("Customer",portal.getTask(fixture.barber.getId(),own.getId()).customerName());
    }
    @Test void newRoutesRequireBarberLogin() throws Exception {
        // TV1 đã ghép Spring Security: trang chuyển về /login, API trả 401, role khác trả 403.
        for(String path:List.of("/barber/dashboard","/barber/profile","/barber/appointments/1"))
            mvc.perform(get(path)).andExpect(status().is3xxRedirection())
                    .andExpect(header().string("Location",org.hamcrest.Matchers.containsString("/login")));
        for(String path:List.of("/api/barber/profile","/api/barber/dashboard","/api/barber/portfolio"))
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
        // Request attribute do client tự đặt không vượt qua được xác thực.
        mvc.perform(put("/api/barber/profile").with(csrf()).requestAttr("authenticatedAccountId",fixture.barber.getId())
                .contentType("application/json").content("{}")) .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/barber/profile").with(user("customer").roles("CUSTOMER"))).andExpect(status().isForbidden());
    }
    @Test void portalTemplatesRenderRealDataWithoutManualConfirmationControls() throws Exception {
        fixture.roster(fixture.date,"09:00","17:00",false);var task=fixture.detail("10:00","11:00");schedules.reserveBooking(task.getId());photo("Test portfolio");
        task.setStatus("CONFIRMED");em.flush();
        // Exercise rendering directly, without introducing any authentication bypass in the application.
        org.springframework.web.servlet.ViewResolver resolver=(name,locale)->views.resolveViewName(name,locale);
        var pages=MockMvcBuilders.standaloneSetup(new BarberPortalPageController(portal,clock,bookings)).setViewResolvers(resolver).build();
        pages.perform(get("/barber/dashboard").param("date",fixture.date.toString()).requestAttr("authenticatedAccountId",fixture.barber.getId()))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Customer")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("10:00")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("action=\"/logout\"")));
        pages.perform(get("/barber/appointments/"+task.getId()).requestAttr("authenticatedAccountId",fixture.barber.getId()))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Haircut")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Chưa đến giờ bắt đầu phục vụ.")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("disabled=\"disabled\">Bắt đầu phục vụ")));
        pages.perform(get("/barber/profile").requestAttr("authenticatedAccountId",fixture.barber.getId()))
                .andExpect(status().isOk()).andExpect(content().string(org.hamcrest.Matchers.containsString("Test portfolio")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("demo-mock.js"))));
        pages.perform(get("/shop/barber/profile").contextPath("/shop").requestAttr("authenticatedAccountId",fixture.barber.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("src=\"/shop/img/logo-4m1w.svg\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("data-api=\"/shop/api/barber\"")));
    }
    @Test void multipartEndpointUsesServerAccountInsteadOfClientBarberId() throws Exception {
        var api=MockMvcBuilders.standaloneSetup(new BarberPortalController(portal)).setControllerAdvice(new ScheduleExceptionHandler()).build();
        var meta=new MockMultipartFile("metadata","","application/json","{\"title\":\"Photo\",\"caption\":\"Cut\"}".getBytes());
        api.perform(multipart("/api/barber/portfolio").file(image()).file(meta)
                .param("barberId",anotherBarber().getId().toString()).requestAttr("authenticatedAccountId",fixture.barber.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.barberId").value(fixture.barber.getId()));
    }
    private <T> T persist(T entity) {
        em.persist(entity);
        return entity;
    }
}
