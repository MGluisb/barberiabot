package com.araujo.barberiabot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class BarberiabotApplication {

	public static void main(String[] args) {
		SpringApplication.run(BarberiabotApplication.class, args);
	}

}
