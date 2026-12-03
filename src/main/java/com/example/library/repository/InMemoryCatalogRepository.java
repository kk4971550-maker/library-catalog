package com.example.library.repository;

import com.example.library.domain.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryCatalogRepository implements CatalogRepository {
  private final Map<UUID, Book> books = new ConcurrentHashMap<>();
  private final Map<UUID, Member> members = new ConcurrentHashMap<>();
  private final Map<UUID, Loan> loans = new ConcurrentHashMap<>();

  public Optional<Book> book(UUID id) {
    return Optional.ofNullable(books.get(id));
  }

  public List<Book> books() {
    return List.copyOf(books.values());
  }

  public void save(Book b) {
    books.put(b.id(), b);
  }

  public void deleteBook(UUID id) {
    books.remove(id);
  }

  public Optional<Member> member(UUID id) {
    return Optional.ofNullable(members.get(id));
  }

  public List<Member> members() {
    return List.copyOf(members.values());
  }

  public void save(Member m) {
    members.put(m.id(), m);
  }

  public void deleteMember(UUID id) {
    members.remove(id);
  }

  public Optional<Loan> loan(UUID id) {
    return Optional.ofNullable(loans.get(id));
  }

  public List<Loan> loans() {
    return List.copyOf(loans.values());
  }

  public void save(Loan l) {
    loans.put(l.id(), l);
  }
}
