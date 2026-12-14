# Proyecto final: Sistema de listas TO-DO

**Experiencia Educativa:** Lenguajes y Paradigmas de Programación
**Integrantes:** _(nombres del equipo, máximo 3)_

---

## 1. Análisis

### 1.1 Descripción del proyecto

El sistema permite a varios usuarios administrar sus tareas pendientes desde una interfaz de línea de comandos (CLI). Cada usuario se registra, inicia sesión y accede a **una única lista TO-DO personal**, donde puede registrar tareas, consultarlas ordenadas por prioridad o fecha de término, revisar sus detalles y marcarlas como completadas. La información se persiste en archivos de texto y las contraseñas nunca se almacenan en texto plano.

### 1.2 Funcionalidades esperadas

| # | Funcionalidad | Descripción |
|---|---------------|-------------|
| RF1 | Registrar usuario | Captura paso a paso nombre completo, usuario, contraseña y confirmación de contraseña. El usuario debe ser único y permite cancelar el proceso en cualquier campo obligatorio. |
| RF2 | Identificar usuario (login) | Valida usuario y contraseña y da acceso a la lista personal del usuario autenticado. |
| RF3 | Registrar tarea | Captura paso a paso título, detalles (opcional), contexto y prioridad (alta, media o baja). El identificador y la fecha de creación se generan automáticamente. |
| RF4 | Ver tareas pendientes | Muestra id, título (truncado si excede el ancho de tabla) y prioridad, ordenadas de mayor a menor prioridad y luego por antigüedad. |
| RF5 | Ver tareas completadas | Muestra id, título y fecha de término, ordenadas de la más reciente a la más antigua. |
| RF6 | Ver detalle de tarea | Muestra una referencia rápida de las tareas disponibles y, dado un id, despliega todos los atributos (pendiente o completada). |
| RF7 | Completar tarea | Muestra las tareas pendientes disponibles y, dado un id, marca la tarea como completada generando automáticamente la fecha de término. |

### 1.3 Requisitos no funcionales

- **Plataforma:** Interfaz de línea de comandos implementada en Java (JDK 11 o superior).
- **Experiencia de usuario (UX) en consola:**
  - Autolimpieza de pantalla multiplataforma (secuencias ANSI en Unix/Linux/macOS y `cmd /c cls` con respaldo ANSI en Windows) en cada cambio de vista o acción, conservando únicamente el encabezado actual, el resultado de la operación anterior (o mensaje de error) y el menú o formulario activo.
  - Formularios paso a paso que preservan los datos ya validados si un campo falla, evitando recapturar toda la información.
  - Mensajes claros con prefijos ASCII estándar (`[OK]`, `[i]`, `[!]`) y truncado de títulos largos en tablas para mantener la alineación en cualquier terminal.
- **Persistencia:** Almacenamiento local en archivos de texto codificados en UTF-8.
- **Seguridad:** Contraseñas almacenadas como hash (`PBKDF2-HMAC-SHA256` con sal aleatoria) y limpieza de credenciales en memoria tras su uso.
- **Arquitectura:** Diseño en tres capas desacopladas: UI (presentación), dominio y persistencia.

### 1.4 Reglas de negocio

- **Nombre completo:** obligatorio, de 2 a 80 caracteres; normaliza espacios múltiples, requiere al menos 2 letras y solo admite letras (`\p{L}`), espacios, `.`, `-` y `'`.
- **Nombre de usuario:** único (sin distinguir mayúsculas), de 3 a 20 caracteres (`letras`, `números`, `.`, `_` o `-`); debe incluir al menos un carácter alfanumérico, no puede contener espacios ni `..`, y no puede iniciar ni terminar con `.` o `-`.
- **Contraseña:** de 6 a 128 caracteres, no puede estar compuesta solo por espacios ni contener caracteres de control; se solicita confirmación al registrarse.
- **Tareas:**
  - **Título:** obligatorio, de 2 a 100 caracteres, sin caracteres de control.
  - **Contexto:** obligatorio, de 2 a 40 caracteres, sin caracteres de control.
  - **Detalles:** opcional, hasta 500 caracteres, sin caracteres de control no válidos.
  - **Prioridad:** obligatoria; acepta `1`/`2`/`3`, `alta`/`media`/`baja` o `a`/`m`/`b` (sin distinguir mayúsculas).
