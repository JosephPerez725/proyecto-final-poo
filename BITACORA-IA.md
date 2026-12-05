# Bitácora de IA de RutaRent

## 4 de diciembre de 2026 - Recorridos completos y preparación de defensa

Codex informó 12 comprobaciones del recorrido automatizado y 4 de verificación tras reiniciar Spring Boot: alta de cliente y vehículo, disponibilidad, rechazo de identificador duplicado y tarifa negativa, reserva por cinco días, rechazo de superposición, entrega, devolución anticipada y recuperación del alquiler cerrado. La fecha real no redujo el importe contratado de Bs 902,50. También informó un recorrido desde Edge con otro cliente, vehículo y reserva `R-1008`. Estas son pruebas **informadas por Codex en el equipo con PostgreSQL**, no pruebas nuevas ejecutadas al preparar esta entrada.

Joseph pidió conservar clientes y vehículos y limpiar solo alquileres. Se preparó un SQL de mantenimiento **fuera del repositorio**: copia los alquileres y después vacía esa tabla en una transacción. El 5 de diciembre, Joseph lo ejecutó desde pgAdmin conectado a `rutarent/postgres@PostgreSQL 16`; el resultado mostró **6 alquileres respaldados, 0 alquileres actuales, 6 clientes y 6 vehículos conservados**. La secuencia automática de IDs no se reinició.

Una captura mostró `R-1010` con período de diciembre y fecha real abreviada `05-jun`. Tras aplicar el cambio de `app.js` y reiniciar Spring Boot, la página mostró `05 jun 2343`, con el año visible. No se ha comprobado el valor crudo de `returnDate` en la API, así que no se atribuye el año a un origen sin evidencia. Se añadió en `RentalController` un HTTP 400 legible si recibe un cuerpo `null` en una reserva o devolución. Maven `test-compile` terminó con `BUILD SUCCESS` (18 fuentes de producción y dos de pruebas); la respuesta específica para cuerpos `null` aún no se ha probado por HTTP. No se cambiaron las clases originales de dominio en este paso.

### Decisiones aceptadas y rechazadas

- Se aceptó Spring Boot para exponer HTTP y JDBC para persistir; el cálculo de los planes sigue en Java.
- Se **rechazó recalcular el cobro por días realmente usados**. Joseph definió días o semanas completos contratados; la fecha real solo documenta cuándo se devolvió.
- Se pospuso hacer `Vehicule` abstracta y crear `Auto`, `Moto` y `CasaRodante`: todavía no tienen comportamientos distintos y requerirían guardar y reconstruir el subtipo.
- Se pospusieron perfiles `admin`/`cajero` y borrado desde la web: no forman parte de los dos flujos y exigen definir permisos e historial.

El cambio en vivo del examen debe hacerlo Joseph sin IA. La práctica de dónde localizar una validación se guardó en una guía de estudio privada, fuera del repositorio; no se afirma que será el cambio solicitado por el docente.

**Qué se cambió a mano:** Joseph escribió las clases originales de dominio y aclaró personalmente la regla de cobro contratado. En esta fase de integración, las modificaciones descritas al backend y la página fueron asistidas por Codex; no se atribuyen a Joseph ediciones manuales del código que no se hayan comprobado.

## 3 de diciembre de 2026 · Integración web

Codex revisó el estado de Git, preservó la reorganización previa por paquetes e integró el frontend preparado con el Spring Boot de este repositorio. Adaptó los archivos HTML, CSS y JavaScript como recursos estáticos de Spring. La interfaz consulta `/api` en el mismo origen y usa los clientes y vehículos registrados en PostgreSQL. Se retiraron el selector de origen y los datos de ejemplo del frontend. La API calcula los importes en Java.

| Clase | Cambio y motivo |
| --- | --- |
| `Rental` | Guarda la fecha real y permite reconstruir estados e importes persistidos. La propuesta inicial calculaba el cierre con la duración efectiva; se corrigió para cobrar el período contratado. |
| `RentalPeriod` | Expone un mensaje en español cuando la devolución no es posterior al retiro. Conserva el intervalo de fin exclusivo. |
| `RentalService` | Se registra como servicio de Spring, valida el solapamiento con la regla existente y recibe la fecha real al cerrar. |
| `DailyPlan`, `WeeklyPlan`, `PlanType` | Exponen la tarifa contratada y reconstruyen el plan al leer la base. El plan diario cobra por día y el semanal por semana iniciada. |
| `JdbcCustomerRepository`, `JdbcVehicleRepository` | Consultan clientes y vehículos existentes en el esquema `rutarent`. Modelo y placa son datos de presentación. |
| `JdbcRentalRepository` | Genera identificadores con la secuencia del esquema y persiste el alquiler. Actualiza el estado solo si la fila sigue en el estado anterior esperado. La restricción de exclusión del esquema cubre reservas simultáneas. |
| `RentalController`, `ApiErrors` | Exponen la API y presentan errores de validación, conflictos de reserva y fallos de acceso a PostgreSQL. |

