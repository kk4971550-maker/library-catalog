package com.example.library.api;

import com.example.library.api.Requests.LoanRequest;
import com.example.library.domain.Loan;
import com.example.library.service.CatalogService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/loans")
public class LoanController {
  private final CatalogService service;

  public LoanController(CatalogService service) {
    this.service = service;
  }

  @PostMapping
  public ResponseEntity<Loan> borrow(@Valid @RequestBody LoanRequest request) {
    Loan loan = service.borrow(request);
    return ResponseEntity.created(URI.create("/api/v1/loans/" + loan.id())).body(loan);
  }

  @GetMapping("/{id}")
  public Loan get(@PathVariable UUID id) {
    return service.loan(id);
  }

  @PostMapping("/{id}/return")
  public Loan returnBook(@PathVariable UUID id) {
    return service.returnLoan(id);
  }
}
