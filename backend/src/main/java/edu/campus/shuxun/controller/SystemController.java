package edu.campus.shuxun.controller;

import edu.campus.shuxun.common.Result;
import edu.campus.shuxun.service.SystemService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
@Tag(name = "06 系统状态与规则")
public class SystemController {
  private final SystemService service;

  @GetMapping("/health")
  @SecurityRequirements
  @Operation(summary = "数据库连通性健康检查")
  public ResponseEntity<Result<Map<String, String>>> health() {
    if (service.databaseReady()) {
      return ResponseEntity.ok(Result.ok(Map.of("status", "UP", "database", "UP")));
    }
    return ResponseEntity.status(503)
        .body(new Result<>("UNAVAILABLE", "服务未就绪", Map.of("status", "DOWN", "database", "DOWN")));
  }

  @GetMapping("/rules")
  @Operation(summary = "查看当前借阅规则")
  public Result<Map<String, Object>> rules() {
    return Result.ok(service.rules());
  }
}
