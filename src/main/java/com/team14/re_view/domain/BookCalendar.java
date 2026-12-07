package com.team14.re_view.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BookCalendar extends BaseTimeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "calendar_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_book_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private UserBook userBook;

    @Column(nullable = false)
    private LocalDate readingDate;

    @Column(nullable = false)
    private Integer pagesRead;

    @Column(nullable = false)
    private Integer readingMinutes = 0;

    @Column(columnDefinition = "text")
    private String memo;

    @Column(columnDefinition = "text")
    private String aiImageUrl;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(nullable = false, columnDefinition = "ai_image_status")
    private AiImageStatus aiImageStatus = AiImageStatus.NOT_GENERATED;
}
