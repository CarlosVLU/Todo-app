package todo.UI;

import java.io.Console;
import java.io.UncheckedIOException;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Scanner;
import java.util.function.Supplier;
import todo.dominio.ExcepcionDominio;
import todo.dominio.Prioridad;
import todo.dominio.ServicioTareas;
import todo.dominio.ServicioUsuarios;
import todo.dominio.Tarea;
import todo.dominio.Usuario;

public class ConsolaTodo {

    private static final DateTimeFormatter FORMATO_FECHA_LARGO =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'a las' HH:mm");
    private static final DateTimeFormatter FORMATO_FECHA_CORTO =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final String SEPARADOR_DOBLE =
            "========================================================";
    private static final String SEPARADOR =
            "--------------------------------------------------------";
    private static final int ANCHO_TITULO = 34;

    private final ServicioUsuarios servicioUsuarios;
    private final ServicioTareas servicioTareas;
    private final Scanner entrada = new Scanner(System.in);

    public ConsolaTodo(ServicioUsuarios servicioUsuarios, ServicioTareas servicioTareas) {
        this.servicioUsuarios = servicioUsuarios;
        this.servicioTareas = servicioTareas;
    }

    public void iniciar() {
        String ultimoEstado = null;
        boolean salir = false;
        try {
            while (!salir) {
                mostrarPantalla("Gestor Personal de Tareas TO-DO", ultimoEstado);
                ultimoEstado = null;

                System.out.println("¡Hola! ¿Qué te gustaría hacer?\n");
                System.out.println("  1. Crear una cuenta nueva");
                System.out.println("  2. Iniciar sesión");
                System.out.println("  0. Salir");

                String opcion = leerTexto("\nElige una opción: ");
                switch (opcion) {
                    case "1":
                        ultimoEstado = ejecutarSeguro(this::registrarUsuario);
                        break;
                    case "2":
                        ultimoEstado = ejecutarSeguro(this::iniciarSesion);
                        break;
                    case "0":
                        salir = true;
                        break;
                    default:
                        ultimoEstado = mensajeError(opcion.isEmpty()
                                ? "Por favor, escribe el número de una opción (1, 2 o 0)."
                                : "No reconocí la opción '" + opcion + "'. Elige 1, 2 o 0.");
                }
            }
            limpiarPantalla();
            System.out.println("¡Hasta pronto! Que tengas un excelente día.");
        } catch (EntradaCerradaException e) {
            limpiarPantalla();
            System.out.println("Sesión terminada. ¡Nos vemos pronto!");
        }
    }


    private String registrarUsuario() {
        String nombreValidado = null;
        String usuarioValidado = null;
        String contrasenaValidada = null;
        String error = null;

        while (nombreValidado == null) {
            mostrarPantalla("Crear una cuenta nueva", error);
            error = null;
            System.out.println("Completa tus datos (deja vacío y presiona Enter para cancelar).\n");
            String nombre = leerTexto("Nombre completo: ");
            if (nombre.isEmpty()) {
                return mensajeAviso("Registro cancelado. Volviste al menú principal.");
            }
            try {
                nombreValidado = servicioUsuarios.validarNombreCompleto(nombre);
            } catch (ExcepcionDominio e) {
                error = mensajeError(e.getMessage());
            }
        }

        while (usuarioValidado == null) {
            mostrarPantalla("Crear una cuenta nueva", error);
            error = null;
            System.out.println("Completa tus datos (deja vacío y presiona Enter para cancelar).\n");
            System.out.println("  Nombre completo: " + nombreValidado + "\n");
            String usuario = leerTexto("Elige un usuario (3-20 caracteres, ej. ana.lopez): ");
            if (usuario.isEmpty()) {
                return mensajeAviso("Registro cancelado. Volviste al menú principal.");
            }
            try {
                usuarioValidado = servicioUsuarios.validarUsuarioDisponible(usuario);
            } catch (ExcepcionDominio e) {
                error = mensajeError(e.getMessage());
            }
        }

        while (contrasenaValidada == null) {
            mostrarPantalla("Crear una cuenta nueva", error);
            error = null;
            System.out.println("Completa tus datos (deja vacío y presiona Enter para cancelar).\n");
            System.out.println("  Nombre completo: " + nombreValidado);
            System.out.println("  Usuario:         @" + usuarioValidado + "\n");

            String contrasena = leerContrasena("Contraseña (mínimo 6 caracteres): ");
            if (contrasena.isEmpty()) {
                return mensajeAviso("Registro cancelado. Volviste al menú principal.");
            }
            try {
                servicioUsuarios.validarContrasena(contrasena);
            } catch (ExcepcionDominio e) {
                error = mensajeError(e.getMessage());
                continue;
            }

            String confirmacion = leerContrasena("Confirma tu contraseña: ");
            if (confirmacion.isEmpty()) {
                return mensajeAviso("Registro cancelado. Volviste al menú principal.");
            }
            if (!contrasena.equals(confirmacion)) {
                error = mensajeError("Las contraseñas no coinciden. Inténtalo nuevamente.");
                continue;
            }
            contrasenaValidada = contrasena;
        }

        Usuario creado = servicioUsuarios.registrar(nombreValidado, usuarioValidado, contrasenaValidada);
        return mensajeExito("¡Listo, " + creado.getNombreCompleto() + "! Tu cuenta '@"
                + creado.getNombreUsuario() + "' quedó registrada. Ya puedes iniciar sesión.");
    }

