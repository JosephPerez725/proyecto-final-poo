# RutaRent

> Para la defensa: [usuario y dos flujos](docs/flujos.md). El historial de decisiones y uso de IA está en [BITACORA-IA.md](BITACORA-IA.md).


Aplicación web para gestionar reservas, entregas y devoluciones de vehículos. La página usa una API Java 21 con Spring Boot; los clientes, vehículos y alquileres viven en PostgreSQL mediante JDBC. El importe lo calcula Java según el **período contratado**: días enteros para el plan diario y semanas iniciadas para el plan semanal. La fecha real de devolución se guarda sin modificar el precio acordado.

La aplicación actual está en `backend/src/main/java/com/rutarent` y la página en `backend/src/main/resources/static`. La carpeta `src` de la raíz contiene una versión antigua de consola conservada como antecedente; no participa en Spring Boot.

La [propuesta inicial](docs/propuesta-inicial.md) se conserva como antecedente; describía una versión anterior por terminal.

## Requisitos

- Java 21 y Maven Wrapper (`backend/mvnw`).
- PostgreSQL en Windows, con acceso de administrador para la instalación inicial. El diagnóstico previo encontró una instancia en `127.0.0.1:5432`; confirma en pgAdmin el puerto de la instancia que contiene la base antes de hacer cambios.
- WSL 2 con red reflejada. En `%USERPROFILE%\.wslconfig`, configura `networkingMode=mirrored` bajo `[wsl2]`. Aplica el cambio con `wsl --shutdown` desde Windows y comprueba el modo con `wslinfo --networking-mode` en Ubuntu.

## Preparar PostgreSQL una vez

La aplicación usa la base `rutarent`, el esquema `rutarent` y el usuario `rutarent_app`. Los SQL no contienen contraseñas. **«PostgreSQL 16» y «RutaRent local» en pgAdmin son nombres de conexiones guardadas**: antes de crear una base o restablecer un usuario, comprueba en las propiedades de cada conexión su host y puerto y confirma cuál contiene tus datos. Si el usuario y la base ya existen en el servidor correcto, salta su creación.

Desde WSL, situado en la raíz del repositorio, aplica el SQL de roles en **la instancia correcta** de Windows con un usuario administrador. Los ejemplos usan el puerto `5432` encontrado anteriormente; cámbialo solo si comprobaste que la base está en otro:

```bash
"/mnt/c/Program Files/PostgreSQL/16/bin/psql.exe" -X -h 127.0.0.1 -p 5432 -U postgres -d postgres -f "$(wslpath -w "$PWD/database/bootstrap.sql")"
"/mnt/c/Program Files/PostgreSQL/16/bin/psql.exe" -X -h 127.0.0.1 -p 5432 -U postgres -d postgres
```

En la sesión interactiva `psql`, ejecuta `\password rutarent_app` para definir o restablecer su contraseña **sin escribirla en Git**. Si la base todavía no existe, ejecuta `CREATE DATABASE rutarent;`. Sal con `\q`. Luego aplica el esquema y los registros de demostración desde la raíz:

```bash
"/mnt/c/Program Files/PostgreSQL/16/bin/psql.exe" -X -h 127.0.0.1 -p 5432 -U postgres -d rutarent -f "$(wslpath -w "$PWD/database/schema.sql")"
"/mnt/c/Program Files/PostgreSQL/16/bin/psql.exe" -X -h 127.0.0.1 -p 5432 -U postgres -d rutarent -f "$(wslpath -w "$PWD/database/seed.sql")"
```

`database/seed.sql` añade dos clientes y dos vehículos opcionales para la demostración; volver a ejecutarlo no duplica sus identificadores. También puedes crear ambos desde la página sin ejecutar el archivo de semillas. Si no puedes entrar como administrador, recupera el acceso primero: no cambies a ciegas otro servidor ni adivines contraseñas.

## Ejecutar

Desde Ubuntu (WSL), abre la carpeta `backend` e introduce la contraseña de `rutarent_app` cuando se solicite. Spring Boot se conecta directamente a PostgreSQL de Windows por `jdbc:postgresql://127.0.0.1:5432/rutarent`.

