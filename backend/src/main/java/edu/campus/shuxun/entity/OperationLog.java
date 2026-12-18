package edu.campus.shuxun.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("operation_log")
public class OperationLog {
  @TableId(type = IdType.AUTO)
  private Long id;

  private Long operatorId;
  private String action;
  private String targetType;
  private Long targetId;
  private String remark;
  private java.time.LocalDateTime createdAt;
}
