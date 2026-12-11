package com.example.demo.user.dto;

import java.util.List;

/**
 * 通用分页响应。
 *
 * @param <T> 列表元素类型
 */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages,
		boolean hasNext) {

	public static <T> PageResponse<T> of(List<T> content, int page, int size, long totalElements) {
		int totalPages = size <= 0 ? 0 : (int) Math.ceil((double) totalElements / size);
		boolean hasNext = page + 1 < totalPages;
		return new PageResponse<>(content, page, size, totalElements, totalPages, hasNext);
	}

}
