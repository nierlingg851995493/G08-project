package edu.campus.shuxun.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("course")
public class Course {
  @TableId(type = IdType.AUTO)
  private Long id;

  private String code;
  private String name;
  private String major;
  private String semester;
}
