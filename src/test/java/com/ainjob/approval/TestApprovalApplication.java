package com.ainjob.approval;

import org.springframework.boot.SpringApplication;

public class TestApprovalApplication {

	public static void main(String[] args) {
		SpringApplication.from(ApprovalApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
