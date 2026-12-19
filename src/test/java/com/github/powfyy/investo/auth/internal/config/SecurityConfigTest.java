package com.github.powfyy.investo.auth.internal.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SecurityConfigTest.TestController.class)
@Import({SecurityConfig.class, SecurityConfigTest.TestController.class})
public class SecurityConfigTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private JwtDecoder decoder;

    @Test
    public void rejectsMissingOrInvalidToken() throws Exception {
        when(decoder.decode("invalid")).thenThrow(new BadJwtException("Invalid JWT"));

        mvc.perform(post("/test")).andExpect(status().isUnauthorized());
        mvc.perform(post("/test").header("Authorization", "Bearer invalid"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    public void acceptsBearerTokenWithoutCreatingSession() throws Exception {
        when(decoder.decode("valid")).thenReturn(Jwt.withTokenValue("valid")
            .header("alg", "RS256").subject("user").build());

        var result = mvc.perform(post("/test").header("Authorization", "Bearer valid"))
            .andExpect(status().isOk()).andReturn();
        assertNull(result.getRequest().getSession(false));
    }

    @RestController
    public static class TestController {
        @PostMapping("/test")
        public void test() {
        }
    }
}
