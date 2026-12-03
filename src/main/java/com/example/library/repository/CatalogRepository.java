package com.example.library.repository;

import com.example.library.domain.*;
import java.util.*;

/** Repository operations participate in the single-process service lock. */
public interface CatalogRepository {
  Optional<Book> book(UUID id);

  List<Book> books();

  void save(Book book);

  void deleteBook(UUID id);

  Optional<Member> member(UUID id);

  List<Member> members();

  void save(Member member);

  void deleteMember(UUID id);

  Optional<Loan> loan(UUID id);

  List<Loan> loans();

  void save(Loan loan);
}
