package com.realburn2.real2.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SignupRequest(
        @NotNull(message = "아이디를 입력해 주세요.")
        @Pattern(regexp = "[a-z0-9]{4,30}", message = "아이디는 영문 소문자와 숫자 4~30자로 입력해 주세요.")
        String username,

        // BCrypt는 72바이트까지만 비교한다.
        @NotNull(message = "비밀번호를 입력해 주세요.")
        @Pattern(regexp = "[\\x21-\\x7E]*", message = "비밀번호는 영문, 숫자, 기호로 입력해 주세요.")
        @Size(min = 8, max = 72, message = "비밀번호는 8~72자로 입력해 주세요.")
        String password) {
}
