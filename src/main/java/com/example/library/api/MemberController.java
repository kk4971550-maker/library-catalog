package com.example.library.api;

import com.example.library.api.Requests.MemberRequest;
import com.example.library.domain.Member;
import com.example.library.service.CatalogService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/members")
public class MemberController {
  private final CatalogService service;

  public MemberController(CatalogService service) {
    this.service = service;
  }

  @PostMapping
  public ResponseEntity<Member> create(@Valid @RequestBody MemberRequest request) {
    Member result = service.createMember(request);
    return ResponseEntity.created(URI.create("/api/v1/members/" + result.id())).body(result);
  }

  @GetMapping
  public PageResponse<Member> list(
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
      @RequestParam(defaultValue = "") @Size(max = 200) String search) {
    return service.members(page, size, search);
  }

  @GetMapping("/{id}")
  public Member get(@PathVariable UUID id) {
    return service.member(id);
  }

  @PutMapping("/{id}")
  public Member update(@PathVariable UUID id, @Valid @RequestBody MemberRequest request) {
    return service.updateMember(id, request);
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable UUID id) {
    service.deleteMember(id);
    return ResponseEntity.noContent().build();
  }
}
