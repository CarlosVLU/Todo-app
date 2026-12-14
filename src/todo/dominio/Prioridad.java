package todo.dominio;

import java.util.Locale;
import java.util.Optional;


public enum Prioridad {
    ALTA("Alta"),
    MEDIA("Media"),
    BAJA("Baja");

    private final String etiqueta;

    Prioridad(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }


    public static Optional<Prioridad> desdeEntrada(String valor) {
        if (valor == null) {
            return Optional.empty();
        }
        switch (valor.trim().toLowerCase(Locale.ROOT)) {
            case "1":
            case "alta":
            case "a":
                return Optional.of(ALTA);
            case "2":
            case "media":
            case "m":
                return Optional.of(MEDIA);
            case "3":
            case "baja":
            case "b":
                return Optional.of(BAJA);
            default:
                return Optional.empty();
        }
    }
}
