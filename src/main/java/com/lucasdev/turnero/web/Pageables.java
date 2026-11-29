package com.lucasdev.turnero.web;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class Pageables {

	private Pageables() {
	}

	public static Pageable of(Integer page, Integer size, String sort, String defaultSort) {
		int resolvedPage = page == null || page < 0 ? 0 : page;
		int resolvedSize = size == null || size < 1 ? 20 : Math.min(size, 100);
		String rawSort = sort == null || sort.isBlank() ? defaultSort : sort;
		return PageRequest.of(resolvedPage, resolvedSize, parseSort(rawSort));
	}

	private static Sort parseSort(String raw) {
		if (raw == null || raw.isBlank()) {
			return Sort.unsorted();
		}
		String[] parts = raw.split(",");
		if (parts.length == 1) {
			return Sort.by(Sort.Order.asc(parts[0].trim()));
		}
		List<Sort.Order> orders = new ArrayList<>();
		for (int i = 0; i + 1 < parts.length; i += 2) {
			String property = parts[i].trim();
			boolean descending = "desc".equalsIgnoreCase(parts[i + 1].trim());
			orders.add(descending ? Sort.Order.desc(property) : Sort.Order.asc(property));
		}
		return orders.isEmpty() ? Sort.unsorted() : Sort.by(orders);
	}
}
