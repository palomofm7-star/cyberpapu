# CyberRespawn — Minecraft 1.21.1 (NeoForge)

Al morir: la cámara ve tu cuerpo desde arriba y sube con estática hasta pasar las nubes,
apareces en un tubo dentro de una nave cyberpunk mientras dos jeringas te llenan de líquido,
y caes en una cápsula hasta tu punto de reaparición.

## Compilar en GitHub
1. Crea un repositorio y sube **el contenido** de esta carpeta (incluida `.github`).
2. Pestaña **Actions** → "Compilar mod" (arranca solo al subir, o con "Run workflow").
3. Descarga el artefacto **CyberRespawn-jar** y pon el `.jar` en la carpeta `mods`.

Compilar en tu PC (Java 21): `./gradlew build` (Windows: `gradlew.bat build`).

## Configuración
`saves/<mundo>/serverconfig/cyberrespawn-server.toml`
- `radio_dispersion = 0`: cae en tu cama o spawn. Con 50, cae al azar hasta 50 bloques.

## Notas
- En multijugador el mod va en el servidor y en todos los clientes.
- En hardcore o con `doImmediateRespawn` no hay cinemática.
