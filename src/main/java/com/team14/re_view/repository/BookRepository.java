package com.team14.re_view.repository;

import com.team14.re_view.domain.Book;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface BookRepository extends JpaRepository<Book, Long> {
}
