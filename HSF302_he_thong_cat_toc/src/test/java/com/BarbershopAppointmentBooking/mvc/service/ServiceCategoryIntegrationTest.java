package com.BarbershopAppointmentBooking.mvc.service;

import com.BarbershopAppointmentBooking.mvc.repository.ServiceCategoryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = "ADMIN") // TV1: các trang /admin/** cần đăng nhập ADMIN
@ActiveProfiles("test")
@Transactional
class ServiceCategoryIntegrationTest {

    private static final String URL = "/admin/service-categories";

    @Autowired MockMvc mvc;
    @Autowired ServiceCategoryRepository categories;

    @Test
    void createsEditsAndDeactivatesCategoryThroughAdminForms() throws Exception {
        mvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Thêm danh mục")));
        mvc.perform(post(URL).with(csrf()).param("name", "  Danh mục kiểm thử  "))
                .andExpect(redirectedUrl(URL));

        var category = categories.findAll().stream()
                .filter(item -> "Danh mục kiểm thử".equals(item.getName()))
                .findFirst().orElseThrow();
        Long id = category.getId();
        assertThat(category.getStatus()).isEqualTo("ACTIVE");

        mvc.perform(get(URL + "/{id}/edit", id))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(URL + "/" + id + "/edit")));
        mvc.perform(post(URL + "/{id}/edit", id).with(csrf()).param("name", "Tên mới"))
                .andExpect(redirectedUrl(URL));
        mvc.perform(post(URL + "/{id}/deactivate", id).with(csrf()))
                .andExpect(redirectedUrl(URL));

        var saved = categories.findById(id).orElseThrow();
        assertThat(saved.getName()).isEqualTo("Tên mới");
        assertThat(saved.getStatus()).isEqualTo("INACTIVE");

        mvc.perform(post(URL + "/{id}/activate", id).with(csrf()))
                .andExpect(redirectedUrl(URL));
        assertThat(categories.findById(id).orElseThrow().getStatus()).isEqualTo("ACTIVE");
    }

    @Test
    void keepsFormOpenForBlankName() throws Exception {
        mvc.perform(post(URL).with(csrf()).param("name", "   "))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Vui lòng nhập tên danh mục.")));
    }
}
