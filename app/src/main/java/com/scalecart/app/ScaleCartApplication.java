package com.scalecart.app;
import org.springframework.boot.SpringApplication; import org.springframework.boot.autoconfigure.SpringBootApplication; import org.springframework.boot.persistence.autoconfigure.EntityScan; import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
@SpringBootApplication(scanBasePackages="com.scalecart") @EntityScan("com.scalecart") @EnableJpaRepositories("com.scalecart") public class ScaleCartApplication{public static void main(String[] args){SpringApplication.run(ScaleCartApplication.class,args);}}
