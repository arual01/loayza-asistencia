package pe.loayza.cronograma;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Control de asistencia antifraude — Podología Loayza.
 *
 * Arquitectura de cuatro capas (ver docs/ARQUITECTURA.md):
 *   vista   → lo que ve y hace la administradora (Observer, Command, Memento, Proxy, Bridge)
 *   control → orquestación y endpoints (Facade, Factory)
 *   modelo  → reglas del negocio (Singleton, Prototype, Builder, State, Composite, Decorator)
 *   datos   → acceso a PostgreSQL y stored procedures (scripts en resources/db/migration)
 */
@SpringBootApplication
@EnableScheduling
public class LoayzaAsistenciaApplication {
    public static void main(String[] args) {
        SpringApplication.run(LoayzaAsistenciaApplication.class, args);
    }
}
