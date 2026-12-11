package com.example.demo.user.domain;

/**
 * 用户状态。
 */
public enum UserStatus {

	/** 正常可用。 */
	ACTIVE,

	/** 已停用，禁止登录。 */
	DISABLED,

	/** 已锁定，通常由风控或多次登录失败触发。 */
	LOCKED

}
