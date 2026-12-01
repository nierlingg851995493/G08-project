package edu.campus.shuxun.controller;

import edu.campus.shuxun.common.*;
import edu.campus.shuxun.dto.Requests.*;
import edu.campus.shuxun.entity.*;
import edu.campus.shuxun.security.*;
import edu.campus.shuxun.service.*;
import edu.campus.shuxun.vo.Views.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/api")
@Tag(name = "06 系统状态与规则")
public class SystemController {

  private final org.springframework.jdbc.core.JdbcTemplate jdbc;

  @org.springframework.beans.factory.annotation.Value("${app.pickup-hours}")
  private int pickupHours;

  @org.springframework.beans.factory.annotation.Value("${app.borrow-days}")
  private int borrowDays;

  @org.springframework.beans.factory.annotation.Value("${app.max-active}")
  private int maxActive;

  @org.springframework.beans.factory.annotation.Value("${app.overdue-daily-fee}")
  private java.math.BigDecimal dailyFee;

  @GetMapping("/health")
  @Operation(summary = "数据库连通性健康检查")
  public org.springframework.http.ResponseEntity<Result<Map<String, String>>> health() {
    try {
      jdbc.queryForObject("SELECT 1", Integer.class);
      return org.springframework.http.ResponseEntity.ok(
          Result.ok(Map.of("status", "UP", "database", "UP")));
    } catch (Exception e) {
      return org.springframework.http.ResponseEntity.status(503)
          .body(new Result<>("UNAVAILABLE", "服务未就绪", Map.of("status", "DOWN")));
    }
  }

  @GetMapping("/rules")
  @Operation(summary = "查看当前借阅规则")
  public Result<Map<String, Object>> rules() {
    return Result.ok(
        Map.of(
            "pickupHours",
            pickupHours,
            "borrowDays",
            borrowDays,
            "maxActive",
            maxActive,
            "overdueDailyFee",
            dailyFee,
            "lostCompensation",
            "按书目定价模拟登记",
            "damageCompensation",
            "按书目定价20%模拟登记",
            "payment",
            "无真实支付"));
  }
}
