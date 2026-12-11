package com.example.demo.user.service;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import com.example.demo.user.domain.UserRole;
import com.example.demo.user.domain.UserStatus;
import com.example.demo.user.dto.PageResponse;
import com.example.demo.user.dto.UserCreateRequest;
import com.example.demo.user.dto.UserResponse;
import com.example.demo.user.dto.UserUpdateRequest;
import com.example.demo.user.exception.DuplicateUserException;
import com.example.demo.user.exception.UserNotFoundException;
import com.example.demo.user.repository.InMemoryUserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserServiceTest {

	private InMemoryUserRepository repository;

	private UserService userService;

	@BeforeEach
	void setUp() {
		this.repository = new InMemoryUserRepository();
		this.userService = new UserService(this.repository, new PasswordHasher(),
				Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));
	}

	@Test
	void createNormalizesAndReturnsUser() {
		UserResponse created = this.userService.create(request("Alice", " Alice@Example.COM ", "Alice", "13800000000",
				UserRole.ADMIN));

		assertEquals(1L, created.id());
		assertEquals("Alice", created.username());
		assertEquals("alice@example.com", created.email());
		assertEquals(UserStatus.ACTIVE, created.status());
		assertEquals(Instant.parse("2026-01-01T00:00:00Z"), created.createdAt());
	}

	@Test
	void createRejectsDuplicateUsernameIgnoringCase() {
		this.userService.create(request("alice", "a@example.com", "Alice", null, UserRole.USER));

		DuplicateUserException ex = assertThrows(DuplicateUserException.class,
				() -> this.userService.create(request("ALICE", "b@example.com", "Bob", null, UserRole.USER)));

		assertEquals("username", ex.getField());
	}

	@Test
	void createRejectsDuplicateEmailIgnoringCase() {
		this.userService.create(request("alice", "a@example.com", "Alice", null, UserRole.USER));

		DuplicateUserException ex = assertThrows(DuplicateUserException.class,
				() -> this.userService.create(request("bob", "A@EXAMPLE.COM", "Bob", null, UserRole.USER)));

		assertEquals("email", ex.getField());
	}

	@Test
	void passwordIsHashedAndNotReturned() {
		UserResponse created = this.userService.create(request("alice", "a@example.com", "Alice", null, UserRole.USER));

		String storedHash = this.repository.findById(created.id()).orElseThrow().getPasswordHash();
		assertTrue(storedHash.startsWith("pbkdf2$"));
		assertFalse(storedHash.contains("Passw0rd"));
	}

	@Test
	void listFiltersByKeywordStatusAndPaginates() {
		this.userService.create(request("alice", "alice@example.com", "Alice", null, UserRole.USER));
		this.userService.create(request("bob", "bob@example.com", "Bob", null, UserRole.ADMIN));
		UserResponse disabled = this.userService
			.create(new UserCreateRequest("carol", "carol@example.com", "Carol", null, "Passw0rd", UserRole.USER,
					UserStatus.DISABLED));

		PageResponse<UserResponse> byKeyword = this.userService.list("bob", null, null, 0, 20, "id", "asc");
		assertEquals(1, byKeyword.totalElements());
		assertEquals("bob", byKeyword.content().get(0).username());

		PageResponse<UserResponse> byStatus = this.userService.list(null, UserStatus.DISABLED, null, 0, 20, "id", "asc");
		assertEquals(List.of(disabled.id()), byStatus.content().stream().map(UserResponse::id).toList());

		PageResponse<UserResponse> firstPage = this.userService.list(null, null, null, 0, 2, "id", "asc");
		assertEquals(2, firstPage.content().size());
		assertEquals(3, firstPage.totalElements());
		assertEquals(2, firstPage.totalPages());
		assertTrue(firstPage.hasNext());
	}

	@Test
	void listRejectsInvalidPaging() {
		assertThrows(IllegalArgumentException.class, () -> this.userService.list(null, null, null, -1, 20, "id", "asc"));
		assertThrows(IllegalArgumentException.class, () -> this.userService.list(null, null, null, 0, 500, "id", "asc"));
		assertThrows(IllegalArgumentException.class,
				() -> this.userService.list(null, null, null, 0, 20, "password", "asc"));
	}

	@Test
	void updateChangesProvidedFieldsOnly() {
		UserResponse created = this.userService.create(request("alice", "a@example.com", "Alice", null, UserRole.USER));

		UserResponse updated = this.userService.update(created.id(),
				new UserUpdateRequest("new@example.com", "Alice New", null, UserRole.ADMIN));

		assertEquals("new@example.com", updated.email());
		assertEquals("Alice New", updated.displayName());
		assertEquals(UserRole.ADMIN, updated.role());
		assertEquals("alice", updated.username());
	}

	@Test
	void updateRejectsEmailOwnedByAnotherUser() {
		this.userService.create(request("alice", "a@example.com", "Alice", null, UserRole.USER));
		UserResponse bob = this.userService.create(request("bob", "b@example.com", "Bob", null, UserRole.USER));

		assertThrows(DuplicateUserException.class,
				() -> this.userService.update(bob.id(), new UserUpdateRequest("A@example.com", null, null, null)));
	}

	@Test
	void changeStatusAndResetPassword() {
		UserResponse created = this.userService.create(request("alice", "a@example.com", "Alice", null, UserRole.USER));

		UserResponse disabled = this.userService.changeStatus(created.id(), UserStatus.DISABLED);
		assertEquals(UserStatus.DISABLED, disabled.status());
		assertFalse(this.repository.findById(created.id()).orElseThrow().isLoginAllowed());

		this.userService.resetPassword(created.id(), "NewPassw0rd");
		String hash = this.repository.findById(created.id()).orElseThrow().getPasswordHash();
		assertTrue(new PasswordHasher().matches("NewPassw0rd", hash));
	}

	@Test
	void deleteRemovesUser() {
		UserResponse created = this.userService.create(request("alice", "a@example.com", "Alice", null, UserRole.USER));

		this.userService.delete(created.id());

		assertThrows(UserNotFoundException.class, () -> this.userService.get(created.id()));
		assertThrows(UserNotFoundException.class, () -> this.userService.delete(created.id()));
	}

	@Test
	void getMissingUserThrows() {
		assertThrows(UserNotFoundException.class, () -> this.userService.get(999L));
	}

	private static UserCreateRequest request(String username, String email, String displayName, String phone,
			UserRole role) {
		return new UserCreateRequest(username, email, displayName, phone, "Passw0rd123", role, null);
	}

}
