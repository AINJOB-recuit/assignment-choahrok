package com.ainjob.approval;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class ApprovalApplicationTests {

	@Test
	void contextLoads() {
	}

}
