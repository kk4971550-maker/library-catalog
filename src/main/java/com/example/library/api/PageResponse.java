package com.example.library.api;

import java.util.List;

public record PageResponse<T>(
    List<T> content, int page, int size, long totalElements, int totalPages) {
  public static <T> PageResponse<T> from(List<T> items, int page, int size) {
    int start = (int) Math.min((long) page * size, items.size());
    return new PageResponse<>(
        List.copyOf(items.subList(start, Math.min(start + size, items.size()))),
        page,
        size,
        items.size(),
        (items.size() + size - 1) / size);
  }
}
