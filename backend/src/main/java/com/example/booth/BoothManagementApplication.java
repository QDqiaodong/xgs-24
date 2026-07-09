package com.example.booth;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.example.booth.mapper")
public class BoothManagementApplication {
    public static void main(String[] args) {
        SpringApplication.run(BoothManagementApplication.class, args);
    }
}
