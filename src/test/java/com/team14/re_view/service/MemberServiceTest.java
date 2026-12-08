package com.team14.re_view.service;

import com.team14.re_view.config.JwtConfig;
import com.team14.re_view.domain.Member;
import com.team14.re_view.dto.auth.LoginRequest;
import com.team14.re_view.dto.auth.LoginResponse;
import com.team14.re_view.dto.auth.ReissueRequest;
import com.team14.re_view.dto.auth.SignupRequest;
import com.team14.re_view.dto.MemberProfileResponse;
import com.team14.re_view.dto.MyInfoResponse;
import com.team14.re_view.dto.ReadingSummaryResponse;
import com.team14.re_view.repository.MemberRepository;
import com.team14.re_view.repository.UserBookRepository;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKey;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MemberServiceTest {
    JwtConfig jwtConfig = new JwtConfig();
    SecretKey key = jwtConfig.jwtSigningKey("MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=");
    BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    MemberRepository repository = mock(MemberRepository.class);
    UserBookRepository userBookRepository = mock(UserBookRepository.class);
    UserBookService userBookService = mock(UserBookService.class);
    MemberService service = new MemberService(repository, encoder, jwtConfig.jwtEncoder(key), jwtConfig.jwtDecoder(key),
            userBookRepository, userBookService);

    LoginResponse login() {
        Member member = new Member(1L, "reader@example.com", encoder.encode("bookLover123"));
        when(repository.findByEmail("reader@example.com")).thenReturn(Optional.of(member));
        when(repository.existsById(1L)).thenReturn(true);
        return service.login(new LoginRequest(" Reader@Example.com ", "bookLover123"));
    }

    void assertUnauthorized(String token) {
        assertThatThrownBy(() -> service.reissue(new ReissueRequest(token)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void 리프레시_토큰으로만_재발급된다() {
        LoginResponse tokens = login();

        assertThat(service.reissue(new ReissueRequest(tokens.refreshToken())).accessToken()).isNotBlank();
        assertUnauthorized(tokens.accessToken());
    }

    @Test
    void 다른_키로_서명한_토큰은_거부된다() {
        String forged = login().refreshToken();
        SecretKey otherKey = jwtConfig.jwtSigningKey("ZmVkY2JhOTg3NjU0MzIxMGZlZGNiYTk4NzY1NDMyMTA=");
        service = new MemberService(repository, encoder, jwtConfig.jwtEncoder(otherKey), jwtConfig.jwtDecoder(otherKey),
                userBookRepository, userBookService);

        assertUnauthorized(forged);
    }

    @Test
    void 비밀번호가_틀리면_401() {
        when(repository.findByEmail("reader@example.com"))
                .thenReturn(Optional.of(new Member(1L, "reader@example.com", encoder.encode("bookLover123"))));

        assertThatThrownBy(() -> service.login(new LoginRequest("reader@example.com", "wrong1234")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }

    @Test
    void 동시_가입으로_UNIQUE_제약에_걸리면_409() {
        when(repository.existsByEmail("reader@example.com")).thenReturn(false);
        when(repository.save(any())).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThatThrownBy(() -> service.signup(new SignupRequest("Reader@Example.com", "bookLover123")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.CONFLICT));
    }

    @Test
    void 짧은_JWT_SECRET은_시작할_때_거부된다() {
        assertThatThrownBy(() -> jwtConfig.jwtSigningKey("bXlzZWNyZXQ="))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void 이메일은_앞_3글자만_보이고_3글자_이하면_첫_글자만() {
        assertThat(MemberProfileResponse.mask("reader@example.com")).isEqualTo("rea***");
        assertThat(MemberProfileResponse.mask("abcd@example.com")).isEqualTo("abc***");
        assertThat(MemberProfileResponse.mask("abc@example.com")).isEqualTo("a***");
        assertThat(MemberProfileResponse.mask("a@example.com")).isEqualTo("a***");
    }

    @Test
    void 내_정보는_이메일과_상태별_권수_프로필은_가린_이름() {
        ReadingSummaryResponse summary = new ReadingSummaryResponse(5L, 2L, 12L);
        when(repository.findById(1L)).thenReturn(Optional.of(new Member(1L, "reader@example.com", "x")));
        when(userBookRepository.countByReadingStatus(1L)).thenReturn(summary);

        MyInfoResponse me = service.getMe(1L);
        MemberProfileResponse profile = service.getProfile(1L);

        assertThat(me).isEqualTo(new MyInfoResponse(1L, "reader@example.com", summary));
        assertThat(profile).isEqualTo(new MemberProfileResponse(1L, "rea***", summary));
    }

    @Test
    void 없는_회원은_내_정보_401_프로필과_서재_404() {
        when(repository.findById(9L)).thenReturn(Optional.empty());
        when(repository.existsById(9L)).thenReturn(false);

        assertThatThrownBy(() -> service.getMe(9L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED));
        assertThatThrownBy(() -> service.getProfile(9L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        assertThatThrownBy(() -> service.getUserBooks(9L))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
        verify(userBookService, never()).findAll(any());
    }
}