```bash
cd '/mnt/c/Users/hp omen/proyecto-final-poo/backend'
read -rsp 'Contraseña de rutarent_app: ' SPRING_DATASOURCE_PASSWORD
printf '\n'
export SPRING_DATASOURCE_PASSWORD
bash ./mvnw spring-boot:run
```

Abre `http://localhost:8080/`. Comprueba `http://localhost:8080/api/health` (debe responder `{"status":"ok","database":true,"domainConnected":true}`), `/api/customers` y `/api/vehicles`. La página HTML puede cargarse aunque PostgreSQL no esté disponible; los tres endpoints confirman más partes del arranque. Si Spring devuelve HTTP 503, revisa el error JDBC real en su terminal; SQLSTATE `28P01` indica autenticación rechazada.

## Usar

1. En **Clientes**, pulsa **Nuevo cliente**, introduce identificador y nombre, y guarda. En **Vehículos**, pulsa **Nuevo vehículo**, introduce identificador, modelo y placa, y guarda. Ambos se almacenan en PostgreSQL y aparecen en sus listas.
2. En **Alquileres**, pulsa **Nueva reserva**, elige el cliente y vehículo que registraste y las fechas. Pulsa **Consultar disponibilidad**: Java responde si ya existe una reserva o alquiler activo del mismo vehículo con fechas superpuestas. Elige un plan diario o semanal, introduce una tarifa y guarda. La base también impide reservas simultáneas que se crucen.
3. Localiza la reserva por su ID y pulsa **Entregar**. El estado cambia de `RESERVED` a `ACTIVE`.
4. Pulsa **Devolver**, indica la fecha real, y comprueba que el estado cambie a `CLOSED`. El monto final mantiene el importe del período contratado.
5. Usa la búsqueda y filtros para localizar el alquiler después de recargar o reiniciar Spring Boot. La base PostgreSQL conserva los datos.

Ejemplo: del 1 al 6 de diciembre son cinco días contratados; con tarifa diaria Bs 180,50 se cobran **Bs 902,50**, incluso si se devuelve el 3 de diciembre. Ocho días contratados con Bs 1.200 por semana se cobran **Bs 2.400** (dos semanas iniciadas). La aplicación no aplica automáticamente descuentos por devolución temprana ni recargos por demora.

Los recorridos de presentación, incluidos conflictos y reinicio, están en [docs/flujos.md](docs/flujos.md).

## Código y POO

```mermaid
classDiagram
    class RentalPlan {
        <<abstract>>
        +calculateAmount(days)
    }
    class RentalRepository {
        <<interface>>
        +save(rental)
        +findById(id)
        +findAll()
    }
    RentalController --> RentalService
    RentalController --> JdbcCustomerRepository
    RentalController --> JdbcVehicleRepository
    RentalService --> RentalRepository
    RentalRepository <|.. JdbcRentalRepository
    RentalRepository <|.. InMemoryRentalRepository
    Rental --> Customer
    Rental --> Vehicule
    Rental --> RentalPeriod
    Rental --> RentalStatus
    Rental --> RentalPlan
    RentalPlan <|-- DailyPlan
    RentalPlan <|-- WeeklyPlan
```

`RentalController` recibe HTTP; `RentalService` coordina reservas y estados; `Rental` controla entrega, cierre y cobro; `RentalRepository` separa el servicio del almacenamiento. `JdbcRentalRepository` usa PostgreSQL en la aplicación, mientras `InMemoryRentalRepository` sirve para probar reglas sin base. `DailyPlan` y `WeeklyPlan` implementan el precio según la misma interfaz abstracta.

## Comprobación y límites

Las pruebas de dominio están en `backend/src/test/java/com/rutarent/RentalServiceTests.java`; el comando previsto es `cd backend && bash ./mvnw test`. El resultado de una prueba local con la base real debe anotarse en `BITACORA-IA.md` después de ejecutarla.

El uso de IA y las decisiones aceptadas o rechazadas se documentan en [BITACORA-IA.md](BITACORA-IA.md).
