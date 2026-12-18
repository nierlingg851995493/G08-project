package edu.campus.shuxun.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

@Data
@TableName("book")
public class Book {
  @TableId(type = IdType.AUTO)
  private Long id;

  private Long categoryId;
  private String isbn;
  private String title;
  private String author;
  private String publisher;
  private String edition;
  private String kind;
  private java.math.BigDecimal price;
  private String description;
  private Boolean enabled;
}
