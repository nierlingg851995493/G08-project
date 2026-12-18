package edu.campus.shuxun;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@org.springframework.boot.context.properties.ConfigurationPropertiesScan
@EnableScheduling
@MapperScan("edu.campus.shuxun.mapper")
public class ShuxunApplication {
  public static void main(String[] args) {
    SpringApplication.run(ShuxunApplication.class, args);
  }
}
