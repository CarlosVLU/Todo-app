package todo.dominio;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class ServicioTareas {

    private static final int LONGITUD_MINIMA_TITULO = 2;
    private static final int LONGITUD_MAXIMA_TITULO = 100;
    private static final int LONGITUD_MAXIMA_DETALLES = 500;
    private static final int LONGITUD_MINIMA_CONTEXTO = 2;
    private static final int LONGITUD_MAXIMA_CONTEXTO = 40;

    private final RepositorioTareas repositorio;

    public ServicioTareas(RepositorioTareas repositorio) {
        this.repositorio = repositorio;
    }

    public String validarTitulo(String titulo) {
        if (titulo == null || titulo.isBlank()) {
            throw new ExcepcionDominio("La tarea necesita un título para poder identificarla.");
        }
        String limpio = normalizarTexto(titulo);
        if (limpio.length() < LONGITUD_MINIMA_TITULO) {
            throw new ExcepcionDominio("El título es demasiado corto (mínimo "
                    + LONGITUD_MINIMA_TITULO + " caracteres).");
        }
        if (limpio.length() > LONGITUD_MAXIMA_TITULO) {
            throw new ExcepcionDominio("El título es demasiado largo (máximo "
                    + LONGITUD_MAXIMA_TITULO + " caracteres).");
        }
        return limpio;
    }

    public String validarDetalles(String detalles) {
        if (detalles == null || detalles.isBlank()) {
            return "";
        }
        String limpio = normalizarTexto(detalles);
        if (limpio.length() > LONGITUD_MAXIMA_DETALLES) {
            throw new ExcepcionDominio("Los detalles son demasiado largos (máximo "
                    + LONGITUD_MAXIMA_DETALLES + " caracteres).");
        }
        return limpio;
    }

    public String validarContexto(String contexto) {
        if (contexto == null || contexto.isBlank()) {
            throw new ExcepcionDominio("Indica un contexto para la tarea (por ejemplo: hogar, trabajo o escuela).");
        }
        String limpio = normalizarTexto(contexto);
        if (limpio.length() < LONGITUD_MINIMA_CONTEXTO) {
            throw new ExcepcionDominio("El contexto es demasiado corto (mínimo "
                    + LONGITUD_MINIMA_CONTEXTO + " caracteres).");
        }
        if (limpio.length() > LONGITUD_MAXIMA_CONTEXTO) {
            throw new ExcepcionDominio("El contexto es demasiado largo (máximo "
                    + LONGITUD_MAXIMA_CONTEXTO + " caracteres).");
        }
        return limpio;
    }

    public Prioridad validarPrioridad(Prioridad prioridad) {
        if (prioridad == null) {
            throw new ExcepcionDominio("Selecciona una prioridad válida: Alta (1), Media (2) o Baja (3).");
        }
        return prioridad;
    }

    public Tarea registrar(String nombreUsuario, String titulo, String detalles,
                           String contexto, Prioridad prioridad) {
        validarUsuarioActivo(nombreUsuario);
        String tituloLimpio = validarTitulo(titulo);
        String detallesLimpios = validarDetalles(detalles);
        String contextoLimpio = validarContexto(contexto);
        Prioridad prioridadValida = validarPrioridad(prioridad);

        Tarea tarea = new Tarea(siguienteId(nombreUsuario), tituloLimpio,
                detallesLimpios, contextoLimpio,
                prioridadValida, LocalDateTime.now(), null);
        repositorio.guardar(nombreUsuario, tarea);
        return tarea;
    }

    /** Pendientes ordenadas por prioridad (alta primero) y luego por antigüedad. */
    public List<Tarea> listarPendientes(String nombreUsuario) {
        validarUsuarioActivo(nombreUsuario);
        return repositorio.obtenerTodas(nombreUsuario).stream()
                .filter(t -> !t.estaCompletada())
                .sorted(Comparator.comparing(Tarea::getPrioridad)
                        .thenComparing(Tarea::getFechaCreacion))
                .collect(Collectors.toList());
    }

    /** Completadas ordenadas por fecha de término (más recientes primero). */
    public List<Tarea> listarCompletadas(String nombreUsuario) {
        validarUsuarioActivo(nombreUsuario);
        return repositorio.obtenerTodas(nombreUsuario).stream()
                .filter(Tarea::estaCompletada)
                .sorted(Comparator.comparing(Tarea::getFechaCompletada).reversed())
                .collect(Collectors.toList());
    }

    public Tarea obtenerDetalle(String nombreUsuario, int id) {
        validarUsuarioActivo(nombreUsuario);
        validarId(id);
        return buscar(nombreUsuario, id)
                .orElseThrow(() -> new ExcepcionDominio("No encontramos ninguna tarea con el ID " + id + "."));
    }

    public Tarea completar(String nombreUsuario, int id) {
        Tarea tarea = obtenerDetalle(nombreUsuario, id);
        if (tarea.estaCompletada()) {
            throw new ExcepcionDominio("La tarea #" + id + " (\"" + tarea.getTitulo()
                    + "\") ya había sido marcada como completada.");
        }
        tarea.completar(LocalDateTime.now());
        repositorio.guardar(nombreUsuario, tarea);
        return tarea;
    }

    private Optional<Tarea> buscar(String nombreUsuario, int id) {
        return repositorio.obtenerTodas(nombreUsuario).stream()
                .filter(t -> t.getId() == id)
                .findFirst();
    }

    private int siguienteId(String nombreUsuario) {
        return repositorio.obtenerTodas(nombreUsuario).stream()
                .mapToInt(Tarea::getId)
                .max()
                .orElse(0) + 1;
    }

    private void validarUsuarioActivo(String nombreUsuario) {
        if (nombreUsuario == null || nombreUsuario.isBlank()) {
            throw new ExcepcionDominio("No hay un usuario activo para realizar esta operación.");
        }
    }

    private void validarId(int id) {
        if (id <= 0) {
            throw new ExcepcionDominio("El ID de la tarea debe ser un número mayor que 0.");
        }
    }

    private String normalizarTexto(String texto) {
        if (texto.chars().anyMatch(c -> Character.isISOControl(c)
                && c != '\n' && c != '\r' && c != '\t')) {
            throw new ExcepcionDominio("El texto contiene caracteres de control no permitidos.");
        }
        return texto.trim();
    }
}