    private String iniciarSesion() {
        mostrarPantalla("Iniciar sesión", null);
        System.out.println("Ingresa tus credenciales (deja vacío para volver al menú).\n");

        String usuario = leerTexto("Usuario: ");
        if (usuario.isEmpty()) {
            return mensajeAviso("Inicio de sesión cancelado.");
        }
        String contrasena = leerContrasena("Contraseña: ");
        if (contrasena.isEmpty()) {
            return mensajeAviso("Inicio de sesión cancelado.");
        }

        Optional<Usuario> autenticado = servicioUsuarios.autenticar(usuario, contrasena);
        if (autenticado.isEmpty()) {
            return mensajeError("El usuario o la contraseña no coinciden. Revisa tus datos e inténtalo de nuevo.");
        }

        Usuario actual = autenticado.get();
        menuTareas(actual);
        return mensajeExito("Cerraste sesión correctamente. ¡Hasta luego, " + actual.getNombreCompleto() + "!");
    }


    private void menuTareas(Usuario usuario) {
        String idUsuario = usuario.getNombreUsuario();
        String titulo = "Mis Tareas  |  " + usuario.getNombreCompleto() + " (@" + idUsuario + ")";
        String ultimoEstado = mensajeExito("¡Hola de nuevo, " + usuario.getNombreCompleto()
                + "! Aquí tienes tu espacio personal de tareas.");
        boolean cerrar = false;

        while (!cerrar) {
            mostrarPantalla(titulo, ultimoEstado);
            ultimoEstado = null;

            System.out.println("¿Qué te gustaría hacer ahora?\n");
            System.out.println("  1. Agregar una nueva tarea");
            System.out.println("  2. Ver tareas pendientes");
            System.out.println("  3. Ver tareas completadas");
            System.out.println("  4. Consultar el detalle de una tarea");
            System.out.println("  5. Marcar una tarea como completada");
            System.out.println("  0. Cerrar sesión");

            String opcion = leerTexto("\nElige una opción: ");
            switch (opcion) {
                case "1":
                    ultimoEstado = ejecutarSeguro(() -> registrarTarea(idUsuario));
                    break;
                case "2":
                    ultimoEstado = ejecutarSeguro(() -> formatearPendientes(idUsuario));
                    break;
                case "3":
                    ultimoEstado = ejecutarSeguro(() -> formatearCompletadas(idUsuario));
                    break;
                case "4":
                    ultimoEstado = ejecutarSeguro(() -> consultarDetalle(idUsuario));
                    break;
                case "5":
                    ultimoEstado = ejecutarSeguro(() -> completarTarea(idUsuario));
                    break;
                case "0":
                    cerrar = true;
                    break;
                default:
                    ultimoEstado = mensajeError(opcion.isEmpty()
                            ? "Por favor, escribe un número del 0 al 5."
                            : "No reconocí la opción '" + opcion + "'. Elige un número del 0 al 5.");
            }
        }
    }

