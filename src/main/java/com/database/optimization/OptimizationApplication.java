package com.database.optimization;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class OptimizationApplication {

	public static void main(String[] args) {
		SpringApplication.run(OptimizationApplication.class, args);
	}

}
