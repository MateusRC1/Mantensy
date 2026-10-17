package br.com.autocare.autocare;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "autocare.jwt.secret=segredo-exclusivo-para-testes-0123456789")
class AutocareApplicationTests {

	@Test
	void contextLoads() {
	}

}
