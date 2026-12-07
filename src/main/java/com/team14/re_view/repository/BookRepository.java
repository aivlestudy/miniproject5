package com.team14.re_view.repository;

import com.team14.re_view.domain.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookRepository extends JpaRepository<Book, Long> {

    // ERD 5.1·9.6.1: 소문자로 바꾸고 공백·문장부호를 지운 값으로 부분 일치. null 조건은 건너뜀.
    // 정렬: 제목·저자 정확 일치 수(2→1→0) 내림차순, 그다음 제목 가나다순
    String SEARCH_FROM = """
            FROM (SELECT b.*, regexp_replace(lower(b.title), '[[:space:][:punct:]]', '', 'g') AS nt,
                              regexp_replace(lower(b.author), '[[:space:][:punct:]]', '', 'g') AS na
                  FROM books b) n,
                 (SELECT regexp_replace(lower(CAST(:title AS text)), '[[:space:][:punct:]]', '', 'g') AS t,
                         regexp_replace(lower(CAST(:author AS text)), '[[:space:][:punct:]]', '', 'g') AS a,
                         regexp_replace(lower(CAST(:keyword AS text)), '[[:space:][:punct:]]', '', 'g') AS k) q
            WHERE (CAST(:isbn AS text) IS NULL OR n.isbn = CAST(:isbn AS text))
              AND (CAST(:category AS text) IS NULL OR n.category = CAST(:category AS text))
              AND (q.t IS NULL OR n.nt LIKE '%' || q.t || '%')
              AND (q.a IS NULL OR n.na LIKE '%' || q.a || '%')
              AND (q.k IS NULL OR n.nt LIKE '%' || q.k || '%' OR n.na LIKE '%' || q.k || '%')
            """;

    @Query(value = "SELECT n.book_id, n.isbn, n.title, n.author, n.category, n.created_at " + SEARCH_FROM
            + " ORDER BY CAST((n.nt = q.t) IS TRUE AS int) + CAST((n.na = q.a) IS TRUE AS int) DESC, n.title, n.book_id",
            countQuery = "SELECT count(*) " + SEARCH_FROM,
            nativeQuery = true)
    Page<Book> search(@Param("isbn") String isbn, @Param("title") String title, @Param("author") String author,
                      @Param("keyword") String keyword, @Param("category") String category, Pageable pageable);
}
