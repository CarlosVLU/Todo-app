# Sistema TO-DO (Java, consola)

## Compilar y ejecutar
Requiere JDK 11 o superior.

    javac -encoding UTF-8 -d out $(find src -name '*.java')
    java -cp out todo.presentacion.Main            # guarda en ./datos
    java -cp out todo.presentacion.Main otra_ruta  # carpeta de datos opcional

En Windows (PowerShell):

    javac -encoding UTF-8 -d out (Get-ChildItem -Recurse src -Filter *.java).FullName
    java -Dfile.encoding=UTF-8 -cp out todo.presentacion.Main

Documentación (análisis y diseño): `docs/Documentacion.md`
