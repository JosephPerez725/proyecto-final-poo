# RutaRent: usuario y recorridos para la defensa

## Usuario

Ana es la encargada de una agencia pequeña de alquiler de autos. Necesita saber qué auto se reservó, a quién se entregó, cuándo fue devuelto y cuánto corresponde cobrar. Sin RutaRent consulta mensajes y anota reservas en una planilla, lo que facilita cruces de fechas.

## Regla de cobro

Se cobra el **período completo contratado**, aunque el vehículo se devuelva antes o después. El plan diario cobra la tarifa por cada día contratado. El semanal cobra cada semana iniciada: ocho días contratados equivalen a dos semanas. La fecha real se registra sin recalcular el precio.

## Flujo 1: un día normal

Crear un cliente y un vehículo con identificadores nuevos desde la página; por ejemplo `C-DEF-01` y `V-DEF-01` si esos identificadores están libres. Para la demostración del 5 de diciembre de 2026: retiro `2026-12-04`, devolución programada `2026-12-09`, devolución real `2026-12-05`, plan diario Bs 180,50. Si se ejecuta otro día, usar el día anterior como retiro, el cuarto día siguiente como fecha programada y hoy como fecha real.

| Paso | Acción de Ana | Resultado esperado |
| --- | --- | --- |
| 1 | En **Clientes** pulsa **Nuevo cliente**, introduce ID y nombre. | Aparece en la lista de clientes y podrá elegirse en una reserva. |
| 2 | En **Vehículos** pulsa **Nuevo vehículo**, introduce ID, modelo y placa. | Aparece en la lista de vehículos y podrá reservarse. |
| 3 | Selecciona esos registros y fechas; pulsa **Consultar disponibilidad**. Después elige el plan diario y la tarifa y crea la reserva. | La API muestra que el vehículo está disponible, genera un ID, guarda la reserva en PostgreSQL y muestra estado `Reservado` e importe previsto Bs 902,50 (cinco días contratados). Anotar el ID. |
| 4 | En esa misma reserva pulsa **Entregar**. | Cambia a `Activo`. La reserva anterior es la que se entrega. |
| 5 | En esa misma reserva pulsa **Devolver** e introduce la fecha real. | Cambia a `Cerrado`, muestra la fecha real y el importe final Bs 902,50. |
| 6 | Busca el ID y revisa el alquiler cerrado. | El estado, las fechas y el importe aparecen también después de actualizar la página o reiniciar Spring Boot. |

## Flujo 2: un día en que algo sale mal

Ana usa un cliente y un vehículo registrados en la página (pueden ser los del flujo 1). Elige ocho días disponibles, plan **semanal** y tarifa de Bs 1.200 por semana: el importe previsto será **Bs 2.400**. Anota el ID de la primera reserva válida.

| Situación | Acción de Ana | Resultado esperado |
| --- | --- | --- |
| Entrada incorrecta | Intenta reservar con tarifa `-1` o con fecha de devolución anterior al retiro. | El formulario no permite confirmar una entrada inválida. La API también rechaza esos datos con HTTP 400 si se envían directamente; no se crea alquiler. |
| Reserva superpuesta | Crea la reserva semanal válida. Después consulta la disponibilidad del **mismo vehículo** durante fechas que se cruzan e intenta reservarlo otra vez. | La primera muestra Bs 2.400 previstos; la consulta dice que el vehículo está ocupado y la segunda reserva muestra un conflicto claro. Solo se guarda la primera. |
| Reinicio de la aplicación | Detiene **el servidor Spring Boot** con Ctrl+C y vuelve a iniciarlo sin apagar PostgreSQL; después busca el ID anotado. | La primera reserva sigue allí, con su estado, fechas, plan semanal e importe previsto de Bs 2.400, porque PostgreSQL conservó sus datos. |

Con la red reflejada de WSL activa, Spring Boot usa PostgreSQL de Windows por `127.0.0.1:5432` en ambos recorridos. El sitio puede mostrar su HTML aun si PostgreSQL no responde; comprobar `/api/health`, `/api/customers` y `/api/vehicles` antes de comenzar.
