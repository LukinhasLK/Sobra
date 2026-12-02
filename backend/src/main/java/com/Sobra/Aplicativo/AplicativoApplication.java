package com.Sobra.Aplicativo;

import com.Sobra.Aplicativo.config.UrlBanco;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AplicativoApplication {

	public static void main(String[] args) {
		SpringApplication app = new SpringApplication(AplicativoApplication.class);
		// Converte DATABASE_URL (formato do Render) em SOBRA_DB_*; variáveis definidas à mão têm prioridade.
		app.setDefaultProperties(UrlBanco.propriedades(System.getenv()));
		app.run(args);
	}

}
