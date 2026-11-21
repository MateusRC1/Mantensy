package br.com.mantensy.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(FotoVeiculoProperties.class)
public class ConfiguracaoFotoVeiculo {
}
