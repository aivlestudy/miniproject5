package com.team14.re_view.repository;

import com.team14.re_view.domain.UserBook;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserBookRepository extends JpaRepository<UserBook, Long> {
    Optional<UserBook> findByMember_IdAndBook_Id(Long memberId, Long bookId);

    List<UserBook> findByMember_IdOrderByCreatedAtDesc(Long memberId);

    Optional<UserBook> findByIdAndMember_Id(Long id, Long memberId);
}
