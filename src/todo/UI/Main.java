package todo.UI;

import java.nio.file.Path;
import java.nio.file.Paths;
import todo.dominio.ServicioTareas;
import todo.dominio.ServicioUsuarios;
import todo.persistencia.RepositorioTareasArchivo;
import todo.persistencia.RepositorioUsuariosArchivo;

public class Main {

    public static void main(String[] args) {
        Path datos = Paths.get(args.length > 0 ? args[0] : "datos");
        ServicioUsuarios servicioUsuarios =
                new ServicioUsuarios(new RepositorioUsuariosArchivo(datos));
        ServicioTareas servicioTareas =
                new ServicioTareas(new RepositorioTareasArchivo(datos));
        new ConsolaTodo(servicioUsuarios, servicioTareas).iniciar();
    }
}
