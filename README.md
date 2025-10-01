# Cyberfoot Backend

Este proyecto es el backend de Cyberfoot, un simulador de manager de fútbol.

## Tecnologías
- Java
- Spring Boot
- Maven
- MongoDB

## Estructura
- `src/main/java/com/cyberfoot/` - Código fuente principal
- `src/main/resources/` - Configuración y recursos
- `logs/` - Archivos de log
- `pom.xml` - Configuración de Maven

## Cómo ejecutar
1. Instala Java 17+ y Maven.
2. Configura tu base de datos MongoDB.
3. Ejecuta:
   ```sh
   mvn spring-boot:run
   ```

## Endpoints principales
- `/api/clubs` - Gestión de clubes
- `/api/players` - Gestión de jugadores
- `/api/fixtures` - Gestión de partidos

## Contribuir
1. Haz un fork del repositorio.
2. Crea una rama para tu feature o fix.
3. Haz un pull request.

## Licencia
MIT