- **Identificadores y estado:**
  - El identificador de tarea es un número entero estrictamente positivo (`id > 0`) y consecutivo dentro de la lista de cada usuario.
  - Una tarea solo se puede completar una vez.
  - Cada usuario únicamente puede consultar y modificar sus propias tareas.

### 1.5 Modelo de dominio

```mermaid
classDiagram
    class Usuario {
        nombreUsuario
        nombreCompleto
        credencial (hash)
    }
    class Tarea {
        id
        titulo
        detalles
        contexto
        prioridad
        fechaCreacion
        fechaCompletada
    }
    class Prioridad {
        <<enumeration>>
        ALTA
        MEDIA
        BAJA
    }
    Usuario "1" *-- "0..*" Tarea : lista TO-DO
    Tarea --> "1" Prioridad
```

Un usuario tiene una sola lista TO-DO, formada por cero o más tareas. Una tarea está **pendiente** mientras `fechaCompletada` es `null` y **completada** cuando tiene una fecha registrada.

---

## 2. Diseño

### 2.1 Diagrama de paquetes

```mermaid
flowchart TB
    subgraph UI["todo.UI"]
        Main
        ConsolaTodo
    end
    subgraph DOM["todo.dominio"]
        ServicioUsuarios
        ServicioTareas
        Entidades["Usuario, Tarea, Prioridad"]
        Interfaces["RepositorioUsuarios, RepositorioTareas"]
        GeneradorHash
        ExcepcionDominio
    end
    subgraph PERS["todo.persistencia"]
        RepositorioUsuariosArchivo
        RepositorioTareasArchivo
        FormatoTexto
    end
    UI -->|usa| DOM
    PERS -->|implementa interfaces de| DOM
    PERS --> ARCH[("Archivos .txt")]
```

- **UI / Presentación (`todo.UI`):** menús, autolimpieza de pantalla, lectura de datos paso a paso y despliegue de resultados. No duplica reglas de negocio ni accede directamente a archivos.
- **Dominio (`todo.dominio`):** entidades, reglas de negocio, validaciones de entrada, hash de contraseñas y contratos de repositorio.
- **Persistencia (`todo.persistencia`):** implementa las interfaces del dominio guardando y recuperando información en archivos de texto.

`Main` es el único punto que conoce las implementaciones concretas de persistencia y las inyecta en los servicios del dominio. Gracias a las interfaces, el dominio permanece independiente del mecanismo de almacenamiento.

### 2.2 Diagrama de clases

> También disponible en formato PlantUML en [`docs/diagrama_clases.puml`](diagrama_clases.puml).

