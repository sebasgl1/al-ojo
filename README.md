# Al ojo

Juego de grupo para Android: adivina qué porcentaje de la gente hace, cree o confiesa algo. Se juega con un solo celular y sin internet.

> **Estado:** en desarrollo. La última versión está en [Releases](../../releases/latest).

## Cómo se juega

1. Escriban los nombres (2 a 10 jugadores) y elijan categorías y número de preguntas: 5, 7 o 10.
2. Sale una pregunta y la leen todos, por ejemplo: *¿Qué porcentaje de los hogares colombianos todavía tiene teléfono fijo?*
3. Cada jugador pone su porcentaje en secreto y pasa el celular.
4. Se revela el dato real, con su fuente, y quién estuvo más cerca.
5. Al terminar las preguntas, gana quien tenga más puntos.

## Puntaje

| Resultado | Puntos |
|---|---|
| Cada respuesta | 100, menos 3 por cada 1 % de diferencia (mínimo 0) |
| El más cercano, sin dar exacto | +25 (si hay empate, para cada uno) |
| Respuesta exacta | +50 |
| Última pregunta | Vale doble |

## Modo "Nuestro parche"

Cada uno responde en secreto sí o no a una pregunta, y luego todos adivinan cuántos del grupo dijeron que sí. La app solo muestra el total, nunca quién dijo qué, pero en grupos pequeños puede ser fácil deducirlo. Cada persona de diferencia resta 25 puntos. Mínimo 3 jugadores; mejor con 4 o más. Las preguntas picantes vienen apagadas, y el grupo puede escribir las suyas.

## Las preguntas

Las de datos reales están en [`preguntas.json`](app/src/main/assets/preguntas.json) y las de "Nuestro parche" en [`parche.json`](app/src/main/assets/parche.json). Los porcentajes de las primeras vienen de encuestas publicadas, y cada uno tiene fuente, país, año y enlace.

| Campo | Qué es |
|---|---|
| `id` | Identificador único |
| `ambito` | `co` (Colombia) o `mundo` (genérica) |
| `cat` | Categoría |
| `q` | Pregunta |
| `p` | Porcentaje real |
| `f` | Clave de la fuente, definida en `fuentes` |
| `tema` | Opcional: preguntas parecidas, que no salen juntas en una partida |

En `fuentes`, `tipo` indica si el dato se leyó en el sitio de quien hizo la encuesta (`original`) o en un medio que la cita (`prensa`).

### Proponer una pregunta

Abre un *issue* con la pregunta, el porcentaje y el enlace a la encuesta. No se aceptan datos sin fuente.

Los porcentajes reflejan lo que respondieron los encuestados en ese país y ese año. Los estudios pertenecen a sus autores, que no tienen relación con este juego.

## Compilar

Subir código no compila nada. Para sacar una versión: pestaña **Actions → Compilar APK → Run workflow**. Corre las pruebas y publica el APK en [Releases](../../releases). Antes de cada versión nueva hay que subir `versionCode` y `versionName` en `app/build.gradle.kts`.

## Créditos

Letra de títulos: [Lilita One](https://fonts.google.com/specimen/Lilita+One), con licencia SIL Open Font License ([texto](licencias/LilitaOne-OFL.txt)).
