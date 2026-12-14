package todo.dominio;

import java.util.Optional;

public interface RepositorioUsuarios {

    void guardar(Usuario usuario);

    Optional<Usuario> buscarPorNombreUsuario(String nombreUsuario);
}
