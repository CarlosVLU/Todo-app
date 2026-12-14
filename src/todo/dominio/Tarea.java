package todo.dominio;

import java.time.LocalDateTime;

public class Tarea {

    private final int id;
    private final String titulo;
    private final String detalles;
    private final String contexto;
    private final Prioridad prioridad;
    private final LocalDateTime fechaCreacion;
    private LocalDateTime fechaCompletada;

    public Tarea(int id, String titulo, String detalles, String contexto,
                 Prioridad prioridad, LocalDateTime fechaCreacion,
                 LocalDateTime fechaCompletada) {
        this.id = id;
        this.titulo = titulo;
        this.detalles = detalles;
        this.contexto = contexto;
        this.prioridad = prioridad;
        this.fechaCreacion = fechaCreacion;
        this.fechaCompletada = fechaCompletada;
    }

    public boolean estaCompletada() {
        return fechaCompletada != null;
    }

    public void completar(LocalDateTime fecha) {
        this.fechaCompletada = fecha;
    }

    public int getId() {
        return id;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getDetalles() {
        return detalles;
    }

    public String getContexto() {
        return contexto;
    }

    public Prioridad getPrioridad() {
        return prioridad;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public LocalDateTime getFechaCompletada() {
        return fechaCompletada;
    }
}
