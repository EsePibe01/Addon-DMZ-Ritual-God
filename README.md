# DMZ: God's Crimson Radiance (`dmzgodritualmastered`) — v1.5.0

Addon para **DragonMineZ (Minecraft Forge 1.20.1)** inspirado en la pelea de Goku contra Bills: cuando se acaba el Ritual del Super Saiyajin Dios, tu cuerpo puede absorber ese poder divino en Super Saiyajin y volver a despertar el Dios cuando estás contra las cuerdas.

Está pensado tanto para jugar solo como en **cooperativo con amigos (`Essential` y `e4mc`)**, cuidando que todo sincronice bien, se sienta fiel al anime y no tenga bugs, destellos molestos ni formas de abusar de las mecánicas.

---

## ¿Qué agrega el mod?

### 1. Absorción de Ki Divino y Maestría Divina (`0% – 100%`)
* Al terminar el **Ritual del Super Saiyajin Dios**, en lugar de perder todo el poder de golpe, tienes una probabilidad de retener el **Ki Divino** al bajar a Super Saiyajin (o la forma objetivo que tengas configurada).
* Mientras peleas con el poder divino absorbido o completas absorciones, sube tu **Maestría Divina** hasta llegar al **100%**.
* **Parpadeo orgánico del ritual (sin destellos cegadores):** En los últimos segundos antes de que termine el ritual, tu transformación parpadea entre **SSJ Dios** y **SSJ Dominado** conservando tus multiplicadores divinos, sin los rayos ni resplandores blancos molestos en pantalla al descender o cambiar de estado.

### 2. Modo Adrenalina (Despertar al 25% de vida o golpe letal)
Cuando ya dominaste el poder divino (**100% de Maestría Divina**) y estás peleando con el Ki Divino absorbido activo:
* **Vuelta al Super Saiyajin Dios:** Al recibir daño en combate que te deje al **25% de vida o menos** (o ante un golpe mortal), tienes un **35%** de probabilidad de estallar en **Modo Adrenalina** por **90 segundos**, regresando al **Super Saiyajin Dios** con una activación limpia y sin pantallazos cegadores.
* **Recuperación completa de DragonMineZ:** Al despertar, te **cura el 100% de tu vida de DragonMineZ**, rellena tu **Ki, estamina y postura al máximo** y restaura tu **liberación de poder (`PowerRelease`)**.
* **Velocidad, vuelo y poder de combate:** Te otorga **+35% de velocidad de ataque**, **+25% de velocidad de movimiento**, aura 3D carmesí (`#F52947`) nativa de DragonMineZ, estela de movimiento compatible con la **habilidad de vuelo de DragonMineZ (`fly`)** en supervivencia y ventaja de **+25%** en los choques de puños (`StrikeClash`).
* **Extensión por bajas y música:** Cada enemigo que derrotas mientras dura la Adrenalina suma **+6 segundos** extra (hasta `+30s`) y suena **`HERO ~Song of Hope~`** (controlable desde el deslizador de **Música** de Minecraft).
* **Balance y agotamiento post-adrenalina:** No se activa con daño ambiental (caídas/fuego) ni contra muñecos de entrenamiento (`TargetDummy`), solo ocurre una vez por absorción y al terminarse el tiempo tu cuerpo sufre el bajón del esfuerzo: **pierdes el 50% de tu vida y el 50% de tu Ki**, quedas con **Debilidad III y Lentitud III por 3 minutos**, y entra un **cooldown de 5 minutos** (persistente incluso si mueres o te reconectas).

