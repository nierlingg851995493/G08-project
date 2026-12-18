package edu.campus.shuxun.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import edu.campus.shuxun.common.*;
import edu.campus.shuxun.dto.Requests.*;
import edu.campus.shuxun.entity.User;
import edu.campus.shuxun.mapper.*;
import edu.campus.shuxun.security.*;
import edu.campus.shuxun.vo.Views.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
  private final UserMapper users;
  private final BusinessMapper business;
  private final BCryptPasswordEncoder encoder;
  private final JwtService jwt;
  private final AuditService audit;

  public static UserView view(User u) {
    return new UserView(
        u.getId(),
        u.getUsername(),
        u.getDisplayName(),
        u.getRole(),
        Boolean.TRUE.equals(u.getEnabled()));
  }

  private void passwordLength(String value) {
    if (value.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
      throw new BizException(400, "PASSWORD_TOO_LONG", "密码的 UTF-8 编码长度不得超过72字节");
  }

  @Transactional
  public UserView register(Register d) {
    passwordLength(d.password());
    User u = new User();
    u.setUsername(d.username());
    u.setDisplayName(d.displayName());
    u.setPasswordHash(encoder.encode(d.password()));
    u.setRole("STUDENT");
    u.setEnabled(true);
    u.setTokenVersion(0);
    users.insert(u);
    audit.operation(u.getId(), "REGISTER", "user", u.getId(), "学生注册");
    return view(u);
  }

  public LoginView login(Login d) {
    passwordLength(d.password());
    User u = users.selectOne(new QueryWrapper<User>().eq("username", d.username()));
    if (u == null
        || !u.getEnabled()
        || !u.getPasswordHash().startsWith("$2")
        || !encoder.matches(d.password(), u.getPasswordHash()))
      throw new BizException(401, "LOGIN_FAILED", "账号或密码错误，或账号不可用");
    return new LoginView(jwt.issue(u), "Bearer", jwt.lifetime(), view(u));
  }

  @Transactional
  public void password(Password d) {
    passwordLength(d.oldPassword());
    passwordLength(d.newPassword());
    User u = business.lockUser(CurrentUser.id());
    if (!encoder.matches(d.oldPassword(), u.getPasswordHash()))
      throw new BizException(400, "PASSWORD_MISMATCH", "原密码不正确");
    u.setPasswordHash(encoder.encode(d.newPassword()));
    u.setTokenVersion(u.getTokenVersion() + 1);
    users.updateById(u);
    audit.operation(u.getId(), "CHANGE_PASSWORD", "user", u.getId(), "密码已更新，旧凭证失效");
  }

  @Transactional
  public void logout() {
    User u = business.lockUser(CurrentUser.id());
    u.setTokenVersion(u.getTokenVersion() + 1);
    users.updateById(u);
  }
}
