# Proyecto final: Sistema de listas TO-DO

**Experiencia Educativa:** Lenguajes y Paradigmas de Programación
**Integrantes:** _(nombres del equipo, máximo 3)_

---

## 1. Análisis

### 1.1 Descripción del proyecto

El sistema permite a varios usuarios administrar sus tareas pendientes desde una interfaz de línea de comandos. Cada usuario se registra, inicia sesión y accede a **una única lista TO-DO personal**, donde puede registrar tareas, consultarlas por prioridad y marcarlas como completadas. La información se guarda en archivos de texto y las contraseñas nunca se almacenan en texto plano.

### 1.2 Funcionalidades esperadas

| # | Funcionalidad | Descripción |
|---|---------------|-------------|
| RF1 | Registrar usuario | Captura nombre completo, usuario y contraseña. El usuario debe ser único. |
| RF2 | Identificar usuario (login) | Valida usuario y contraseña y da acceso a su lista. |
| RF3 | Registrar tarea | Captura título, detalles, contexto y prioridad (alta, media, baja). El identificador y la fecha de creación se generan automáticamente. |
| RF4 | Ver tareas pendientes | Muestra id, título y prioridad, con prioridad alta primero. |
| RF5 | Ver tareas completadas | Muestra id, título y fecha de término, de la más reciente a la más antigua. |
| RF6 | Ver detalle de tarea | Dado un id, muestra todos los atributos (pendiente o completada). |
| RF7 | Completar tarea | Dado un id, la marca como completada y genera la fecha de término. |

### 1.3 Requisitos no funcionales

- Interfaz de línea de comandos, implementada en Java.
- Persistencia en archivos de texto.
- Contraseñas almacenadas como hash (PBKDF2-HMAC-SHA256 con sal aleatoria).
- Arquitectura de tres capas: presentación, dominio y persistencia.

### 1.4 Reglas de negocio

- El nombre completo debe tener entre 2 y 80 caracteres, incluir al menos dos letras y solo usar letras, espacios y signos básicos (`.`, `-`, `'`).
- El nombre de usuario es único (sin distinguir mayúsculas), de 3 a 20 caracteres: letras sin acentos, números, `.`, `_` o `-`; debe contener al menos una letra o número y no puede iniciar/terminar con `.` o `-` ni incluir `..`.
- La contraseña tiene entre 6 y 128 caracteres, no puede ser solo espacios ni contener caracteres de control, y solicita confirmación al registrarse.
- Título (2 a 100 caracteres) y contexto (2 a 40 caracteres) son obligatorios; los detalles son opcionales (máximo 500 caracteres).
- Una tarea solo se puede completar una vez y su identificador debe ser un entero positivo.
- Cada usuario solo ve y modifica sus propias tareas.
- El identificador de tarea es consecutivo dentro de la lista del usuario.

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
    Usuario "1" --> "0..*" Tarea : lista TO-DO
    Tarea --> Prioridad
```

Un usuario tiene una sola lista TO-DO, formada por cero o más tareas. Una tarea está **pendiente** mientras `fechaCompletada` está vacía y **completada** cuando tiene valor.

---

## 2. Diseño

### 2.1 Diagrama de paquetes

```mermaid
flowchart TB
    subgraph PRES["todo.presentacion"]
        Main
        ConsolaTodo
    end
    subgraph DOM["todo.dominio"]
        ServicioUsuarios
        ServicioTareas
        Entidades["Usuario, Tarea, Prioridad"]
        Interfaces["RepositorioUsuarios, RepositorioTareas"]
        GeneradorHash
    end
    subgraph PERS["todo.persistencia"]
        RepositorioUsuariosArchivo
        RepositorioTareasArchivo
        FormatoTexto
    end
    PRES -->|usa| DOM
    PERS -->|implementa interfaces de| DOM
    PERS --> ARCH[("Archivos .txt")]
```

- **Presentación:** menús, lectura de datos y despliegue de resultados. No contiene reglas de negocio ni accede a archivos.
- **Dominio:** entidades, reglas de negocio, validaciones y hash de contraseñas. Define las interfaces de repositorio que necesita.
- **Persistencia:** implementa esas interfaces guardando en archivos de texto.

`Main` es el único lugar que conoce las implementaciones concretas y las inyecta en los servicios. Gracias a las interfaces, el dominio no depende de la persistencia y se podría cambiar a base de datos sin tocarlo.

### 2.2 Diagrama de clases

```mermaid
classDiagram
    direction LR
    class Main {
        +main(args)$
    }
    class ConsolaTodo {
        -servicioUsuarios
        -servicioTareas
        +iniciar()
    }
    class ServicioUsuarios {
        +registrar(nombreCompleto, usuario, contrasena) Usuario
        +autenticar(usuario, contrasena) Optional~Usuario~
    }
    class ServicioTareas {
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
    class Usuario
    class Tarea {
        +estaCompletada() boolean
        +completar(fecha)
    }
    class Prioridad {
        <<enumeration>>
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
    class FormatoTexto

    Main ..> ConsolaTodo
    ConsolaTodo --> ServicioUsuarios
    ConsolaTodo --> ServicioTareas
    ServicioUsuarios --> RepositorioUsuarios
    ServicioUsuarios ..> GeneradorHash
    ServicioTareas --> RepositorioTareas
    Tarea --> Prioridad
    RepositorioUsuarios ..> Usuario
    RepositorioTareas ..> Tarea
    RepositorioUsuariosArchivo ..|> RepositorioUsuarios
    RepositorioTareasArchivo ..|> RepositorioTareas
    RepositorioUsuariosArchivo ..> FormatoTexto
    RepositorioTareasArchivo ..> FormatoTexto
    ServicioUsuarios ..> ExcepcionDominio
    ServicioTareas ..> ExcepcionDominio
```

### 2.3 Persistencia y seguridad

| Archivo | Contenido (separado por tabulador) |
|---------|------------------------------------|
| `datos/usuarios.txt` | usuario, nombre completo, `sal:hash` |
| `datos/tareas_<usuario>.txt` | id, título, detalles, contexto, prioridad, fecha creación, fecha completada |

- La contraseña se transforma con **PBKDF2-HMAC-SHA256** (65 536 iteraciones) y una **sal aleatoria de 16 bytes** por usuario, y se guarda como `sal:hash` en Base64.
- Para el login se recalcula el hash con la sal guardada y se compara en tiempo constante (`MessageDigest.isEqual`).
- Los textos se escapan (`\t`, `\n`, `\\`) para que un título con saltos de línea no rompa el archivo.

### 2.4 Decisiones de diseño

- **Alta cohesión:** cada clase tiene una sola responsabilidad (por ejemplo `GeneradorHash` solo hace hash; `ServicioTareas` solo reglas de tareas).
- **Interfaces de repositorio en el dominio:** evita dependencias circulares entre capas.
- **`ExcepcionDominio`:** la UI muestra el mensaje sin conocer las reglas.
- **Estándar de codificación:** nombres en español, `PascalCase` para clases y `camelCase` para métodos y variables.
