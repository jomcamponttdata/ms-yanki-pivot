package com.pivot.banking.yanki;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Starts the Yanki mobile wallet microservice. */
@SpringBootApplication
public class YankiServiceApplication {

  /** Boots the Spring application context. */
  public static void main(String[] args) {
    SpringApplication.run(YankiServiceApplication.class, args);
  }
}
