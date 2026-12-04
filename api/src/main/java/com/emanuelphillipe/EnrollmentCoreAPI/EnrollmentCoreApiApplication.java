package com.emanuelphillipe.EnrollmentCoreAPI;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

@SpringBootApplication(
  exclude = org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration.class
)
@EnableMongoRepositories
public class EnrollmentCoreApiApplication {

  public static void main(String[] args) {
    SpringApplication.run(EnrollmentCoreApiApplication.class, args);
  }
}
