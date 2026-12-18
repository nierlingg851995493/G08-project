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
@RequestMapping("/api/statistics")
@Roles({"LIBRARIAN", "ADMIN"})
@Tag(name = "05 借阅统计")
public class StatisticsController {

  private final StatisticsService service;

  @GetMapping("/overview")
  @Operation(summary = "实时业务概览")
  public Result<Map<String, Object>> overview() {
    return Result.ok(service.overview());
  }

  @GetMapping("/trend")
  @Operation(summary = "按日聚合借阅趋势")
  public Result<List<Map<String, Object>>> trend(
      @RequestParam java.time.LocalDate start, @RequestParam java.time.LocalDate end) {
    return Result.ok(service.trend(start, end));
  }

  @GetMapping("/popular")
  @Operation(summary = "统计期间热门书目")
  public Result<List<Map<String, Object>>> popular(
      @RequestParam java.time.LocalDate start, @RequestParam java.time.LocalDate end) {
    return Result.ok(service.popular(start, end));
  }

  @GetMapping("/turnover")
  @Operation(
      summary = "分教材、普通图书与全馆计算借阅周转率",
      description = "起止日期均计入，最长两年。期间借出次数除以当前有效馆藏册数，分母为零时周转率为 null。")
  public Result<TurnoverView> turnover(
      @RequestParam java.time.LocalDate start, @RequestParam java.time.LocalDate end) {
    return Result.ok(service.turnover(start, end));
  }
}
