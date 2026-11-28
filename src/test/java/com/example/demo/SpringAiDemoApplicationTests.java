package com.example.demo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Dummy key: these tests never call Claude, they only check wiring and the tools.
@SpringBootTest(properties = "spring.ai.anthropic.api-key=test-key")
class SpringAiDemoApplicationTests {

	@Test
	void contextLoads() {
	}

	@Test
	void toolsWork() {
		DemoTools tools = new DemoTools();
		assertThat(tools.add(2, 3)).isEqualTo(5);
		assertThat(tools.currentTime("Asia/Tokyo")).endsWith("[Asia/Tokyo]");
	}

}
