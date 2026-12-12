package edu.campus.shuxun.config;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** 业务校验和前端借阅须知共用这组配置。无效的期限或金额在启动时直接报错。 */
@Validated
@ConfigurationProperties("app")
public record LoanRules(
    @Positive int pickupHours,
    @Positive int borrowDays,
    @Positive int maxActive,
    @NotNull @PositiveOrZero @Digits(integer = 5, fraction = 2) BigDecimal overdueDailyFee) {}
