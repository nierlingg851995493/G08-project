package edu.campus.shuxun.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("book_category")
public class Category {
  @TableId(type = IdType.AUTO)
  private Long id;

  private String name;
}
