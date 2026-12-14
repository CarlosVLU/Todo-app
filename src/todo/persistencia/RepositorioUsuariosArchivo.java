package todo.persistencia;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Optional;
import todo.dominio.RepositorioUsuarios;
import todo.dominio.Usuario;


public class RepositorioUsuariosArchivo implements RepositorioUsuarios {

    private final Path archivo;

    public RepositorioUsuariosArchivo(Path directorioDatos) {
        try {
            Files.createDirectories(directorioDatos);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo crear el directorio de datos", e);
        }
        this.archivo = directorioDatos.resolve("usuarios.txt");
    }

    @Override
    public void guardar(Usuario usuario) {
        String linea = usuario.getNombreUsuario() + "\t"
                + FormatoTexto.escapar(usuario.getNombreCompleto()) + "\t"
                + usuario.getCredencial() + System.lineSeparator();
        try {
            Files.writeString(archivo, linea, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar el usuario", e);
        }
    }

    @Override
    public Optional<Usuario> buscarPorNombreUsuario(String nombreUsuario) {
        if (nombreUsuario == null || nombreUsuario.isBlank() || !Files.exists(archivo)) {
            return Optional.empty();
        }
        try {
            return Files.readAllLines(archivo, StandardCharsets.UTF_8).stream()
                    .filter(l -> !l.isBlank())
                    .map(l -> l.split("\t", -1))
                    .filter(p -> p.length == 3 && p[0].equals(nombreUsuario))
                    .map(p -> new Usuario(p[0], FormatoTexto.restaurar(p[1]), p[2]))
                    .findFirst();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudieron leer los usuarios", e);
        }
    }
}
