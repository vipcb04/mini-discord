package com.collab.workspace.api;

import com.collab.workspace.application.EmailAlreadyRegisteredException;
import com.collab.workspace.application.GetProfileUseCase;
import com.collab.workspace.application.InvalidCredentialsException;
import com.collab.workspace.application.InvalidTokenException;
import com.collab.workspace.application.LoginUseCase;
import com.collab.workspace.application.RegisterUseCase;
import com.collab.workspace.application.UpdateProfileUseCase;
import com.collab.workspace.application.port.TokenIssuerPort;
import com.collab.workspace.domain.user.User;
import com.collab.workspace.infrastructure.security.JwtSecurityFilter;
import com.collab.workspace.infrastructure.security.SecurityConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({AuthController.class, UserController.class})
@Import({SecurityConfig.class, JwtSecurityFilter.class, ApiExceptionHandler.class})
class AuthControllerWebMvcTest {
    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RegisterUseCase registerUseCase;

    @MockBean
    private LoginUseCase loginUseCase;

    @MockBean
    private GetProfileUseCase getProfileUseCase;

    @MockBean
    private UpdateProfileUseCase updateProfileUseCase;

    @MockBean
    private TokenIssuerPort tokenIssuer;

    @Test
    @DisplayName("Đăng ký email trùng trả ProblemDetail 409")
    void duplicateEmailReturnsConflictProblem() throws Exception {
        when(registerUseCase.execute(any(), any(), any(), any()))
                .thenThrow(new EmailAlreadyRegisteredException());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "user@example.com",
                                  "password": "secure-password",
                                  "displayName": "User"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Conflict"));
    }

    @Test
    @DisplayName("Đăng nhập sai mật khẩu trả ProblemDetail 401")
    void incorrectPasswordReturnsUnauthorizedProblem() throws Exception {
        when(loginUseCase.execute(any(), any())).thenThrow(new InvalidCredentialsException());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "user@example.com",
                                  "password": "wrong-password"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    @DisplayName("Bearer token hợp lệ xác thực endpoint profile")
    void validTokenAuthenticatesProfileRequest() throws Exception {
        when(tokenIssuer.verifyAndGetUserId("valid-token")).thenReturn(42L);
        when(getProfileUseCase.execute(42L))
                .thenReturn(new User(42L, "user@example.com", "hash", "User", null));

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer valid-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(42))
                .andExpect(jsonPath("$.email").value("user@example.com"));
    }

    @Test
    @DisplayName("Token hết hạn từ chối endpoint profile")
    void expiredTokenIsRejected() throws Exception {
        when(tokenIssuer.verifyAndGetUserId("expired-token")).thenThrow(new InvalidTokenException());

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer expired-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("WebSocket handshake chấp nhận token query parameter")
    void websocketHandshakeAcceptsQueryToken() throws Exception {
        when(tokenIssuer.verifyAndGetUserId("valid-token")).thenReturn(42L);

        mockMvc.perform(get("/ws/probe").param("token", "valid-token"))
                .andExpect(status().isNotFound());
    }
}
