package com.kc.kc_project;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@EnableCaching
@SpringBootApplication
public class KcProjectApplication {

	public static void main(String[] args) {
		SpringApplication.run(KcProjectApplication.class, args);
	}

}
