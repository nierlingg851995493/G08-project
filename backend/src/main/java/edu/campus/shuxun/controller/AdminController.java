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
@RequestMapping("/api/admin")
@Roles({"ADMIN"})
@Tag(name = "04 用户与审计管理")
public class AdminController {

  private final AdminService service;

  @GetMapping("/users")
  @Operation(summary = "分页查询用户（不含密码哈希）")
  public Result<PageView<UserView>> users(
      @RequestParam(required = false) @Size(max = 32) String q,
      @RequestParam(defaultValue = "1") @Min(1) @Max(100000) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    return Result.ok(service.users(q, page, size));
  }

  @PatchMapping("/users/{id}/access")
  @Operation(summary = "修改用户角色或账号状态")
  public Result<Void> access(@PathVariable @Positive Long id, @Valid @RequestBody UserAccess d) {
    service.access(id, d);
    return Result.ok(null);
  }

  @GetMapping("/operation-logs")
  @Operation(summary = "分页查询关键操作日志")
  public Result<PageView<OperationLog>> logs(
      @RequestParam(defaultValue = "1") @Min(1) @Max(100000) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    return Result.ok(service.logs(page, size));
  }
}
