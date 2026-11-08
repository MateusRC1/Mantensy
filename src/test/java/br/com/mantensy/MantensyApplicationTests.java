package br.com.mantensy;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"mantensy.jwt.secret=segredo-exclusivo-para-testes-0123456789",
		"mantensy.autorizacao-oficina.codigo-secret=segredo-exclusivo-para-testes-autorizacao"
})
class MantensyApplicationTests {

	@Test
	void contextLoads() {
	}

}
