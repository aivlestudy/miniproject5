package com.team14.re_view.exception;

import com.team14.re_view.config.JwtConfig;
import com.team14.re_view.config.SecurityConfig;
import com.team14.re_view.config.WebConfig;
import com.team14.re_view.controller.BookController;
import com.team14.re_view.controller.UserBookController;
import com.team14.re_view.service.BookService;
import com.team14.re_view.service.UserBookService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({BookController.class, UserBookController.class})
@Import({SecurityConfig.class, JwtConfig.class, WebConfig.class})
@TestPropertySource(properties = "JWT_SECRET=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=")
class GlobalExceptionHandlerTest {
    @Autowired MockMvc mockMvc;
    @Autowired JwtEncoder jwtEncoder;
    @MockitoBean BookService bookService;
    @MockitoBean UserBookService userBookService;

    static final String VALID_BODY = "{\"bookId\":6,\"rating\":4,\"content\":\"열 글자 이상 리뷰입니다.\"}";

    String bearer() {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("7")
                .issuedAt(now)
                .expiresAt(now.plus(Duration.ofMinutes(30)))
                .claim("token_type", "access")
                .build();
        return "Bearer " + jwtEncoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    @Test
    void 없는_도서는_404_BOOK_NOT_FOUND() throws Exception {
        when(bookService.findById(7L, 999L)).thenThrow(new BookNotFoundException());

        mockMvc.perform(get("/api/v1/books/999").header("Authorization", bearer()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("BOOK_NOT_FOUND"))
                .andExpect(jsonPath("$.message").value("도서를 찾을 수 없습니다."))
                .andExpect(jsonPath("$.fields").doesNotExist());
    }

    @Test
    void BusinessException은_ErrorCode의_상태와_코드로() throws Exception {
        when(userBookService.create(eq(7L), any())).thenThrow(new BusinessException(ErrorCode.DUPLICATE_USER_BOOK));

        mockMvc.perform(post("/api/v1/user-books").header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("DUPLICATE_USER_BOOK"))
                .andExpect(jsonPath("$.message").value("이미 서재에 있는 책입니다."));
    }

    @Test
    void 검증_실패는_400과_실패한_필드_전부() throws Exception {
        mockMvc.perform(post("/api/v1/user-books").header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookId\":6,\"rating\":9,\"content\":\"짧음\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.fields.length()").value(2))
                .andExpect(jsonPath("$.fields[?(@.field == 'rating')].reason").value("별점은 1~5점입니다."));
        verifyNoInteractions(userBookService);
    }

    @Test
    void 쿼리_파라미터_범위_밖은_400() throws Exception {
        mockMvc.perform(get("/api/v1/books?size=101").header("Authorization", bearer()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.message").value("size는 1~100 사이여야 합니다."));
    }

    @Test
    void 읽을_수_없는_요청은_400() throws Exception {
        mockMvc.perform(post("/api/v1/user-books").header("Authorization", bearer())
                        .contentType(MediaType.APPLICATION_JSON).content("{ 잘못된 JSON"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.fields").doesNotExist());

        mockMvc.perform(get("/api/v1/books/abc").header("Authorization", bearer()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        mockMvc.perform(post("/api/v1/user-books").header("Authorization", bearer())
                        .contentType(MediaType.TEXT_PLAIN).content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    void 없는_주소는_404_틀린_메서드는_405() throws Exception {
        mockMvc.perform(get("/api/v1/nothing").header("Authorization", bearer()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));

        mockMvc.perform(delete("/api/v1/books").header("Authorization", bearer()))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
    }

    @Test
    void 예상_못한_예외는_500이고_원인은_응답에_없음() throws Exception {
        when(userBookService.findById(7L, 1L)).thenThrow(new IllegalStateException("DB 비밀번호 노출"));

        mockMvc.perform(get("/api/v1/user-books/1").header("Authorization", bearer()))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value("서버 오류가 발생했습니다."));
    }
}
