package edu.campus.shuxun.security;

import edu.campus.shuxun.common.BizException;
import edu.campus.shuxun.entity.User;
import edu.campus.shuxun.mapper.UserMapper;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.*;
import java.util.Arrays;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
@RequiredArgsConstructor
public class AuthInterceptor implements HandlerInterceptor {
  private final JwtService jwt;
  private final UserMapper users;

  @Override
  public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
    CurrentUser.clear();
    String value = req.getHeader("Authorization");
    if (value == null || !value.startsWith("Bearer "))
      throw new BizException(401, "UNAUTHENTICATED", "需要 Bearer Token");
    Claims claims;
    try {
      claims = jwt.parse(value.substring(7));
    } catch (Exception e) {
      throw new BizException(401, "TOKEN_INVALID", "登录已失效，请重新登录");
    }
    User user;
    try {
      user = users.selectById(Long.valueOf(claims.getSubject()));
    } catch (NumberFormatException e) {
      throw new BizException(401, "TOKEN_INVALID", "登录已失效");
    }
    if (user == null
        || !Boolean.TRUE.equals(user.getEnabled())
        || !user.getTokenVersion().equals(claims.get("ver", Integer.class)))
      throw new BizException(401, "TOKEN_INVALID", "账号或登录状态已失效");
    if (handler instanceof HandlerMethod method) {
      Roles roles = method.getMethodAnnotation(Roles.class);
      if (roles == null) roles = method.getBeanType().getAnnotation(Roles.class);
      if (roles != null && !Arrays.asList(roles.value()).contains(user.getRole()))
        throw BizException.forbidden();
    }
    CurrentUser.set(user);
    return true;
  }

  @Override
  public void afterCompletion(
      HttpServletRequest req, HttpServletResponse res, Object handler, Exception ex) {
    CurrentUser.clear();
  }
}