    private String registrarTarea(String usuario) {
        String tituloValidado = null;
        String detallesValidados = null;
        String contextoValidado = null;
        Prioridad prioridadValidada = null;
        String error = null;

        while (tituloValidado == null) {
            mostrarPantalla("Agregar nueva tarea", error);
            error = null;
            System.out.println("Deja vacío un campo obligatorio para cancelar y volver.\n");
            String titulo = leerTexto("Título de la tarea: ");
            if (titulo.isEmpty()) {
                return mensajeAviso("Registro de tarea cancelado.");
            }
            try {
                tituloValidado = servicioTareas.validarTitulo(titulo);
            } catch (ExcepcionDominio e) {
                error = mensajeError(e.getMessage());
            }
        }

        while (detallesValidados == null) {
            mostrarPantalla("Agregar nueva tarea", error);
            error = null;
            System.out.println("  Título:   " + tituloValidado + "\n");
            String detalles = leerTexto("Detalles (opcional, presiona Enter para omitir): ");
            try {
                detallesValidados = servicioTareas.validarDetalles(detalles);
            } catch (ExcepcionDominio e) {
                error = mensajeError(e.getMessage());
            }
        }

        while (contextoValidado == null) {
            mostrarPantalla("Agregar nueva tarea", error);
            error = null;
            System.out.println("Deja el contexto vacío para cancelar y volver.\n");
            System.out.println("  Título:   " + tituloValidado);
            System.out.println("  Detalles: " + (detallesValidados.isEmpty() ? "(sin detalles)" : detallesValidados) + "\n");
            String contexto = leerTexto("Contexto (ej. hogar, trabajo, escuela): ");
            if (contexto.isEmpty()) {
                return mensajeAviso("Registro de tarea cancelado.");
            }
            try {
                contextoValidado = servicioTareas.validarContexto(contexto);
            } catch (ExcepcionDominio e) {
                error = mensajeError(e.getMessage());
            }
        }

        while (prioridadValidada == null) {
            mostrarPantalla("Agregar nueva tarea", error);
            error = null;
            System.out.println("Escribe 0 o deja vacío para cancelar y volver.\n");
            System.out.println("  Título:   " + tituloValidado);
            System.out.println("  Detalles: " + (detallesValidados.isEmpty() ? "(sin detalles)" : detallesValidados));
            System.out.println("  Contexto: " + contextoValidado + "\n");
            String entradaPrioridad = leerTexto("Prioridad [1=Alta, 2=Media, 3=Baja]: ");
            if (entradaPrioridad.isEmpty() || entradaPrioridad.equals("0")) {
                return mensajeAviso("Registro de tarea cancelado.");
            }
            Optional<Prioridad> elegida = Prioridad.desdeEntrada(entradaPrioridad);
            if (elegida.isEmpty()) {
                error = mensajeError("No reconocí esa prioridad. Escribe 1 (Alta), 2 (Media) o 3 (Baja).");
            } else {
                prioridadValidada = servicioTareas.validarPrioridad(elegida.get());
            }
        }

        Tarea tarea = servicioTareas.registrar(usuario, tituloValidado,
                detallesValidados, contextoValidado, prioridadValidada);
        return mensajeExito("¡Listo! Guardé la tarea #" + tarea.getId()
                + ": \"" + tarea.getTitulo() + "\" (Prioridad " + tarea.getPrioridad().getEtiqueta() + ").");
    }

    private String formatearPendientes(String usuario) {
        List<Tarea> tareas = servicioTareas.listarPendientes(usuario);
        if (tareas.isEmpty()) {
            return mensajeAviso("¡Todo al día! No tienes tareas pendientes en este momento.");
        }
        return construirTablaPendientes(tareas);
    }

    private String construirTablaPendientes(List<Tarea> tareas) {
        StringBuilder sb = new StringBuilder();
        sb.append("Tienes ").append(tareas.size())
                .append(tareas.size() == 1 ? " tarea pendiente" : " tareas pendientes")
                .append(" (ordenadas por prioridad):\n\n");
        sb.append(String.format("%-5s %-34s %-10s%n", "ID", "TÍTULO", "PRIORIDAD"));
        sb.append(String.format("%-5s %-34s %-10s%n", "-----", "----------------------------------", "----------"));
        for (Tarea t : tareas) {
            sb.append(String.format("%-5d %-34s %-10s%n",
                    t.getId(),
                    acortar(t.getTitulo(), ANCHO_TITULO),
                    t.getPrioridad().getEtiqueta()));
        }
        return sb.toString().stripTrailing();
    }

