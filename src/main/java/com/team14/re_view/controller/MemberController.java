package com.team14.re_view.controller;

import com.team14.re_view.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;
import com.team14.re_view.dto.auth.SignupRequest;
import com.team14.re_view.dto.auth.SignupResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.team14.re_view.dto.MemberProfileResponse;
import com.team14.re_view.dto.MyInfoResponse;
import com.team14.re_view.dto.UserBookResponse;
import java.util.List;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import com.team14.re_view.dto.auth.LoginRequest;
import com.team14.re_view.dto.auth.LoginResponse;
import com.team14.re_view.dto.auth.ReissueRequest;
import com.team14.re_view.dto.auth.ReissueResponse;



@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class MemberController {
    private final MemberService memberService;
    @PostMapping("/auth/signup")
    public ResponseEntity<SignupResponse> signup(@Valid @RequestBody SignupRequest request){
        SignupResponse response = memberService.signup(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/auth/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = memberService.login(request);
        return ResponseEntity.ok(response);
    }
    @PostMapping("/auth/reissue")
    public ResponseEntity<ReissueResponse> reissue(@Valid @RequestBody ReissueRequest request) {
        return ResponseEntity.ok(memberService.reissue(request));
    }

    @GetMapping("/members/me")
    public MyInfoResponse me(@AuthenticationPrincipal Long memberId) {
        return memberService.getMe(memberId);
    }

    @GetMapping("/members/{memberId}")
    public MemberProfileResponse profile(@PathVariable Long memberId) {
        return memberService.getProfile(memberId);
    }

    @GetMapping("/members/{memberId}/user-books")
    public List<UserBookResponse> userBooks(@PathVariable Long memberId) {
        return memberService.getUserBooks(memberId);
    }
}