Se reutilizó `database/schema.sql` de la carpeta indicada. La contraseña se suministra mediante el entorno. El puerto predeterminado conserva el 5433 del proyecto y el usuario predeterminado es `rutarent_app`, el rol de la aplicación definido por el SQL preparado.

### Comprobaciones ejecutadas

- Maven `test-compile` terminó con `BUILD SUCCESS` con Java 21. Se usó una copia temporal del proyecto y de la caché para mantener los artefactos del repositorio.
- Maven `test` llegó a Surefire 3.6.1. Su instalación en caché carece de la clase `SurefireReportParameters`. Antes de la corrección de la regla de cobro se ejecutaron cuatro pruebas unitarias directamente en Java; sus resultados pertenecen a aquella versión y no validan la regla actual. La prueba de dominio ahora espera Bs 902,50 por cinco días diarios contratados a Bs 180,50 aunque se devuelva a los dos días, Bs 1.200 por siete días semanales contratados aunque la devolución sea al octavo día y Bs 2.400 por ocho días semanales contratados aunque se devuelva antes. Falta volver a ejecutarlas en un entorno con Java 21.
- Spring Boot sirvió la página y los tres recursos estáticos con HTTP 200. La API devolvió HTTP 400 con mensajes para fechas invertidas, tarifa negativa y una fecha de devolución imposible. `/api/health` devolvió HTTP 503 ante la falta de conexión. Ambos archivos JavaScript pasaron `node --check`.
- El puerto 5433 rechazó la conexión. La instancia de Windows en 5432 respondió y rechazó la autenticación con el usuario y la contraseña que venían configurados. No se probó la escritura de reservas en PostgreSQL ni su persistencia tras reiniciar. No se ejecutaron semillas.

### Arranque y comprobación pendiente con PostgreSQL

Se necesita la URL JDBC alcanzable desde donde se ejecuta Spring Boot, un usuario y su contraseña para la base real. El rol debe poder consultar las tablas `rutarent.customers`, `rutarent.vehicles` y `rutarent.rentals`, escribir reservas en `rutarent.rentals` y usar `rutarent.rental_id_seq`. Si aún falta instalar el esquema, un administrador debe aplicar el SQL preparado a la base correcta con los roles correspondientes. Los clientes y vehículos reales deben estar disponibles en ese esquema.

Para el arranque actual, WSL usa red reflejada. Spring Boot se conecta directamente a PostgreSQL de Windows en el puerto 5432.

```bash
export SPRING_DATASOURCE_URL='jdbc:postgresql://127.0.0.1:5432/rutarent'
export SPRING_DATASOURCE_USERNAME='rutarent_app'
read -rsp 'Contraseña de PostgreSQL: ' SPRING_DATASOURCE_PASSWORD
export SPRING_DATASOURCE_PASSWORD
printf '\n'
cd backend
bash ./mvnw spring-boot:run
```

Abrir `http://localhost:8080`. Elegir un cliente y un vehículo disponibles. Con retiro el 1 de diciembre, devolución programada el 6 de diciembre y tarifa diaria Bs 180,50, el importe previsto es Bs 902,50. Registrar una devolución el 3 de diciembre tras entregar el auto. El importe final esperado también es **Bs 902,50**: se cobra el período contratado.

Para probar el conflicto y la persistencia, crear una reserva distinta, anotar su ID y dejarla en estado reservado. Intentar otra que se cruce para el mismo vehículo y comprobar HTTP 409. Detener y reiniciar Spring Boot, buscar el mismo ID y comparar su registro con `rutarent.rentals` en PostgreSQL. Las fechas y los vehículos deben estar disponibles para la prueba en la base real.

## 3 de diciembre de 2026 — Corrección de la regla de cobro y preparación de entrega

Joseph aclaró que su regla es cobrar **los períodos completos contratados**, no los días efectivamente usados. Se rechazó la propuesta anterior de recalcular el importe con la fecha real de devolución. El cierre valida y guarda la fecha real, pero calcula el precio con las fechas contratadas. Se ajustaron las expectativas de las pruebas y los textos del frontend para reflejar esa regla. También se prepararon `database/bootstrap.sql`, `database/seed.sql`, `docs/flujos.md` y un README actualizado. La primera versión por terminal se conservó como `docs/propuesta-inicial.md`.

**Pendiente de verificar en el equipo con acceso a PostgreSQL:** restablecer la contraseña de `rutarent_app` con el administrador, comprobar `/api/health`, cargar los datos, ejecutar los recorridos web con escritura en base, reiniciar y confirmar persistencia. No se han declarado exitosas esas verificaciones.

