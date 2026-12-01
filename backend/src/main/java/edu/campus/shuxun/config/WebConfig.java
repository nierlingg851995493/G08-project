package edu.campus.shuxun.config;

import edu.campus.shuxun.security.AuthInterceptor;
import io.swagger.v3.oas.models.*;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.*;
import java.time.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.servlet.config.annotation.*;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {
  private final AuthInterceptor auth;

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry
        .addInterceptor(auth)
        .addPathPatterns("/api/**")
        .excludePathPatterns("/api/health", "/api/auth/login", "/api/auth/register");
  }

  @Bean
  public BCryptPasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(10);
  }

  @Bean
  public Clock clock() {
    return Clock.system(ZoneId.of("Asia/Shanghai"));
  }

  @Bean
  public OpenAPI openAPI() {
    return new OpenAPI()
        .info(
            new Info()
                .title("书循 · 校园教材与图书借阅预约平台")
                .version("1.0.0")
                .description("全部数据为模拟数据。正常流程：待审核→待领取→借阅中→已归还→已归档。"))
        .components(
            new Components()
                .addSecuritySchemes(
                    "BearerAuth",
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
        .addSecurityItem(new SecurityRequirement().addList("BearerAuth"));
  }
}