### 3. Modo Cooperativo (`Essential` y `e4mc`)
* **Sincronización completa y segura entre jugadores:** Los multiplicadores, el aura carmesí, la barra de duración y el Mini-HUD se mantienen sincronizados entre anfitrión e invitados al entrar, morir, reconectarse o cambiar de dimensión (Overworld, Namek, Habitación del Tiempo, Otro Mundo), con manejo seguro de paquetes en cliente y servidor dedicado.
* **Choque Cooperativo contra jefes:** Si tú y tu compañero golpean al mismo jefe dentro de la ventana de choque, se dispara un **Choque Divino Cooperativo** con un cooldown propio (`5.0s` por defecto) para que se vea épico sin saturar la cámara ni la pantalla.
* **Sin molestias ni fuego amigo en coop:** Las ondas expansivas en PvE ya no empujan a otros jugadores, aliados (`isAlliedTo`) ni mascotas domesticadas, y el sacudón de cámara para compañeros cercanos se redujo a un pulso suave (≤ 12 bloques).

### 4. Divine Clash y Tercera Persona (*Shoulder Surfing*)
* Reconoce **Modo Adrenalina**, **Poder Divino Absorbido**, la raza **Glind** y transformaciones divinas activas (SSJ Dios, Blue, Rosé, Ultra Instinto, Ultra Ego).
* **Golpes normales (*Better Combat*):** Generan **anillos circulares de onda expansiva limpios** con el color real del aura de cada jugador (anillo único en PvE y doble anillo en PvP) sin partículas molestas que tapen la mira.
* **Golpes críticos y PvP:** Disparan un choque pesado con *Impact Frame*, doble onda expansiva y lanzamiento con impacto contra bloques, calibrado para jugar cómodo en tercera persona y **Shoulder Surfing**.

### 5. Mini-HUD DBZ y Comandos
El **Mini-HUD** aparece de forma discreta solo para jugadores **Saiyan** cuando tienes Adrenalina o Ki Divino activo:

* **Comandos de interfaz (`/dmzgodui`):**
  * `/dmzgodui hud toggle` — Enciende o apaga el Mini-HUD.
  * `/dmzgodui hud always` — Deja el Mini-HUD siempre visible (solo para Saiyans).
  * `/dmzgodui hud corner <TOP_LEFT|TOP_RIGHT|BOTTOM_LEFT|BOTTOM_RIGHT>` — Cambia la esquina del Mini-HUD.
  * `/dmzgodui vignette toggle` — Activa o desactiva la viñeta carmesí en los bordes.
  * `/dmzgodui camerafx toggle` — Activa o desactiva el temblor de cámara y pulso de FOV.
* **Comandos del mod (`/dmzgod`):**
  * `/dmzgod status [jugador]` — Muestra Maestría Divina, estado actual, cooldown, vida/Ki de DMZ y configuración activa.
  * `/dmzgod stats [jugador]` — Muestra tus estadísticas acumuladas (absorciones, salvaciones mortales, abates).
  * `/dmzgod music <play|stop|mute>` — Controla o silencia la música del Modo Adrenalina.
  * `/dmzgod mastery <set|add> <jugador> <valor>` *(OP)*
  * `/dmzgod cooldown clear [jugador]` *(OP)*

---

## Instalación y notas para jugar con amigos

1. Requiere **Minecraft 1.20.1**, **Forge 47.3.0+** y **DragonMineZ 2.2.0+**.
2. **Importante en multijugador (`Essential` / `e4mc`):** El mod usa protocolo de red sincronizado, así que **tú y tus amigos deben tener exactamente el mismo `.jar`** instalado.
3. **Archivo de configuración:** Se genera en `config/dmzgodritualmastered-common.toml`. Si vienes de una versión anterior, borra ese archivo (o ajusta `adrenalineHealthThresholdPercent` a `25.0`) para que tome los valores actualizados de la `v1.5.0`.

---

## Idiomas incluidos
* **Español:** `es_cl`, `es_mx`, `es_es`, `es_ar`, `es_ec`, `es_uy`, `es_ve`
* **Inglés:** `en_us`
* **Portugués:** `pt_br`, `pt_pt`

---

## Compilación desde código fuente
```bash
./gradlew clean build

