package com.example.demo.user.repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import com.example.demo.user.domain.User;

import org.springframework.stereotype.Repository;

/**
 * 内存版用户仓储。接口层与存储实现解耦，后续可替换为 JPA/MyBatis 实现。
 */
@Repository
public class InMemoryUserRepository {

	private final Map<Long, User> users = new HashMap<>();

	private final Map<String, Long> usernameIndex = new HashMap<>();

	private final Map<String, Long> emailIndex = new HashMap<>();

	private final AtomicLong sequence = new AtomicLong();

	private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

	/**
	 * 生成下一个用户 id。
	 */
	public long nextId() {
		return this.sequence.incrementAndGet();
	}

	public User save(User user) {
		this.lock.writeLock().lock();
		try {
			this.users.put(user.getId(), user);
			this.usernameIndex.put(normalize(user.getUsername()), user.getId());
			this.emailIndex.put(normalize(user.getEmail()), user.getId());
			return user;
		}
		finally {
			this.lock.writeLock().unlock();
		}
	}

	public Optional<User> findById(Long id) {
		this.lock.readLock().lock();
		try {
			return Optional.ofNullable(this.users.get(id));
		}
		finally {
			this.lock.readLock().unlock();
		}
	}

	public boolean existsByUsername(String username) {
		this.lock.readLock().lock();
		try {
			return this.usernameIndex.containsKey(normalize(username));
		}
		finally {
			this.lock.readLock().unlock();
		}
	}

	public boolean existsByEmail(String email) {
		this.lock.readLock().lock();
		try {
			return this.emailIndex.containsKey(normalize(email));
		}
		finally {
			this.lock.readLock().unlock();
		}
	}

	/**
	 * 邮箱是否被除 excludeUserId 之外的用户占用。
	 */
	public boolean existsByEmailExcluding(String email, Long excludeUserId) {
		this.lock.readLock().lock();
		try {
			Long owner = this.emailIndex.get(normalize(email));
			return owner != null && !owner.equals(excludeUserId);
		}
		finally {
			this.lock.readLock().unlock();
		}
	}

	public List<User> findAll() {
		this.lock.readLock().lock();
		try {
			return new ArrayList<>(this.users.values());
		}
		finally {
			this.lock.readLock().unlock();
		}
	}

	public Optional<User> deleteById(Long id) {
		this.lock.writeLock().lock();
		try {
			User removed = this.users.remove(id);
			if (removed != null) {
				this.usernameIndex.remove(normalize(removed.getUsername()));
				this.emailIndex.remove(normalize(removed.getEmail()));
			}
			return Optional.ofNullable(removed);
		}
		finally {
			this.lock.writeLock().unlock();
		}
	}

	/**
	 * 供测试使用：清空全部数据。
	 */
	public void deleteAll() {
		this.lock.writeLock().lock();
		try {
			this.users.clear();
			this.usernameIndex.clear();
			this.emailIndex.clear();
		}
		finally {
			this.lock.writeLock().unlock();
		}
	}

	public static Comparator<User> comparator(String field, boolean ascending) {
		Comparator<User> comparator = switch (field) {
			case "username" -> Comparator.comparing(User::getUsername, String.CASE_INSENSITIVE_ORDER);
			case "email" -> Comparator.comparing(User::getEmail, String.CASE_INSENSITIVE_ORDER);
			case "updatedAt" -> Comparator.comparing(User::getUpdatedAt);
			case "status" -> Comparator.comparing(User::getStatus);
			default -> Comparator.comparing(User::getId);
		};
		return ascending ? comparator : comparator.reversed();
	}

	private static String normalize(String value) {
		return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
	}

}
