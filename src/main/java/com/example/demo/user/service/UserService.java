package com.example.demo.user.service;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.example.demo.user.domain.User;
import com.example.demo.user.domain.UserRole;
import com.example.demo.user.domain.UserStatus;
import com.example.demo.user.dto.PageResponse;
import com.example.demo.user.dto.UserCreateRequest;
import com.example.demo.user.dto.UserResponse;
import com.example.demo.user.dto.UserUpdateRequest;
import com.example.demo.user.exception.DuplicateUserException;
import com.example.demo.user.exception.UserNotFoundException;
import com.example.demo.user.repository.InMemoryUserRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * 用户管理业务逻辑：创建、查询、更新、启停用、重置密码、删除。
 */
@Service
public class UserService {

	private static final Set<String> SORTABLE_FIELDS = Set.of("id", "username", "email", "createdAt", "updatedAt",
			"status");

	private static final int MAX_PAGE_SIZE = 100;

	private final InMemoryUserRepository repository;

	private final PasswordHasher passwordHasher;

	private final Clock clock;

	@Autowired
	public UserService(InMemoryUserRepository repository, PasswordHasher passwordHasher) {
		this(repository, passwordHasher, Clock.systemUTC());
	}

	UserService(InMemoryUserRepository repository, PasswordHasher passwordHasher, Clock clock) {
		this.repository = repository;
		this.passwordHasher = passwordHasher;
		this.clock = clock;
	}

	public UserResponse create(UserCreateRequest request) {
		String username = request.username().trim();
		String email = request.email().trim().toLowerCase(Locale.ROOT);
		if (this.repository.existsByUsername(username)) {
			throw new DuplicateUserException("username", username);
		}
		if (this.repository.existsByEmail(email)) {
			throw new DuplicateUserException("email", email);
		}
		Instant now = Instant.now(this.clock);
		User user = new User(this.repository.nextId(), username, this.passwordHasher.hash(request.password()), email,
				request.displayName().trim(), normalizePhone(request.phone()),
				request.role() == null ? UserRole.USER : request.role(),
				request.status() == null ? UserStatus.ACTIVE : request.status(), now, now);
		return toResponse(this.repository.save(user));
	}

	public UserResponse get(Long id) {
		return toResponse(require(id));
	}

	public PageResponse<UserResponse> list(String keyword, UserStatus status, UserRole role, int page, int size,
			String sort, String direction) {
		if (page < 0) {
			throw new IllegalArgumentException("page 不能小于 0");
		}
		if (size < 1 || size > MAX_PAGE_SIZE) {
			throw new IllegalArgumentException("size 需在 1-" + MAX_PAGE_SIZE + " 之间");
		}
		String sortField = sort == null || sort.isBlank() ? "createdAt" : sort.trim();
		if (!SORTABLE_FIELDS.contains(sortField)) {
			throw new IllegalArgumentException("不支持的排序字段: " + sortField);
		}
		boolean ascending = "asc".equalsIgnoreCase(direction);
		List<User> matched = this.repository.findAll()
			.stream()
			.filter(user -> matchesKeyword(user, keyword))
			.filter(user -> status == null || user.getStatus() == status)
			.filter(user -> role == null || user.getRole() == role)
			.sorted(InMemoryUserRepository.comparator(sortField, ascending))
			.toList();
		long total = matched.size();
		int from = (int) Math.min((long) page * size, total);
		int to = Math.min(from + size, matched.size());
		List<UserResponse> content = matched.subList(from, to).stream().map(UserService::toResponse).toList();
		return PageResponse.of(content, page, size, total);
	}

	public UserResponse update(Long id, UserUpdateRequest request) {
		User user = require(id);
		if (request.email() != null) {
			String email = request.email().trim().toLowerCase(Locale.ROOT);
			if (this.repository.existsByEmailExcluding(email, id)) {
				throw new DuplicateUserException("email", email);
			}
			user.setEmail(email);
		}
		if (request.displayName() != null) {
			String displayName = request.displayName().trim();
			if (displayName.isEmpty()) {
				throw new IllegalArgumentException("显示名称不能为空");
			}
			user.setDisplayName(displayName);
		}
		if (request.phone() != null) {
			user.setPhone(normalizePhone(request.phone()));
		}
		if (request.role() != null) {
			user.setRole(request.role());
		}
		user.setUpdatedAt(Instant.now(this.clock));
		return toResponse(this.repository.save(user));
	}

	public UserResponse changeStatus(Long id, UserStatus status) {
		User user = require(id);
		user.setStatus(status);
		user.setUpdatedAt(Instant.now(this.clock));
		return toResponse(this.repository.save(user));
	}

	public void resetPassword(Long id, String newPassword) {
		User user = require(id);
		user.setPasswordHash(this.passwordHasher.hash(newPassword));
		user.setUpdatedAt(Instant.now(this.clock));
		this.repository.save(user);
	}

	public void delete(Long id) {
		this.repository.deleteById(id).orElseThrow(() -> new UserNotFoundException(id));
	}

	private User require(Long id) {
		return this.repository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
	}

	private static boolean matchesKeyword(User user, String keyword) {
		if (keyword == null || keyword.isBlank()) {
			return true;
		}
		String needle = keyword.trim().toLowerCase(Locale.ROOT);
		return contains(user.getUsername(), needle) || contains(user.getEmail(), needle)
				|| contains(user.getDisplayName(), needle) || contains(user.getPhone(), needle);
	}

	private static boolean contains(String value, String needle) {
		return value != null && value.toLowerCase(Locale.ROOT).contains(needle);
	}

	private static String normalizePhone(String phone) {
		if (phone == null) {
			return null;
		}
		String trimmed = phone.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	public static UserResponse toResponse(User user) {
		return new UserResponse(user.getId(), user.getUsername(), user.getEmail(), user.getDisplayName(),
				user.getPhone(), user.getRole(), user.getStatus(), user.getCreatedAt(), user.getUpdatedAt());
	}

}
