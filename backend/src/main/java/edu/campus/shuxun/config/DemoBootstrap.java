package edu.campus.shuxun.config;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import edu.campus.shuxun.entity.User;
import edu.campus.shuxun.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DemoBootstrap implements ApplicationRunner {
  private final UserMapper users;
  private final BCryptPasswordEncoder encoder;
  private final String password;

  public DemoBootstrap(
      UserMapper users,
      BCryptPasswordEncoder encoder,
      @Value("${app.demo-password:}") String password) {
    this.users = users;
    this.encoder = encoder;
    this.password = password;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (password.isBlank()) return;
    if (password.length() < 10
        || password.length() > 64
        || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
      throw new IllegalArgumentException(
          "DEMO_PASSWORD must contain 10..64 characters and at most 72 UTF-8 bytes");
    // 只更新尚未初始化的行。并发启动时，后到的实例不会覆盖已设置的密码。
    users.update(
        null,
        new UpdateWrapper<User>()
            .eq("password_hash", "UNINITIALIZED")
            .set("password_hash", encoder.encode(password)));
  }
}
