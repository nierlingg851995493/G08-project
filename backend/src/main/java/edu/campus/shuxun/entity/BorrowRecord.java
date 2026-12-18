package edu.campus.shuxun.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("borrow_record")
public class BorrowRecord {
  @TableId(type = IdType.AUTO)
  private Long id;

  private Long reservationId;
  private Long copyId;
  private Long userId;
  private java.time.LocalDateTime borrowedAt;
  private java.time.LocalDateTime dueAt;
  private java.time.LocalDateTime returnedAt;
}
