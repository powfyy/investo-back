package com.github.powfyy.investo.auth.api.rest;

import com.github.powfyy.investo.auth.internal.config.SecurityConfig;
import com.github.powfyy.investo.auth.internal.service.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import(SecurityConfig.class)
@ExtendWith(OutputCaptureExtension.class)
public class AuthControllerTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AuthService auth;

    @MockitoBean
    private JwtDecoder decoder;

    @Test
    public void rejectsShortPasswordWithoutLoggingIt(CapturedOutput output) throws Exception {
        var result = mvc.perform(post("/auth/register").contentType(APPLICATION_JSON)
                .content("""
                    {"email":"user@example.org","password":"shortSecret"}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail", containsString("password")))
            .andReturn();
        assertFalse(output.getAll().contains("shortSecret"));
        assertFalse(result.getResponse().getContentAsString().contains("shortSecret"));
    }

    @Test
    public void preservesServiceStatus() throws Exception {
        when(auth.refresh("expired")).thenThrow(new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        mvc.perform(post("/auth/refresh").contentType(APPLICATION_JSON).content("{\"refreshToken\":\"expired\"}"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    public void hidesInternalErrorDetails() throws Exception {
        when(auth.refresh("valid")).thenThrow(new IllegalStateException("internal details"));
        mvc.perform(post("/auth/refresh").contentType(APPLICATION_JSON).content("{\"refreshToken\":\"valid\"}"))
            .andExpect(status().isInternalServerError())
            .andExpect(jsonPath("$.detail").value("Внутренняя ошибка сервера"));
    }
}
