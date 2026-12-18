package edu.campus.shuxun.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("course_book")
public class CourseBook {
  @TableId(type = IdType.AUTO)
  private Long id;

  private Long courseId;
  private Long bookId;
}
