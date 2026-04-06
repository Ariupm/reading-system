package com.reading.system;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.reading.system.mapper")
public class ReadingSystemApplication {

	public static void main(String[] args) {
		SpringApplication.run(ReadingSystemApplication.class, args);
		System.out.println("=== 阅读系统启动成功 ===");
		System.out.println("访问地址: http://localhost:8080");
	}

}