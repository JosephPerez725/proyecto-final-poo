# Propuesta Inicial de Proyecto – Programación Orientada a Objetos

**Carrera:** Ingeniería de Software  
**Materia:** Programación II  
**Periodo:** Segundo Parcial / Proyecto Final  
**Estudiante(s):** Alberth Said Joseph Perez Nina  
**Fecha de entrega:** 2026-11-13

---

## 1. Datos Generales del Proyecto

| Campo | Descripción |
|---|---|
| **Nombre del proyecto:** | RutaRent – Sistema de reservas y alquiler de autos |
| **Tipo de aplicación:** | ☐ Escritorio ☐ Web ☐ Móvil ☑ Otro: Aplicación por terminal |
| **Lenguaje / entorno de desarrollo:** | Java 21. Visual Studio Code y Ubuntu (WSL) para el desarrollo. |
| **Repositorio Git (URL):** | https://github.com/JosephPerez725/proyecto-final-poo |
| **Uso de Inteligencia Artificial:** | ☐ No ☑ Sí (describir a continuación) |

**Si usas IA, explica brevemente cómo y en qué etapa contribuye:**

> Usé ChatGPT para explorar ideas, estudiar conceptos de POO y preparar la propuesta. Usé Codex para implementar y simplificar código del repositorio, el servicio y el menú, actualizar el arranque y ejecutar comprobaciones locales. La ayuda de IA incluyó cambios directos en el código.

---

## 2. Descripción del Proyecto

### Resumen breve

> RutaRent es una aplicación por terminal escrita en Java 21 para el encargado de una agencia de alquiler de autos.
> Permite reservar un vehículo para un cliente, listar los alquileres, registrar la entrega y cerrar el alquiler cuando se devuelve.
> El sistema ayuda a evitar reservas superpuestas para el mismo auto y calcula el importe final según el plan contratado.

### Objetivos principales

1. Registrar reservas de vehículos por cliente y fechas, validando la disponibilidad del auto.
2. Registrar la entrega del vehículo y controlar los cambios de estado del alquiler.
3. Registrar la devolución y calcular el importe final aplicando el plan diario o semanal contratado.

---

## 3. Diseño Técnico y Aplicación de POO

### Principios de POO aplicados

Marca los que planeas usar:

- [x] Encapsulamiento (atributos privados y métodos públicos)
- [x] Uso de constructores
- [x] Herencia
- [x] Polimorfismo
- [x] Interfaces o clases abstractas

**Modelo de dominio.** `Rental` identifica cada alquiler y vincula un `Customer`, un `Vehicule`, un `RentalPeriod` y un `RentalPlan`. `RentalStatus` define los estados `RESERVED`, `ACTIVE` y `CLOSED`. `Rental` controla las transiciones y calcula el importe final al cerrar el alquiler. La clase abstracta `RentalPlan` valida la cantidad de días y delega el cálculo a `DailyPlan` o `WeeklyPlan`.

**Repositorio y servicio.** `RentalRepository` define cómo guardar, buscar y listar alquileres. `InMemoryRentalRepository` implementa esas operaciones con un `ArrayList`. `RentalService` usa el repositorio para rechazar identificadores repetidos y reservas que se superponen con alquileres reservados o activos del mismo vehículo. También coordina la entrega y la devolución.

**Interfaz por terminal.** `Main` crea el repositorio, el servicio y `ConsoleApp`. `ConsoleApp` lee las opciones y los datos con `Scanner`, valida la entrada y muestra resultados o mensajes de error.

### Persistencia de datos

- [ ] Archivos locales
- [ ] Base de datos
- [x] En memoria (temporal)
- [ ] Otro: __________

Los alquileres se guardan en memoria durante la ejecución. Al salir del programa se pierden todos los datos registrados.

**Diagrama de clases**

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
    Main ..> InMemoryRentalRepository
    Main ..> RentalService
    Main ..> ConsoleApp
    ConsoleApp --> RentalService
    RentalService --> RentalRepository
    RentalService ..> Rental
    RentalRepository <|.. InMemoryRentalRepository
    InMemoryRentalRepository --> Rental : almacena
    RentalPlan <|-- DailyPlan
    RentalPlan <|-- WeeklyPlan
    Rental --> RentalPlan
    Rental --> Customer
    Rental --> Vehicule
    Rental --> RentalPeriod
    Rental --> RentalStatus
```

---

## 4. Funcionalidades Principales

| Nº | Nombre de la funcionalidad | Descripción breve | Estado actual |
|---|---|---|---|
| 1 | Registrar reserva | Registra el ID del alquiler, el cliente, el vehículo, las fechas y el plan. Rechaza IDs repetidos y cruces con reservas o alquileres activos del mismo vehículo. Los períodos consecutivos se permiten. | ☐ Planeada ☐ En desarrollo ☑ Implementada |
| 2 | Registrar entrega | Busca el alquiler por ID y cambia su estado de `RESERVED` a `ACTIVE`. | ☐ Planeada ☐ En desarrollo ☑ Implementada |
| 3 | Registrar devolución | Cierra un alquiler activo y calcula el importe según el plan. El plan diario cobra 100 por día y el semanal 600 por semana iniciada. | ☐ Planeada ☐ En desarrollo ☑ Implementada |
| 4 | Listar alquileres | Muestra el ID, el cliente, el vehículo, las fechas y el estado de cada alquiler. Muestra el importe final al listar un alquiler cerrado. | ☐ Planeada ☐ En desarrollo ☑ Implementada |
| 5 | Salir | Termina la aplicación y descarta los datos almacenados en memoria. | ☐ Planeada ☐ En desarrollo ☑ Implementada |

### Compilación y ejecución

Con el JDK 21 instalado, ejecuta desde la raíz del proyecto:

```bash
javac -d out src/*.java && java -cp out Main
```

Introduce una opción del menú y pulsa Enter. Para reservar, introduce las fechas en formato `YYYY-MM-DD`. Usa el identificador del alquiler para registrar su entrega o devolución. La opción `0` termina la sesión.

> *(Agrega más filas si lo necesitas.)*

---

## 5. Compromiso del Estudiante

Declaro que:

- Entiendo los criterios de evaluación establecidos en las rúbricas.
- Presentaré una demostración funcional del proyecto.
- Defenderé el código del proyecto y explicaré las clases y métodos principales, incluidas las partes desarrolladas con ayuda de IA.
- Si usé herramientas de IA, explicaré cómo las utilicé y cómo adapté sus aportes al proyecto.

**Firma (nombre completo):** Alberth Said Joseph Perez Nina

---

## 6. Validación del Docente *(completa el profesor)*

| Campo | Detalle |
|---|---|
| **Visto bueno del docente:** | ☐ Aprobado para desarrollar ☐ Requiere ajustes ☐ Rechazado |
| **Comentarios / Observaciones:** | |
| **Firma docente:** | |
| **Fecha de revisión:** | |

