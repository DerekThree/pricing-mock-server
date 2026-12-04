package com.pricing.mockServer;

import java.util.List;
import java.util.UUID;

import com.pricing.invitation.InvitationAuthentication;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static com.pricing.mockServer.InvitationFixture.invitationCookie;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.head;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:invitation-api;NON_KEYWORDS=VALUE;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa", "spring.datasource.password=",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.sql.init.mode=always",
		"spring.sql.init.schema-locations=classpath:db/account-store-h2.sql"
})
@AutoConfigureMockMvc
@Import(InvitationApiTests.NewEndpoint.class)
class InvitationApiTests {

	@Autowired
	private MockMvc mockMvc;

	@Value("${invitation-store.datasource.url}")
	private String invitationStoreUrl;

	@Test
	void protectsNewEndpointsAndBatchSubmissionByDefault() throws Exception {
		mockMvc.perform(get("/api/v1/mock/new-endpoint"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/new-endpoint")).andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/v1/mock/acc/batch").contentType("application/json")
						.content("{}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Unauthorized"));
	}

	@Test
	void acceptsAValidInvitationForAnUnlistedEndpoint() throws Exception {
		mockMvc.perform(get("/api/v1/mock/new-endpoint").cookie(invitationCookie()))
				.andExpect(status().isOk())
				.andExpect(content().string("protected"));
	}

	@Test
	void rejectsTheDeletedInvitationWhileAnotherCookieStillWorks() throws Exception {
		Cookie otherCookie = invitationCookie();
		String token = "D".repeat(43);
		Cookie cookie = new Cookie(InvitationAuthentication.COOKIE_NAME, token);
		var jdbc = new JdbcTemplate(new DriverManagerDataSource(invitationStoreUrl, "sa", ""));
		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into invitations (id, token_hash, expires_at)
				values (?, ?, current_timestamp + interval '1' day)
				""", id, InvitationAuthentication.hashToken(token));
		String path = "/api/v1/mock/new-endpoint";
		mockMvc.perform(get(path).cookie(cookie)).andExpect(status().isOk());

		jdbc.update("delete from invitations where id = ?", id);

		mockMvc.perform(get(path).cookie(cookie)).andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/v1/mock/acc/batch").cookie(cookie)
				.contentType("application/json").content("{}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Unauthorized"));
		mockMvc.perform(get(path).cookie(otherCookie)).andExpect(status().isOk());
	}

	@ParameterizedTest
	@MethodSource("invalidTokens")
	void rejectsInvalidExpiredAndUnknownInvitations(String token) throws Exception {
		var cookie = new Cookie(InvitationAuthentication.COOKIE_NAME, token);
		mockMvc.perform(get("/api/v1/mock/new-endpoint").cookie(cookie))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/v1/mock/acc/batch").cookie(cookie)
						.contentType("application/json").content("{}"))
				.andExpect(status().isUnauthorized());
	}

	static List<String> invalidTokens() {
		return List.of("invalid", InvitationFixture.EXPIRED_TOKEN, "C".repeat(43));
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"/actuator/health", "/openapi.yaml", "/swagger-ui/index.html",
			"/v3/api-docs", "/v3/api-docs.yaml", "/v3/api-docs/swagger-config"
	})
	void permitsPublicReadsWithAnExplicitException(String path) throws Exception {
		mockMvc.perform(get(path)).andExpect(status().isOk());
		mockMvc.perform(post(path)).andExpect(status().isUnauthorized());
	}

	@Test
	void permitsDocumentationRedirectAndHeadHealthCheck() throws Exception {
		mockMvc.perform(get("/docs")).andExpect(status().is3xxRedirection());
		mockMvc.perform(head("/actuator/health")).andExpect(status().isOk());
	}

	@Test
	void acceptsAnInternalWakeUpWithoutACookie() throws Exception {
		mockMvc.perform(post("/api/v1/mock/txn/wake")).andExpect(status().isAccepted());
		mockMvc.perform(get("/api/v1/mock/txn/wake")).andExpect(status().isUnauthorized());
	}

	@RestController
	static class NewEndpoint {
		@GetMapping({"/api/v1/mock/new-endpoint", "/new-endpoint"})
		String read() {
			return "protected";
		}
	}
}
