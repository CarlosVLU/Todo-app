package todo.dominio;

import java.util.List;

public interface RepositorioTareas {

    void guardar(String nombreUsuario, Tarea tarea);

    List<Tarea> obtenerTodas(String nombreUsuario);
}
