package com.shopstack.identity.internal.web;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopstack.identity.internal.application.login.LoginUserQueryHandler;
import com.shopstack.identity.internal.application.register.RegisterUserCommandHandler;
import com.shopstack.identity.internal.web.login.LoginUserController;
import com.shopstack.identity.internal.web.register.RegisterUserController;
import com.shopstack.shared.error.GlobalExceptionHandler;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({ RegisterUserController.class, LoginUserController.class })
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
@DisplayName("Auth Controller Web Mvc")
class AuthControllerWebMvcTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private RegisterUserCommandHandler registerUser;

	@MockitoBean
	private LoginUserQueryHandler loginUser;

	@ParameterizedTest(name = "register rejects invalid payload: {0}")
	@MethodSource("invalidRegisterPayloads")
	void register_invalidPayload_returns400ProblemDetail(String description, String invalidJson) throws Exception {
		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(invalidJson))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("validation-failed"));
	}

	@ParameterizedTest(name = "login rejects invalid payload: {0}")
	@MethodSource("invalidLoginPayloads")
	void login_invalidPayload_returns400ProblemDetail(String description, String invalidJson) throws Exception {
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(invalidJson))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.code").value("validation-failed"));
	}

	static Stream<Arguments> invalidRegisterPayloads() {
		return Stream.of(Arguments.of("missing email", """
				{"password":"Secret123!","displayName":"Test"}
				"""), Arguments.of("invalid email format", """
				{"email":"not-an-email","password":"Secret123!","displayName":"Test"}
				"""), Arguments.of("short password", """
				{"email":"test@example.com","password":"short","displayName":"Test"}
				"""), Arguments.of("missing display name", """
				{"email":"test@example.com","password":"Secret123!"}
				"""));
	}

	static Stream<Arguments> invalidLoginPayloads() {
		return Stream.of(Arguments.of("missing email", """
				{"password":"Secret123!"}
				"""), Arguments.of("invalid email format", """
				{"email":"bad-format","password":"Secret123!"}
				"""), Arguments.of("blank password", """
				{"email":"test@example.com","password":""}
				"""));
	}

}
