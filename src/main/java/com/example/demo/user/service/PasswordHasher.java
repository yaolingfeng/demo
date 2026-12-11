package com.example.demo.user.service;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import org.springframework.stereotype.Component;

/**
 * PBKDF2 加盐密码哈希工具。输出格式：pbkdf2$迭代次数$salt(base64)$hash(base64)。
 */
@Component
public class PasswordHasher {

	private static final String ALGORITHM = "PBKDF2WithHmacSHA256";

	private static final int ITERATIONS = 100_000;

	private static final int SALT_BYTES = 16;

	private static final int KEY_BITS = 256;

	private final SecureRandom secureRandom = new SecureRandom();

	public String hash(String rawPassword) {
		byte[] salt = new byte[SALT_BYTES];
		this.secureRandom.nextBytes(salt);
		byte[] derived = pbkdf2(rawPassword.toCharArray(), salt, ITERATIONS);
		return "pbkdf2$" + ITERATIONS + "$" + Base64.getEncoder().encodeToString(salt) + "$"
				+ Base64.getEncoder().encodeToString(derived);
	}

	public boolean matches(String rawPassword, String storedHash) {
		if (rawPassword == null || storedHash == null) {
			return false;
		}
		String[] parts = storedHash.split("\\$");
		if (parts.length != 4 || !"pbkdf2".equals(parts[0])) {
			return false;
		}
		int iterations = Integer.parseInt(parts[1]);
		byte[] salt = Base64.getDecoder().decode(parts[2]);
		byte[] expected = Base64.getDecoder().decode(parts[3]);
		byte[] actual = pbkdf2(rawPassword.toCharArray(), salt, iterations);
		return MessageDigest.isEqual(expected, actual);
	}

	private static byte[] pbkdf2(char[] password, byte[] salt, int iterations) {
		PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_BITS);
		try {
			return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
		}
		catch (NoSuchAlgorithmException | InvalidKeySpecException ex) {
			throw new IllegalStateException("密码哈希失败", ex);
		}
		finally {
			spec.clearPassword();
		}
	}

}
