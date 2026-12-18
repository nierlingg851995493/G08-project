package edu.campus.shuxun.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("reservation")
public class Reservation {
  @TableId(type = IdType.AUTO)
  private Long id;

  private Long userId;
  private Long bookId;
  private Long copyId;
  private String status;
  private String requestKey;
  private String note;
  private java.time.LocalDateTime pickupDeadline;
  private java.time.LocalDateTime createdAt;
  private java.time.LocalDateTime updatedAt;
}