    private String formatearCompletadas(String usuario) {
        List<Tarea> tareas = servicioTareas.listarCompletadas(usuario);
        if (tareas.isEmpty()) {
            return mensajeAviso("Aún no has completado ninguna tarea. ¡Cuando termines una aparecerá aquí!");
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Has completado ").append(tareas.size())
                .append(tareas.size() == 1 ? " tarea" : " tareas")
                .append(" (más recientes primero):\n\n");
        sb.append(String.format("%-5s %-34s %-16s%n", "ID", "TÍTULO", "COMPLETADA"));
        sb.append(String.format("%-5s %-34s %-16s%n", "-----", "----------------------------------", "----------------"));
        for (Tarea t : tareas) {
            sb.append(String.format("%-5d %-34s %-16s%n",
                    t.getId(),
                    acortar(t.getTitulo(), ANCHO_TITULO),
                    t.getFechaCompletada().format(FORMATO_FECHA_CORTO)));
        }
        return sb.toString().stripTrailing();
    }

    private String consultarDetalle(String usuario) {
        List<Tarea> pendientes = servicioTareas.listarPendientes(usuario);
        List<Tarea> completadas = servicioTareas.listarCompletadas(usuario);
        if (pendientes.isEmpty() && completadas.isEmpty()) {
            return mensajeAviso("Todavía no tienes tareas registradas. Usa la opción 1 para crear tu primera tarea.");
        }

        String error = null;
        while (true) {
            mostrarPantalla("Consultar detalle de una tarea", error);
            error = null;
            imprimirResumenTareas(pendientes, completadas);

            String textoId = leerTexto("\nEscribe el ID de la tarea que deseas ver (0 o Enter para volver): ");
            if (textoId.isEmpty() || textoId.equals("0")) {
                return mensajeAviso("Consulta cancelada.");
            }
            try {
                int id = parsearIdPositivo(textoId);
                Tarea t = servicioTareas.obtenerDetalle(usuario, id);
                return formatearDetalle(t);
            } catch (ExcepcionDominio e) {
                error = mensajeError(e.getMessage());
            }
        }
    }

    private void imprimirResumenTareas(List<Tarea> pendientes, List<Tarea> completadas) {
        System.out.println("Tus tareas disponibles:\n");
        System.out.printf("%-5s %-34s %-12s%n", "ID", "TÍTULO", "ESTADO");
        System.out.printf("%-5s %-34s %-12s%n", "-----", "----------------------------------", "------------");
        for (Tarea t : pendientes) {
            System.out.printf("%-5d %-34s %-12s%n",
                    t.getId(), acortar(t.getTitulo(), ANCHO_TITULO), "Pendiente");
        }
        for (Tarea t : completadas) {
            System.out.printf("%-5d %-34s %-12s%n",
                    t.getId(), acortar(t.getTitulo(), ANCHO_TITULO), "Completada");
        }
    }

    private String formatearDetalle(Tarea t) {
        StringBuilder sb = new StringBuilder();
        sb.append("Detalle de la tarea #").append(t.getId()).append("\n\n");
        sb.append("  Título:     ").append(t.getTitulo()).append("\n");
        sb.append("  Detalles:   ").append(t.getDetalles().isEmpty()
                ? "(Sin detalles adicionales)" : t.getDetalles()).append("\n");
        sb.append("  Contexto:   ").append(t.getContexto()).append("\n");
        sb.append("  Prioridad:  ").append(t.getPrioridad().getEtiqueta()).append("\n");
        sb.append("  Creada el:  ").append(t.getFechaCreacion().format(FORMATO_FECHA_LARGO)).append("\n");
        sb.append("  Estado:     ").append(t.estaCompletada()
                ? "Completada el " + t.getFechaCompletada().format(FORMATO_FECHA_LARGO)
                : "Pendiente");
        return sb.toString();
    }

    private String completarTarea(String usuario) {
        List<Tarea> pendientes = servicioTareas.listarPendientes(usuario);
        if (pendientes.isEmpty()) {
            return mensajeAviso("¡Buenas noticias! No tienes tareas pendientes por completar.");
        }

        String error = null;
        while (true) {
            mostrarPantalla("Marcar tarea como completada", error);
            error = null;
            System.out.println(construirTablaPendientes(pendientes));

            String textoId = leerTexto("\n¿Qué tarea terminaste? Escribe su ID (0 o Enter para volver): ");
            if (textoId.isEmpty() || textoId.equals("0")) {
                return mensajeAviso("Operación cancelada. No se modificó ninguna tarea.");
            }
            try {
                int id = parsearIdPositivo(textoId);
                Tarea t = servicioTareas.completar(usuario, id);
                return mensajeExito("¡Excelente trabajo! La tarea #" + t.getId()
                        + " (\"" + t.getTitulo() + "\") quedó marcada como completada.");
            } catch (ExcepcionDominio e) {
                error = mensajeError(e.getMessage());
            }
        }
    }


    private void mostrarPantalla(String titulo, String resultadoAnterior) {
        limpiarPantalla();
        System.out.println(SEPARADOR_DOBLE);
        System.out.println("  " + titulo);
        System.out.println(SEPARADOR_DOBLE);
        if (resultadoAnterior != null && !resultadoAnterior.isBlank()) {
            System.out.println();
            System.out.println(resultadoAnterior);
            System.out.println();
            System.out.println(SEPARADOR);
        }
        System.out.println();
    }

    private void limpiarPantalla() {
        try {
            String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            if (os.contains("win")) {
                new ProcessBuilder("cmd", "/c", "cls").inheritIO().start().waitFor();
            } else {
                System.out.print("\033[H\033[2J\033[3J");
                System.out.flush();
            }
        } catch (Exception e) {
            System.out.print("\033[H\033[2J");
            System.out.flush();
        }
    }

    private String mensajeExito(String texto) {
        return "[OK] " + texto;
    }

    private String mensajeAviso(String texto) {
        return "[i] " + texto;
    }

    private String mensajeError(String texto) {
        return "[!] " + texto;
    }

    private String acortar(String texto, int maximo) {
        if (texto == null || texto.length() <= maximo) {
            return texto == null ? "" : texto;
        }
        return texto.substring(0, maximo - 3) + "...";
    }


    private String ejecutarSeguro(Supplier<String> accion) {
        try {
            return accion.get();
        } catch (ExcepcionDominio e) {
            return mensajeError(e.getMessage());
        } catch (UncheckedIOException | IllegalStateException e) {
            return mensajeError("Ocurrió un problema con los archivos de datos: " + e.getMessage());
        }
    }

    private String leerTexto(String mensaje) {
        System.out.print(mensaje);
        if (!entrada.hasNextLine()) {
            throw new EntradaCerradaException();
        }
        return entrada.nextLine().trim();
    }

    private String leerLineaSinRecortar(String mensaje) {
        System.out.print(mensaje);
        if (!entrada.hasNextLine()) {
            throw new EntradaCerradaException();
        }
        return entrada.nextLine();
    }

    private String leerContrasena(String mensaje) {
        Console consola = System.console();
        if (consola != null) {
            char[] caracteres = consola.readPassword("%s", mensaje);
            if (caracteres == null) {
                throw new EntradaCerradaException();
            }
            try {
                return new String(caracteres);
            } finally {
                Arrays.fill(caracteres, '\0');
            }
        }
        return leerLineaSinRecortar(mensaje); 
    }

    private int parsearIdPositivo(String texto) {
        if (!texto.matches("\\d+")) {
            throw new ExcepcionDominio("Escribe un número entero positivo válido (por ejemplo: 1, 2 o 3).");
        }
        try {
            int id = Integer.parseInt(texto);
            if (id <= 0) {
                throw new ExcepcionDominio("El ID de la tarea debe ser mayor que 0.");
            }
            return id;
        } catch (NumberFormatException e) {
            throw new ExcepcionDominio("El número ingresado es demasiado grande. Intenta con un ID válido.");
        }
    }

    private static final class EntradaCerradaException extends RuntimeException {
    }
}
