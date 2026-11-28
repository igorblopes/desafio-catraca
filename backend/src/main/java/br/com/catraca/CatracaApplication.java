package br.com.catraca;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Ponto de entrada do monólito modular do Catraca (ADR-001).
 *
 * <p>Os módulos de negócio são pacotes filhos deste pacote; a organização e as
 * dependências permitidas estão em {@code docs/architecture.md} §10 e
 * {@code docs/development/conventions.md}.
 */
@SpringBootApplication
public class CatracaApplication {

    public static void main(String[] args) {
        SpringApplication.run(CatracaApplication.class, args);
    }
}
