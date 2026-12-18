package edu.campus.shuxun.controller;

import edu.campus.shuxun.common.*;
import edu.campus.shuxun.dto.Requests.*;
import edu.campus.shuxun.entity.*;
import edu.campus.shuxun.security.*;
import edu.campus.shuxun.service.*;
import edu.campus.shuxun.vo.Views.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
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
@RequestMapping("/api/auth")
@Tag(name = "01 认证与账户")
public class AuthController {

  private final AuthService service;

  @PostMapping("/register")
  @SecurityRequirements
  @Operation(summary = "注册学生账号")
  public Result<UserView> register(@Valid @RequestBody Register d) {
    return Result.ok(service.register(d));
  }

  @PostMapping("/login")
  @SecurityRequirements
  @Operation(summary = "登录获取 JWT")
  public Result<LoginView> login(@Valid @RequestBody Login d) {
    return Result.ok(service.login(d));
  }

  @GetMapping("/me")
  @Operation(summary = "获取当前用户")
  public Result<UserView> me() {
    return Result.ok(AuthService.view(CurrentUser.get()));
  }

  @PutMapping("/password")
  @Operation(summary = "修改密码并使旧凭证失效")
  public Result<Void> password(@Valid @RequestBody Password d) {
    service.password(d);
    return Result.ok(null);
  }

  @PostMapping("/logout")
  @Operation(summary = "退出并使该用户全部旧凭证失效")
  public Result<Void> logout() {
    service.logout();
    return Result.ok(null);
  }
}
