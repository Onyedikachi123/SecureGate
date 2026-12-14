package com.javapratice.securegate;

import org.springframework.boot.SpringApplication;

public class TestSecuregateApplication {

	public static void main(String[] args) {
		SpringApplication.from(SecuregateApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
