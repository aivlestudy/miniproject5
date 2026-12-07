package com.team14.re_view.domain;


import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "books")
public class Book {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "book_id")
    private Long id;
    @Column(nullable = false, length = 200)
    @NotBlank(message = "제목은 필수입니다.")
    private String title;
    @Column(nullable = false, length = 200)
    @NotBlank(message = "저자는 필수입니다.")
    private String author;
}
