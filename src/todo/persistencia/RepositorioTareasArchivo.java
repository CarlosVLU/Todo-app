package todo.persistencia;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import todo.dominio.Prioridad;
import todo.dominio.RepositorioTareas;
import todo.dominio.Tarea;

public class RepositorioTareasArchivo implements RepositorioTareas {

    private final Path directorio;

    public RepositorioTareasArchivo(Path directorioDatos) {
        try {
            Files.createDirectories(directorioDatos);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo crear el directorio de datos", e);
        }
        this.directorio = directorioDatos.toAbsolutePath().normalize();
    }

    @Override
    public void guardar(String nombreUsuario, Tarea tarea) {
        List<Tarea> tareas = obtenerTodas(nombreUsuario);
        tareas.removeIf(t -> t.getId() == tarea.getId());
        tareas.add(tarea);
        escribir(nombreUsuario, tareas);
    }

    @Override
    public List<Tarea> obtenerTodas(String nombreUsuario) {
        Path archivo = archivoDe(nombreUsuario);
        List<Tarea> tareas = new ArrayList<>();
        if (!Files.exists(archivo)) {
            return tareas;
        }
        try {
            for (String linea : Files.readAllLines(archivo, StandardCharsets.UTF_8)) {
                if (!linea.isBlank()) {
                    tareas.add(aTarea(linea));
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudieron leer las tareas", e);
        }
        return tareas;
    }

    private void escribir(String nombreUsuario, List<Tarea> tareas) {
        List<String> lineas = new ArrayList<>();
        for (Tarea t : tareas) {
            lineas.add(aLinea(t));
        }
        try {
            Files.write(archivoDe(nombreUsuario), lineas, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudieron guardar las tareas", e);
        }
    }

    private Path archivoDe(String nombreUsuario) {
        Path archivo = directorio.resolve("tareas_" + nombreUsuario + ".txt").normalize();
        if (!archivo.startsWith(directorio)) {
            throw new IllegalArgumentException("Nombre de usuario no válido para almacenamiento.");
        }
        return archivo;
    }

    private String aLinea(Tarea t) {
        return t.getId() + "\t"
                + FormatoTexto.escapar(t.getTitulo()) + "\t"
                + FormatoTexto.escapar(t.getDetalles()) + "\t"
                + FormatoTexto.escapar(t.getContexto()) + "\t"
                + t.getPrioridad().name() + "\t"
                + t.getFechaCreacion() + "\t"
                + (t.getFechaCompletada() == null ? "" : t.getFechaCompletada().toString());
    }

    private Tarea aTarea(String linea) {
        String[] p = linea.split("\t", -1);
        if (p.length != 7) {
            throw new IllegalStateException("El archivo de tareas contiene un registro con formato inválido.");
        }
        try {
            return new Tarea(Integer.parseInt(p[0]),
                    FormatoTexto.restaurar(p[1]),
                    FormatoTexto.restaurar(p[2]),
                    FormatoTexto.restaurar(p[3]),
                    Prioridad.valueOf(p[4]),
                    LocalDateTime.parse(p[5]),
                    p[6].isEmpty() ? null : LocalDateTime.parse(p[6]));
        } catch (IllegalArgumentException | DateTimeParseException e) {
            throw new IllegalStateException("No se pudo interpretar un registro guardado en el archivo de tareas.", e);
        }
    }
}
