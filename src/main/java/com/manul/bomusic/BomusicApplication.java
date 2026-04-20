package com.manul.bomusic;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class BomusicApplication {

	public static void main(String[] args) {
		SpringApplication.run(BomusicApplication.class, args);
	}

}