## 4 de diciembre de 2026 · Conexión directa a PostgreSQL

Después de reiniciar Ubuntu, `wslinfo --networking-mode` devolvió `mirrored`. PostgreSQL respondió a una solicitud de protocolo enviada desde WSL a `127.0.0.1:5432`. Con esa comprobación se actualizó JDBC, se retiró el túnel de Python y se corrigieron las instrucciones de arranque.

## 4 de diciembre de 2026 — Registro de clientes y vehículos desde la web

Joseph señaló que el catálogo aparecía en la página, pero solo podía cargarse desde PostgreSQL. Se añadieron los formularios **Nuevo cliente** y **Nuevo vehículo**, `POST /api/customers` y `POST /api/vehicles`, y persistencia JDBC de vehículos. Se reutilizó `JdbcCustomerRepository.save` existente. La API valida campos obligatorios, guarda ambos registros y devuelve un conflicto claro si se repite un identificador o una placa. Las clases de dominio del estudiante no se cambiaron en este paso.

La sintaxis de los archivos JavaScript se comprobó con Node. La compilación Java y la prueba web completa contra PostgreSQL quedan pendientes hasta ejecutar los cambios en el repositorio con el backend activo.

## 4 de diciembre de 2026 — Consulta de disponibilidad por fechas

Joseph propuso consultar si un vehículo está disponible antes de reservar. Se preparó un método `RentalService.isAvailable` que reutiliza `RentalPeriod.overlaps()` y los estados `RESERVED` y `ACTIVE`. `reserve()` usa el mismo método, para que la regla de solapamiento tenga un solo lugar. También se preparó un endpoint `GET /api/vehicles/{id}/availability`, un botón en el formulario y una prueba que cubre reservas vigentes, períodos contiguos y alquileres cerrados.

- `Aplicar-Disponibilidad.ps1` validó los nueve hashes y copió los nueve archivos. Maven `test-compile` compiló 18 fuentes Java y dos fuentes de pruebas con Java 21 y terminó con `BUILD SUCCESS`. Las seis pruebas de `RentalServiceTests` se ejecutaron directamente en Java con las aserciones de JUnit y pasaron.
- En Edge, desde **Nueva reserva → Consultar disponibilidad**, `DEMO-V-1` apareció ocupado del 5 al 6 de diciembre de 2026 por la reserva `R-1003`. Para el mismo vehículo se mostró disponible del 7 al 9, justo al terminar la reserva previa. El vehículo `QA-V-MX8ISKSF` apareció disponible del 2 al 4 pese a coincidir con el alquiler cerrado `R-1001`. Las tres consultas devolvieron HTTP 200. Los resultados se repitieron después de aplicar la versión en el puerto 8080.
- La página rechazó las fechas invertidas del 9 al 7 con «La devolución debe ser posterior al retiro» sin enviar una petición. La lista de alquileres coincidió antes y después de las consultas. `Vehicule.java` conservó su hash SHA-256 y sigue siendo una clase concreta.

### 4 de diciembre de 2026 · Verificación del alta web con PostgreSQL

- `Aplicar-AltaWeb.ps1` pasó los nueve controles SHA-256 y aplicó los nueve archivos indicados. Codex compiló en una copia temporal con Java 21. Maven `test-compile` terminó con `BUILD SUCCESS`. Maven `test` se detuvo al cargar Surefire 3.6.1 por la clase faltante `SurefireReportParameters`. Se ejecutaron directamente las cinco pruebas de `RentalServiceTests` con JUnit y todas pasaron. Los dos archivos JavaScript pasaron la comprobación de sintaxis.
- En Edge, los formularios de la página crearon el cliente `QA-C-MX8ISKSF` y el vehículo `QA-V-MX8ISKSF` con placa `QA-MX8ISKSF` en PostgreSQL. Ambas altas devolvieron HTTP 201. Las dos listas de la API devolvieron los registros. El ID de cliente repetido y la placa repetida devolvieron HTTP 409 y el formulario mostró «Ese identificador o placa ya está registrado».
- Desde la página se reservó `R-1001` del 1 al 6 de diciembre de 2026 por Bs 180,50 diarios (HTTP 201). Una reserva del 2 al 5 para el mismo vehículo se rechazó con HTTP 409. La entrega dejó el alquiler `ACTIVE` y la devolución el 3 de diciembre lo dejó `CLOSED`. Ambos cambios devolvieron HTTP 200. La interfaz y la API mostraron **Bs 902,50** después del cierre y de recargar la página.
- Spring Boot se reinició en el puerto 8080. Una nueva pestaña de Edge mostró `R-1001` cerrado con fecha real 3 de diciembre e importe Bs 902,50. Tras el reinicio, `/api/customers` y `/api/vehicles` conservaron las altas. Los registros con prefijo `QA-` y el alquiler de prueba quedan en la base para poder consultarlos.
