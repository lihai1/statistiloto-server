package com.statistiloto.server.controller;

import com.statistiloto.server.repository.SavedNumbersRepository;
import com.statistiloto.server.security.SecurityConfig;
import com.statistiloto.server.service.SavedNumbersService;
import com.statistiloto.server.service.UserProfileService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The server owns the saved-number categories: it lists them and accepts no others. */
@WebMvcTest(UserNumbersController.class)
@Import({SecurityConfig.class, SavedNumbersService.class})
@TestPropertySource(properties = {
    "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost/auth/realms/statistiloto/protocol/openid-connect/certs",
    "spring.security.oauth2.resourceserver.jwt.audiences=statistiloto-ui"
})
class NumberCategoriesTest {

    @Autowired
    MockMvc mockMvc;

    @MockBean
    SavedNumbersRepository repository;

    @MockBean
    UserProfileService userProfileService;

    @Test
    void lists_categories_in_display_order_with_labels() throws Exception {
        mockMvc.perform(get("/api/user/numbers/categories").with(jwt()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[*].key", contains("user-generated", "group-calculated", "lucky")))
            .andExpect(jsonPath("$[2].labels.he").value("מספרי המזל שלי"))
            .andExpect(jsonPath("$[2].labels.en").value("Lucky Numbers"));
    }

    @Test
    void categories_require_a_login() throws Exception {
        mockMvc.perform(get("/api/user/numbers/categories")).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @ValueSource(strings = {"default", "favorites", "LUCKY", ""})
    void rejects_an_unknown_category_without_saving(String category) throws Exception {
        mockMvc.perform(save(category))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message", containsString("Unknown category")));
        verify(repository, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"user-generated", "group-calculated", "lucky"})
    void saves_every_listed_category(String category) throws Exception {
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        mockMvc.perform(save(category))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.category").value(category));
    }

    private static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder save(String category) {
        return post("/api/user/numbers").with(jwt().jwt(j -> j.subject("user-1")))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"category\":\"" + category + "\",\"numbers\":[1,2,3]}");
    }
}
