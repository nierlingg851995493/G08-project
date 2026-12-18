package edu.campus.shuxun.controller;

import edu.campus.shuxun.common.*;
import edu.campus.shuxun.dto.Requests.*;
import edu.campus.shuxun.entity.*;
import edu.campus.shuxun.security.*;
import edu.campus.shuxun.service.*;
import edu.campus.shuxun.vo.Views.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
@RequiredArgsConstructor
@RequestMapping("/api")
@Tag(name = "03 预约与借还流程")
public class CirculationController {

  private final CirculationService service;

  @GetMapping("/reservations")
  @Operation(
      summary = "关联查询预约、书目、学生与借阅信息",
      description = "q 可输入书名、读者名、实物条码或 SX- 单号。overdue 与 unresolved 分别筛选逾期借阅和待处理异常。学生只可见本人单据。")
  public Result<PageView<ReservationView>> list(
      @RequestParam(required = false)
          @Pattern(
              regexp =
                  "PENDING|READY|BORROWED|RETURNED|ARCHIVED|REJECTED|CANCELLED|EXPIRED|LOST_PENDING|")
          String status,
      @RequestParam(required = false) @Size(max = 100) String q,
      @RequestParam(defaultValue = "false") boolean overdue,
      @RequestParam(defaultValue = "false") boolean unresolved,
      @RequestParam(defaultValue = "1") @Min(1) @Max(100000) int page,
      @RequestParam(defaultValue = "12") @Min(1) @Max(100) int size) {
    return Result.ok(service.list(status, q, overdue, unresolved, page, size));
  }

  @GetMapping("/reservations/summary")
  @Operation(summary = "按登录身份统计待办单量", description = "学生只统计本人。逾期是借阅中的子集，待处理异常按预约单去重。")
  public Result<QueueSummary> summary() {
    return Result.ok(service.summary());
  }

  @GetMapping("/reservations/{id}")
  @Operation(summary = "预约详情、状态时间线与异常记录")
  public Result<ReservationDetail> detail(@PathVariable @Positive Long id) {
    return Result.ok(service.detail(id));
  }

  @PostMapping("/reservations")
  @Roles({"STUDENT"})
  @Operation(summary = "提交预约（支持幂等键）")
  public Result<Reservation> reserve(
      @Valid @RequestBody Reserve d, @RequestHeader("Idempotency-Key") String key) {
    return Result.ok(service.create(d, key));
  }

  @PostMapping("/reservations/{id}/approval")
  @Roles({"LIBRARIAN", "ADMIN"})
  @Operation(summary = "审核通过并占用副本")
  public Result<Void> approve(@PathVariable @Positive Long id) {
    service.approve(id);
    return Result.ok(null);
  }

  @PostMapping("/reservations/{id}/rejection")
  @Roles({"LIBRARIAN", "ADMIN"})
  @Operation(summary = "驳回申请并记录原因")
  public Result<Void> reject(@PathVariable @Positive Long id, @Valid @RequestBody Remark d) {
    service.reject(id, d.remark());
    return Result.ok(null);
  }

  @PostMapping("/reservations/{id}/cancellation")
  @Operation(summary = "取消待审核或待领取预约")
  public Result<Void> cancel(@PathVariable @Positive Long id, @Valid @RequestBody Remark d) {
    service.cancel(id, d.remark());
    return Result.ok(null);
  }

  @PostMapping("/reservations/{id}/checkout")
  @Roles({"LIBRARIAN", "ADMIN"})
  @Operation(summary = "现场确认借出并创建借阅记录")
  public Result<Void> checkout(@PathVariable @Positive Long id) {
    service.checkout(id);
    return Result.ok(null);
  }

  @PostMapping("/reservations/{id}/return")
  @Roles({"LIBRARIAN", "ADMIN"})
  @Operation(summary = "归还验收并计算模拟逾期处罚")
  public Result<Void> returnBook(@PathVariable @Positive Long id) {
    service.returnBook(id);
    return Result.ok(null);
  }

  @PostMapping("/reservations/{id}/archive")
  @Roles({"LIBRARIAN", "ADMIN"})
  @Operation(summary = "异常已处理后归档业务单")
  public Result<Void> archive(@PathVariable @Positive Long id) {
    service.archive(id);
    return Result.ok(null);
  }

  @PostMapping("/reservations/{id}/incidents")
  @Operation(summary = "登记遗失或损坏异常")
  public Result<Incident> incident(
      @PathVariable @Positive Long id, @Valid @RequestBody IncidentInput d) {
    return Result.ok(service.report(id, d));
  }

  @PostMapping("/incidents/{id}/resolution")
  @Roles({"LIBRARIAN", "ADMIN"})
  @Operation(summary = "登记异常处理结果（模拟处罚与赔偿）")
  public Result<Void> resolve(@PathVariable @Positive Long id, @Valid @RequestBody Resolution d) {
    service.resolve(id, d.remark());
    return Result.ok(null);
  }
}
