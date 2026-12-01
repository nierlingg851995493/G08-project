package edu.campus.shuxun.vo;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

public final class Views {
  public record UserView(
      Long id, String username, String displayName, String role, boolean enabled) {}

  public record LoginView(String token, String tokenType, long expiresIn, UserView user) {}

  public record PageView<T>(long total, int page, int size, List<T> records) {}

  @Data
  public static class BookView {
    private Long id;
    private Long categoryId;
    private String categoryName;
    private String isbn;
    private String title;
    private String author;
    private String publisher;
    private String edition;
    private String kind;
    private java.math.BigDecimal price;
    private String description;
    private Boolean enabled;
    private Integer totalCopies;
    private Integer availableCopies;
  }

  @Data
  public static class ReservationView {
    private Long id;
    private Long userId;
    private Long bookId;
    private Long copyId;
    private String displayName;
    private String title;
    private String barcode;
    private String status;
    private String note;
    private LocalDateTime pickupDeadline;
    private LocalDateTime createdAt;
    private LocalDateTime borrowedAt;
    private LocalDateTime dueAt;
    private LocalDateTime returnedAt;
    private Boolean overdue;
  }

  public record ReservationDetail(
      ReservationView reservation,
      List<edu.campus.shuxun.entity.StatusLog> timeline,
      List<edu.campus.shuxun.entity.Incident> incidents) {}
}
