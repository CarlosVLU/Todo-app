package todo.dominio;


public class Usuario {

    private final String nombreUsuario;
    private final String nombreCompleto;
    private final String credencial;

    public Usuario(String nombreUsuario, String nombreCompleto, String credencial) {
        this.nombreUsuario = nombreUsuario;
        this.nombreCompleto = nombreCompleto;
        this.credencial = credencial;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    /** Cadena "sal:hash" en Base64. */
    public String getCredencial() {
        return credencial;
    }
}
