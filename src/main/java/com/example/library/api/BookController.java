package com.example.library.api;

import com.example.library.api.Requests.BookRequest;
import com.example.library.domain.Book;
import com.example.library.service.CatalogService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/books")
public class BookController {
  private final CatalogService service;

  public BookController(CatalogService service) {
    this.service = service;
  }

  @PostMapping
  public ResponseEntity<Book> create(@Valid @RequestBody BookRequest request) {
    Book result = service.createBook(request);
    return ResponseEntity.created(URI.create("/api/v1/books/" + result.id())).body(result);
  }

  @GetMapping
  public PageResponse<Book> list(
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
      @RequestParam(defaultValue = "") @Size(max = 200) String search) {
    return service.books(page, size, search);
  }

  @GetMapping("/{id}")
  public Book get(@PathVariable UUID id) {
    return service.book(id);
  }

  @PutMapping("/{id}")
  public Book update(@PathVariable UUID id, @Valid @RequestBody BookRequest request) {
    return service.updateBook(id, request);
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable UUID id) {
    service.deleteBook(id);
    return ResponseEntity.noContent().build();
  }
}
