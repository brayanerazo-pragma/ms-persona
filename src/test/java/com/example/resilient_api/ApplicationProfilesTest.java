package com.example.resilient_api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class ApplicationProfilesTest {
    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer());

    @ParameterizedTest
    @CsvSource({"local, always", "dev, always", "staging, never", "prod, never", "unknown, never"})
    void configuraInicializacionSegunPerfil(String profile, String expected) {
        contextRunner.withPropertyValues("spring.profiles.active=" + profile)
                .run(context -> assertThat(context.getEnvironment().getProperty("spring.sql.init.mode"))
                        .isEqualTo(expected));
    }

    @Test
    void noInicializaSinPerfil() {
        contextRunner.run(context -> assertThat(context.getEnvironment().getProperty("spring.sql.init.mode"))
                .isEqualTo("never"));
    }

    @Test
    void configuraPuertoPredeterminadoYPermiteCambiarlo() {
        contextRunner.run(context -> assertThat(context.getEnvironment().getProperty("server.port"))
                .isEqualTo("8084"));
        contextRunner.withPropertyValues("SERVER_PORT=8090")
                .run(context -> assertThat(context.getEnvironment().getProperty("server.port"))
                        .isEqualTo("8090"));
    }
}
