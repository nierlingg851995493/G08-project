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
@Tag(name = "02 书目、馆藏与课程")
public class CatalogController {

  private final CatalogService service;

  @GetMapping("/books")
  @Operation(summary = "书目多条件分页查询")
  public Result<PageView<BookView>> books(
      @RequestParam(required = false) @Size(max = 100) String q,
      @RequestParam(required = false) @Positive Long categoryId,
      @RequestParam(required = false) @Pattern(regexp = "TEXTBOOK|GENERAL|") String kind,
      @RequestParam(required = false) @Positive Long courseId,
      @RequestParam(defaultValue = "1") @Min(1) @Max(100000) int page,
      @RequestParam(defaultValue = "12") @Min(1) @Max(100) int size) {
    return Result.ok(service.list(q, categoryId, kind, courseId, page, size));
  }

  @GetMapping("/books/{id}")
  @Operation(summary = "书目详情及可借副本数量")
  public Result<BookView> book(@PathVariable @Positive Long id) {
    return Result.ok(service.detail(id));
  }

  @PostMapping("/books")
  @Roles({"LIBRARIAN", "ADMIN"})
  @Operation(summary = "新增书目")
  public Result<Book> create(@Valid @RequestBody BookInput d) {
    return Result.ok(service.create(d));
  }

  @PutMapping("/books/{id}")
  @Roles({"LIBRARIAN", "ADMIN"})
  @Operation(summary = "更新书目信息")
  public Result<Book> update(@PathVariable @Positive Long id, @Valid @RequestBody BookInput d) {
    return Result.ok(service.update(id, d));
  }

  @PatchMapping("/books/{id}/availability")
  @Roles({"LIBRARIAN", "ADMIN"})
  @Operation(summary = "上架或下架书目")
  public Result<Void> enabled(@PathVariable @Positive Long id, @Valid @RequestBody Enabled d) {
    service.enabled(id, d.enabled());
    return Result.ok(null);
  }

  @GetMapping("/books/{id}/copies")
  @Operation(summary = "查看馆藏副本与位置")
  public Result<List<BookCopy>> copies(@PathVariable @Positive Long id) {
    return Result.ok(service.copies(id));
  }

  @PostMapping("/books/{id}/copies")
  @Roles({"LIBRARIAN", "ADMIN"})
  @Operation(summary = "登记实物副本")
  public Result<BookCopy> addCopy(
      @PathVariable @Positive Long id, @Valid @RequestBody CopyInput d) {
    return Result.ok(service.addCopy(id, d));
  }

  @PostMapping("/copies/{id}/retire")
  @Roles({"LIBRARIAN", "ADMIN"})
  @Operation(summary = "报废空闲副本")
  public Result<Void> retire(@PathVariable @Positive Long id) {
    service.retire(id);
    return Result.ok(null);
  }

  @PostMapping("/copies/{id}/repair-completion")
  @Roles({"LIBRARIAN", "ADMIN"})
  @Operation(summary = "完成副本维修")
  public Result<Void> repaired(@PathVariable @Positive Long id) {
    service.repaired(id);
    return Result.ok(null);
  }

  @GetMapping("/categories")
  @Operation(summary = "查询图书分类")
  public Result<List<Category>> categories() {
    return Result.ok(service.categories());
  }

  @PostMapping("/categories")
  @Roles({"ADMIN"})
  @Operation(summary = "新增图书分类")
  public Result<Category> addCategory(@Valid @RequestBody CategoryInput d) {
    return Result.ok(service.addCategory(d));
  }

  @PutMapping("/categories/{id}")
  @Roles({"ADMIN"})
  @Operation(summary = "更新图书分类")
  public Result<Void> updateCategory(
      @PathVariable @Positive Long id, @Valid @RequestBody CategoryInput d) {
    service.updateCategory(id, d);
    return Result.ok(null);
  }

  @GetMapping("/courses")
  @Operation(summary = "查询课程列表")
  public Result<List<Course>> courses() {
    return Result.ok(service.courses());
  }

  @PostMapping("/courses")
  @Roles({"LIBRARIAN", "ADMIN"})
  @Operation(summary = "新增课程")
  public Result<Course> addCourse(@Valid @RequestBody CourseInput d) {
    return Result.ok(service.addCourse(d));
  }

  @PostMapping("/courses/{id}/books")
  @Roles({"LIBRARIAN", "ADMIN"})
  @Operation(summary = "关联课程教材")
  public Result<Void> link(@PathVariable @Positive Long id, @Valid @RequestBody LinkBook d) {
    service.link(id, d.bookId());
    return Result.ok(null);
  }

  @DeleteMapping("/courses/{id}/books/{bookId}")
  @Roles({"LIBRARIAN", "ADMIN"})
  @Operation(summary = "解除课程教材关联")
  public Result<Void> unlink(@PathVariable @Positive Long id, @PathVariable @Positive Long bookId) {
    service.unlink(id, bookId);
    return Result.ok(null);
  }
}
