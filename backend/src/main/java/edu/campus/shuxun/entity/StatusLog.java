package edu.campus.shuxun.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("status_log")
public class StatusLog {
  @TableId(type = IdType.AUTO)
  private Long id;

  private Long reservationId;
  private String fromStatus;
  private String toStatus;
  private Long operatorId;
  private String remark;
  private java.time.LocalDateTime createdAt;
}
