package todo.dominio;

import java.util.Locale;
import java.util.Optional;

public class ServicioUsuarios {

    private static final String PATRON_USUARIO = "[A-Za-z0-9_.-]{3,20}";
    private static final String PATRON_NOMBRE = "[\\p{L}\\s.'-]+";
    private static final int LONGITUD_MINIMA_NOMBRE = 2;
    private static final int LONGITUD_MAXIMA_NOMBRE = 80;
    private static final int LONGITUD_MINIMA_CONTRASENA = 6;
    private static final int LONGITUD_MAXIMA_CONTRASENA = 128;

    private final RepositorioUsuarios repositorio;

    public ServicioUsuarios(RepositorioUsuarios repositorio) {
        this.repositorio = repositorio;
    }

    public String validarNombreCompleto(String nombreCompleto) {
        if (nombreCompleto == null || nombreCompleto.isBlank()) {
            throw new ExcepcionDominio("Por favor, escribe tu nombre completo.");
        }
        String limpio = nombreCompleto.trim().replaceAll("\\s+", " ");
        if (limpio.length() < LONGITUD_MINIMA_NOMBRE) {
            throw new ExcepcionDominio("Tu nombre completo debe tener al menos "
                    + LONGITUD_MINIMA_NOMBRE + " caracteres.");
        }
        if (limpio.length() > LONGITUD_MAXIMA_NOMBRE) {
            throw new ExcepcionDominio("Tu nombre completo es demasiado largo (máximo "
                    + LONGITUD_MAXIMA_NOMBRE + " caracteres).");
        }
        if (!limpio.matches(PATRON_NOMBRE)) {
            throw new ExcepcionDominio("Tu nombre solo puede contener letras, espacios y signos básicos ('.', '-' o apóstrofe).");
        }
        if (limpio.replaceAll("[^\\p{L}]", "").length() < LONGITUD_MINIMA_NOMBRE) {
            throw new ExcepcionDominio("Tu nombre completo debe incluir al menos dos letras.");
        }
        return limpio;
    }

    public String validarNombreUsuario(String nombreUsuario) {
        if (nombreUsuario == null || nombreUsuario.isBlank()) {
            throw new ExcepcionDominio("Por favor, elige un nombre de usuario.");
        }
        String limpio = nombreUsuario.trim();
        if (limpio.chars().anyMatch(Character::isWhitespace)) {
            throw new ExcepcionDominio("El nombre de usuario no puede contener espacios.");
        }
        if (!limpio.matches(PATRON_USUARIO)) {
            throw new ExcepcionDominio("El usuario debe tener entre 3 y 20 caracteres "
                    + "(solo letras sin acentos, números, '.', '_' o '-').");
        }
        if (limpio.startsWith(".") || limpio.endsWith(".")
                || limpio.startsWith("-") || limpio.endsWith("-")
                || limpio.contains("..")) {
            throw new ExcepcionDominio("El usuario no puede empezar ni terminar con '.' o '-', ni contener '..'.");
        }
        if (!limpio.matches(".*[A-Za-z0-9].*")) {
            throw new ExcepcionDominio("El usuario debe incluir al menos una letra o un número.");
        }
        return limpio.toLowerCase(Locale.ROOT);
    }

    public String validarUsuarioDisponible(String nombreUsuario) {
        String normalizado = validarNombreUsuario(nombreUsuario);
        if (repositorio.buscarPorNombreUsuario(normalizado).isPresent()) {
            throw new ExcepcionDominio("El usuario '" + nombreUsuario.trim()
                    + "' ya está registrado. Intenta elegir otro.");
        }
        return normalizado;
    }

    public void validarContrasena(String contrasena) {
        if (contrasena == null || contrasena.isEmpty()) {
            throw new ExcepcionDominio("Por favor, escribe una contraseña.");
        }
        if (contrasena.isBlank()) {
            throw new ExcepcionDominio("La contraseña no puede consistir únicamente en espacios.");
        }
        if (contrasena.chars().anyMatch(Character::isISOControl)) {
            throw new ExcepcionDominio("La contraseña contiene caracteres no permitidos.");
        }
        if (contrasena.length() < LONGITUD_MINIMA_CONTRASENA) {
            throw new ExcepcionDominio("Tu contraseña debe tener al menos "
                    + LONGITUD_MINIMA_CONTRASENA + " caracteres.");
        }
        if (contrasena.length() > LONGITUD_MAXIMA_CONTRASENA) {
            throw new ExcepcionDominio("La contraseña no puede superar los "
                    + LONGITUD_MAXIMA_CONTRASENA + " caracteres.");
        }
    }

    public Usuario registrar(String nombreCompleto, String nombreUsuario, String contrasena) {
        String nombreLimpio = validarNombreCompleto(nombreCompleto);
        String usuarioNormalizado = validarUsuarioDisponible(nombreUsuario);
        validarContrasena(contrasena);

        Usuario usuario = new Usuario(usuarioNormalizado, nombreLimpio,
                GeneradorHash.generar(contrasena));
        repositorio.guardar(usuario);
        return usuario;
    }

    /** Devuelve el usuario si las credenciales son correctas. */
    public Optional<Usuario> autenticar(String nombreUsuario, String contrasena) {
        if (nombreUsuario == null || nombreUsuario.isBlank()
                || contrasena == null || contrasena.isEmpty()) {
            return Optional.empty();
        }
        String usuarioNormalizado = nombreUsuario.trim().toLowerCase(Locale.ROOT);
        return repositorio.buscarPorNombreUsuario(usuarioNormalizado)
                .filter(u -> GeneradorHash.verificar(contrasena, u.getCredencial()));
    }
}
