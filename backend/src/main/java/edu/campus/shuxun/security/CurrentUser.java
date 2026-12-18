package edu.campus.shuxun.security;

import edu.campus.shuxun.common.BizException;
import edu.campus.shuxun.entity.User;

public final class CurrentUser {
  private static final ThreadLocal<User> LOCAL = new ThreadLocal<>();

  public static void set(User u) {
    LOCAL.set(u);
  }

  public static void clear() {
    LOCAL.remove();
  }

  public static User get() {
    User u = LOCAL.get();
    if (u == null) throw new BizException(401, "UNAUTHENTICATED", "请先登录");
    return u;
  }

  public static Long id() {
    return get().getId();
  }

  public static boolean student() {
    return "STUDENT".equals(get().getRole());
  }

  public static void owner(Long id) {
    if (student() && !id.equals(id())) throw BizException.forbidden();
  }
}
