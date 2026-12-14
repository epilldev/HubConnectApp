package com.felipe.hubConnectApp;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/** Verifica se o contexto do Spring sobe com a configuração padrão, sem o perfil de testes. */
@SpringBootTest
class HubConnectAppApplicationTests {

	/** Falha se algum bean ou configuração impedir a aplicação de iniciar. */
	@Test
	void contextLoads() {
	}

}
