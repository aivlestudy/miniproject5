package com.team14.re_view.repository;

import com.team14.re_view.domain.BookCalendar;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BookCalendarRepository extends JpaRepository<BookCalendar, Long> {
    List<BookCalendar> findByUserBook_IdOrderByReadingDateDescIdDesc(Long userBookId);
}
