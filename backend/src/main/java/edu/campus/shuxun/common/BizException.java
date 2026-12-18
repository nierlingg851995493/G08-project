package edu.campus.shuxun.common;

public class BizException extends RuntimeException {
  public final int status;
  public final String code;

  public BizException(int status, String code, String message) {
    super(message);
    this.status = status;
    this.code = code;
  }

  public static BizException conflict(String message) {
    return new BizException(409, "BUSINESS_CONFLICT", message);
  }

  public static BizException notFound() {
    return new BizException(404, "NOT_FOUND", "记录不存在");
  }

  public static BizException forbidden() {
    return new BizException(403, "FORBIDDEN", "无权执行此操作");
  }
}
