package edu.sst.volunteershifthub;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.datasource.url=${VSH_TEST_DB_URL}")
class VolunteershifthubApplicationTests {

	@Test
	void contextLoads() {
	}

}
