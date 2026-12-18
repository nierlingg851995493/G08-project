package edu.campus.shuxun.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public final class Requests {
  private Requests() {}

  public record Register(
      @NotBlank @Pattern(regexp = "[A-Za-z0-9_]{4,32}") String username,
      @NotBlank @Size(min = 10, max = 64) String password,
      @NotBlank @Size(max = 40) String displayName) {}

  public record Login(
      @NotBlank @Size(max = 32) String username, @NotBlank @Size(max = 64) String password) {}

  public record Password(
      @NotBlank @Size(max = 64) String oldPassword,
      @NotBlank @Size(min = 10, max = 64) String newPassword) {}

  public record BookInput(
      @NotNull @Positive Long categoryId,
      @NotBlank @Size(max = 20) String isbn,
      @NotBlank @Size(max = 150) String title,
      @NotBlank @Size(max = 80) String author,
      @NotBlank @Size(max = 80) String publisher,
      @NotBlank @Size(max = 40) String edition,
      @NotBlank @Pattern(regexp = "TEXTBOOK|GENERAL") String kind,
      @NotNull @DecimalMin("0.00") @DecimalMax("99999.99") @Digits(integer = 5, fraction = 2)
          BigDecimal price,
      @Size(max = 1000) String description) {}

  public record CopyInput(
      @NotBlank @Size(max = 40) String barcode, @NotBlank @Size(max = 80) String location) {}

  public record CategoryInput(@NotBlank @Size(max = 40) String name) {}

  public record CourseInput(
      @NotBlank @Size(max = 30) String code,
      @NotBlank @Size(max = 80) String name,
      @NotBlank @Size(max = 80) String major,
      @NotBlank @Size(max = 30) String semester) {}

  public record LinkBook(@NotNull @Positive Long bookId) {}

  public record Reserve(@NotNull @Positive Long bookId, @Size(max = 300) String note) {}

  public record Remark(@NotBlank @Size(max = 300) String remark) {}

  public record IncidentInput(
      @NotBlank @Pattern(regexp = "LOST|DAMAGE") String type,
      @NotBlank @Size(max = 300) String reason) {}

  public record Resolution(@NotBlank @Size(max = 300) String remark) {}

  public record UserAccess(
      @NotBlank @Pattern(regexp = "STUDENT|LIBRARIAN|ADMIN") String role,
      @NotNull Boolean enabled) {}

  public record Enabled(@NotNull Boolean enabled) {}
}
