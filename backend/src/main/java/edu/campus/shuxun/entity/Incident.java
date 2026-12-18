package edu.campus.shuxun.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("incident_record")
public class Incident {
  @TableId(type = IdType.AUTO)
  private Long id;

  private Long reservationId;
  private String type;
  private String status;
  private java.math.BigDecimal amount;
  private String reason;
  private Long handlerId;
  private String resolution;
  private java.time.LocalDateTime createdAt;
  private java.time.LocalDateTime resolvedAt;
}
