package com.example.sitetoday.account.presentation;

import com.example.sitetoday.account.application.MemberRegistrationService;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("integration")
@Tag("mvc")
@DisplayName("이메일 가입 MVC")
class AccountMvcTests {
    @ParameterizedTest(name = "[{index}] 요청 본문 {0}")
    @ValueSource(strings = {"{}", """
            {"email":"wrong","password":"valid-password","role":"WORKER"}
            """})
    @DisplayName("필수값 누락과 잘못된 필드를 거절한다")
    void rejectsInvalidRequestBody(String body) throws Exception {
        // given
        MemberRegistrationService service = mock(MemberRegistrationService.class);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new AccountController(service)).build();
        UUID member = UUID.randomUUID();

        // when
        ResultActions response = mvc.perform(post("/api/members")
                        .principal(member::toString)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body));

        // then
        response.andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}