```mermaid
classDiagram
    direction LR
    class Main {
        +main(args)$
    }
    class ConsolaTodo {
        -servicioUsuarios
        -servicioTareas
        -entrada
        +iniciar()
    }
    class ServicioUsuarios {
        +validarNombreCompleto(nombreCompleto) String
        +validarNombreUsuario(nombreUsuario) String
        +validarUsuarioDisponible(nombreUsuario) String
        +validarContrasena(contrasena)
        +registrar(nombreCompleto, usuario, contrasena) Usuario
        +autenticar(usuario, contrasena) Optional~Usuario~
    }
    class ServicioTareas {
        +validarTitulo(titulo) String
        +validarDetalles(detalles) String
        +validarContexto(contexto) String
        +validarPrioridad(prioridad) Prioridad
        +registrar(usuario, titulo, detalles, contexto, prioridad) Tarea
        +listarPendientes(usuario) List~Tarea~
        +listarCompletadas(usuario) List~Tarea~
        +obtenerDetalle(usuario, id) Tarea
        +completar(usuario, id) Tarea
    }
    class GeneradorHash {
        +generar(contrasena)$ String
        +verificar(contrasena, credencial)$ boolean
    }
    class Usuario {
        +getNombreUsuario() String
        +getNombreCompleto() String
        +getCredencial() String
    }
    class Tarea {
        +estaCompletada() boolean
        +completar(fecha)
    }
    class Prioridad {
        <<enumeration>>
        ALTA
        MEDIA
        BAJA
        +getEtiqueta() String
        +desdeEntrada(valor)$ Optional~Prioridad~
    }
    class ExcepcionDominio
    class RepositorioUsuarios {
        <<interface>>
        +guardar(usuario)
        +buscarPorNombreUsuario(nombre) Optional~Usuario~
    }
    class RepositorioTareas {
        <<interface>>
        +guardar(usuario, tarea)
        +obtenerTodas(usuario) List~Tarea~
    }
    class RepositorioUsuariosArchivo
    class RepositorioTareasArchivo
    class FormatoTexto {
        +escapar(texto)$ String
        +restaurar(texto)$ String
    }

    Main ..> ConsolaTodo
    Main ..> RepositorioUsuariosArchivo
    Main ..> RepositorioTareasArchivo
    ConsolaTodo --> ServicioUsuarios
    ConsolaTodo --> ServicioTareas
    ServicioUsuarios --> RepositorioUsuarios
    ServicioUsuarios ..> GeneradorHash
    ServicioUsuarios ..> Usuario
    ServicioUsuarios ..> ExcepcionDominio
    ServicioTareas --> RepositorioTareas
    ServicioTareas ..> Tarea
    ServicioTareas ..> ExcepcionDominio
    Usuario "1" *-- "0..*" Tarea : lista TO-DO
    Tarea --> Prioridad
    RepositorioUsuarios ..> Usuario
    RepositorioTareas ..> Tarea
    RepositorioUsuariosArchivo ..|> RepositorioUsuarios
    RepositorioTareasArchivo ..|> RepositorioTareas
    RepositorioUsuariosArchivo ..> FormatoTexto
    RepositorioTareasArchivo ..> FormatoTexto
```

### 2.3 Persistencia y seguridad

| Archivo | Contenido (separado por tabulador) |
|---------|------------------------------------|
| `datos/usuarios.txt` | usuario, nombre completo, `sal:hash` |
| `datos/tareas_<usuario>.txt` | id, título, detalles, contexto, prioridad, fecha creación, fecha completada |

- **Almacenamiento seguro de contraseñas:** cada contraseña se deriva con **PBKDF2-HMAC-SHA256** (65 536 iteraciones) y una **sal aleatoria de 16 bytes** por usuario, guardándose como `sal:hash` en Base64.
- **Verificación segura:** el login recalcula el hash con la sal almacenada, valida entradas nulas o Base64 corrupto y compara en tiempo constante (`MessageDigest.isEqual`).
- **Limpieza en memoria:** tanto `ConsolaTodo` (al leer desde `System.console()`) como `GeneradorHash` (mediante `PBEKeySpec.clearPassword()` en bloque `finally`) limpian los arreglos de caracteres de contraseñas tras utilizarlos.
- **Integridad y protección de archivos:**
  - `FormatoTexto` escapa `\t`, `\n` y `\\` (con protección ante valores `null`) para evitar que textos multilínea rompan el formato tabular.
  - `RepositorioTareasArchivo` verifica la contención de ruta (`normalize()` / `startsWith()`) para prevenir *path traversal* al resolver `tareas_<usuario>.txt`.
  - Los repositorios y la consola capturan errores de lectura/escritura (`UncheckedIOException`) y registros malformados (`IllegalStateException`) para mostrar mensajes claros sin exponer trazas técnicas al usuario.

### 2.4 Decisiones de diseño

- **Alta cohesión:** cada clase tiene una responsabilidad bien acotada (`GeneradorHash` para criptografía, `ServicioTareas` para reglas de tareas, `ConsolaTodo` para interacción en terminal).
- **Validación centralizada en el dominio:** los servicios exponen métodos de validación por campo (`validarNombreCompleto`, `validarTitulo`, etc.) para que `ConsolaTodo` pueda retroalimentar paso a paso sin duplicar reglas de negocio en la capa de UI.
- **Interfaces de repositorio en el dominio:** evita dependencias circulares entre capas y facilita sustituir archivos de texto por una base de datos sin modificar el dominio.
- **`ExcepcionDominio`:** encapsula errores de negocio para que la UI los despliegue de forma uniforme.
- **Estándar de codificación:** nombres en español, `PascalCase` para clases y `camelCase` para métodos y variables.
