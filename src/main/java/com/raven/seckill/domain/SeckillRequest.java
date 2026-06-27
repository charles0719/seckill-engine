package com.raven.seckill.domain;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record SeckillRequest(
        @NotNull Long userId,
        @NotBlank String requestId,
        @NotBlank String pathToken,
        @NotBlank String verifyCode
) {
}
