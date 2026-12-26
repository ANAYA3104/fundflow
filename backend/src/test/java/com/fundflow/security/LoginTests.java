package com.fundflow.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fundflow.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@IntegrationTest
class LoginTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void apiNeedsALogin() throws Exception {
		mockMvc.perform(get("/api/funds")).andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
	}

	@Test
	void rejectsAWrongPassword() throws Exception {
		login("demo", "wrong").andExpect(status().isUnauthorized());
		login("someone", "test-password").andExpect(status().isUnauthorized());
	}

	@Test
	void loginIsRememberedUntilLogout() throws Exception {
		MockHttpSession session = (MockHttpSession) login("demo", "test-password")
				.andExpect(status().isNoContent()).andReturn().getRequest().getSession();

		mockMvc.perform(get("/api/me").session(session)).andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("demo"));
		mockMvc.perform(post("/api/logout").session(session).with(csrf())).andExpect(status().isNoContent());
		mockMvc.perform(get("/api/me").session(new MockHttpSession())).andExpect(status().isUnauthorized());
	}

	@Test
	void changesNeedACsrfToken() throws Exception {
		mockMvc.perform(post("/api/funds").with(user("demo")).contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\": \"No token\", \"vintageYear\": 2025}")).andExpect(status().isForbidden());
	}

	private ResultActions login(String username, String password) throws Exception {
		return mockMvc.perform(post("/api/login").with(csrf()).param("username", username).param("password", password));
	}

}
