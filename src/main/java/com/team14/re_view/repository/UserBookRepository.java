package com.team14.re_view.repository;

import com.team14.re_view.domain.UserBook;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserBookRepository extends JpaRepository<UserBook, Long> {
}
