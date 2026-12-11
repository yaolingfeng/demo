package com.example.demo.user.web;

import java.util.Map;

import com.example.demo.user.domain.UserRole;
import com.example.demo.user.domain.UserStatus;
import com.example.demo.user.dto.PageResponse;
import com.example.demo.user.dto.UserResponse;
import com.example.demo.user.repository.InMemoryUserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.DefaultResponseErrorHandler;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 用户管理接口的端到端测试：真实启动 Web 容器，通过 HTTP 调用接口。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class UserControllerTest {

	@Value("${local.server.port}")
	private int port;

	@Autowired
	private InMemoryUserRepository repository;

	private RestTemplate restTemplate;

	@BeforeEach
	void setUp() {
		this.repository.deleteAll();
		this.restTemplate = new RestTemplate(new JdkClientHttpRequestFactory());
		this.restTemplate.setErrorHandler(new DefaultResponseErrorHandler() {
			@Override
			public boolean hasError(HttpStatusCode statusCode) {
				return false;
			}
		});
	}

	@Test
	void createUserReturns201WithLocation() {
		ResponseEntity<UserResponse> response = exchange(HttpMethod.POST, "/api/users", createBody("alice"),
				UserResponse.class);

		assertEquals(HttpStatusCode.valueOf(201), response.getStatusCode());
		assertNotNull(response.getHeaders().getLocation());
		UserResponse body = response.getBody();
		assertNotNull(body);
		assertTrue(response.getHeaders().getLocation().toString().endsWith("/api/users/" + body.id()));
		assertEquals("alice", body.username());
		assertEquals(UserStatus.ACTIVE, body.status());
		assertEquals(UserRole.USER, body.role());
	}

	@Test
	void createDuplicateUsernameReturns409() {
		exchange(HttpMethod.POST, "/api/users", createBody("alice"), UserResponse.class);

		ResponseEntity<ProblemDetail> response = exchange(HttpMethod.POST, "/api/users", createBody("ALICE"),
				ProblemDetail.class);

		assertEquals(HttpStatusCode.valueOf(409), response.getStatusCode());
		assertNotNull(response.getBody());
		assertEquals("username", response.getBody().getProperties().get("field"));
	}

	@Test
	void createWithInvalidPayloadReturns400WithFieldErrors() {
		String body = """
				{"username":"a","email":"not-an-email","displayName":"","password":"short","role":"USER"}
				""";

		ResponseEntity<ProblemDetail> response = exchange(HttpMethod.POST, "/api/users", body, ProblemDetail.class);

		assertEquals(HttpStatusCode.valueOf(400), response.getStatusCode());
		assertNotNull(response.getBody());
		@SuppressWarnings("unchecked")
		var errors = (java.util.List<Map<String, String>>) response.getBody().getProperties().get("errors");
		assertNotNull(errors);
		assertFalse(errors.isEmpty());
	}

	@Test
	void unknownUserReturns404() {
		ResponseEntity<ProblemDetail> response = exchange(HttpMethod.GET, "/api/users/12345", null, ProblemDetail.class);

		assertEquals(HttpStatusCode.valueOf(404), response.getStatusCode());
	}

	@Test
	void listUsersSupportsFilterAndPaging() {
		exchange(HttpMethod.POST, "/api/users", createBody("alice"), UserResponse.class);
		exchange(HttpMethod.POST, "/api/users", createBody("bob"), UserResponse.class);

		ResponseEntity<PageResponse<UserResponse>> all = exchange(HttpMethod.GET,
				"/api/users?page=0&size=10&sort=username&direction=asc", null, new ParameterizedTypeReference<>() {
				});

		assertEquals(HttpStatusCode.valueOf(200), all.getStatusCode());
		assertNotNull(all.getBody());
		assertEquals(2, all.getBody().totalElements());
		assertEquals("alice", all.getBody().content().get(0).username());

		ResponseEntity<PageResponse<UserResponse>> filtered = exchange(HttpMethod.GET, "/api/users?keyword=bob&status=ACTIVE",
				null, new ParameterizedTypeReference<>() {
				});
		assertNotNull(filtered.getBody());
		assertEquals(1, filtered.getBody().totalElements());
	}

	@Test
	void updateStatusAndResetPassword() {
		UserResponse created = exchange(HttpMethod.POST, "/api/users", createBody("alice"), UserResponse.class).getBody();
		assertNotNull(created);

		ResponseEntity<UserResponse> updated = exchange(HttpMethod.PUT, "/api/users/" + created.id(),
				Map.of("displayName", "Alice Chen", "role", "ADMIN"), UserResponse.class);
		assertEquals(HttpStatusCode.valueOf(200), updated.getStatusCode());
		assertNotNull(updated.getBody());
		assertEquals("Alice Chen", updated.getBody().displayName());
		assertEquals(UserRole.ADMIN, updated.getBody().role());

		ResponseEntity<UserResponse> disabled = exchange(HttpMethod.PATCH, "/api/users/" + created.id() + "/status",
				Map.of("status", "DISABLED"), UserResponse.class);
		assertEquals(HttpStatusCode.valueOf(200), disabled.getStatusCode());
		assertNotNull(disabled.getBody());
		assertEquals(UserStatus.DISABLED, disabled.getBody().status());

		ResponseEntity<Void> reset = exchange(HttpMethod.PUT, "/api/users/" + created.id() + "/password",
				Map.of("newPassword", "NewPassw0rd"), Void.class);
		assertEquals(HttpStatusCode.valueOf(204), reset.getStatusCode());
	}

	@Test
	void deleteUserReturns204AndThen404() {
		UserResponse created = exchange(HttpMethod.POST, "/api/users", createBody("alice"), UserResponse.class).getBody();
		assertNotNull(created);

		ResponseEntity<Void> deleted = exchange(HttpMethod.DELETE, "/api/users/" + created.id(), null, Void.class);
		assertEquals(HttpStatusCode.valueOf(204), deleted.getStatusCode());

		ResponseEntity<ProblemDetail> missing = exchange(HttpMethod.GET, "/api/users/" + created.id(), null,
				ProblemDetail.class);
		assertEquals(HttpStatusCode.valueOf(404), missing.getStatusCode());
	}

	private Map<String, Object> createBody(String username) {
		return Map.of("username", username, "email", username.toLowerCase() + "@example.com", "displayName",
				username.toUpperCase(), "password", "Passw0rd123", "role", "USER");
	}

	private <T> ResponseEntity<T> exchange(HttpMethod method, String path, Object body, Class<T> responseType) {
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		HttpEntity<Object> entity = new HttpEntity<>(body, headers);
		return this.restTemplate.exchange("http://localhost:" + this.port + path, method, entity, responseType);
	}

	private <T> ResponseEntity<T> exchange(HttpMethod method, String path, Object body,
			ParameterizedTypeReference<T> responseType) {
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		HttpEntity<Object> entity = new HttpEntity<>(body, headers);
		return this.restTemplate.exchange("http://localhost:" + this.port + path, method, entity, responseType);
	}

}
