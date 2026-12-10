package com.example.sitetoday;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
@Tag("integration")
@Tag("database")
@DisplayName("애플리케이션 시작")
class SitetodayApplicationTests {

	@DisplayName("스프링 컨텍스트를 시작한다")
	@Test
	void contextLoads() {
	}

}
