package com.statistiloto.server.controller;

import com.statistiloto.server.repository.SavedNumbersRepository;
import com.statistiloto.server.security.SecurityConfig;
import com.statistiloto.server.service.SavedNumbersService;
import com.statistiloto.server.service.UserProfileService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Saved numbers must be 1-37 and the strong number 1-7. */
@WebMvcTest(UserNumbersController.class)
@Import({SecurityConfig.class, SavedNumbersService.class})
@TestPropertySource(properties = {
    "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost/auth/realms/statistiloto/protocol/openid-connect/certs",
    "spring.security.oauth2.resourceserver.jwt.audiences=statistiloto-ui"
})
class SaveNumbersRangeTest {

    @Autowired
    MockMvc mockMvc;

    @MockBean
    SavedNumbersRepository repository;

    @MockBean
    UserProfileService userProfileService;

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "[1,2,99]   | []  | numbers[2]",
        "[38,2,3]   | []  | numbers[0]",
        "[0,2,3]    | []  | numbers[0]",
        "[-1,2,3]   | []  | numbers[0]",
        "[1,null,3] | []  | numbers[1]",
        "[1,2,3]    | [8] | willBe[0]",
        "[1,2,3]    | [0] | willBe[0]",
        "[1,2,2]    | []  | duplicates",
    })
    void rejects_with_a_clear_400_and_saves_nothing(String numbers, String willBe, String inMessage) throws Exception {
        save(numbers, willBe)
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message", containsString(inMessage)));
        verify(repository, never()).save(any());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "[1,37] | [1]",
        "[1,37] | [7]",
        "[1,37] | []",
        "[1,37] | null",
    })
    void saves_the_edges_of_the_range(String numbers, String willBe) throws Exception {
        when(repository.save(any())).thenAnswer(i -> i.getArgument(0));
        save(numbers, willBe).andExpect(status().isOk());
    }

    private ResultActions save(String numbers, String willBe) throws Exception {
        return mockMvc.perform(post("/api/user/numbers").with(jwt().jwt(j -> j.subject("user-1")))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"category\":\"lucky\",\"numbers\":" + numbers + ",\"willBe\":" + willBe + "}"));
    }
}
