<div align="center">
  <img src="src/main/resources/assets/dmzgodritualmastered/textures/mob_effect/divine_power.png" width="72" alt="Poder Divino Absorbido" />
  <h1>🔥 DMZ: God's Crimson Radiance</h1>
  <p><strong>Addon para Dragon Mine Z (MC 1.20.1 Forge)</strong></p>

  ![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-brightgreen)
  ![Loader](https://img.shields.io/badge/Loader-Forge-orange)
  ![Dragon Mine Z](https://img.shields.io/badge/Dragon%20Mine%20Z-2.2.x-red)
  ![Version](https://img.shields.io/badge/Version-1.4.3-gold)
</div>

---

*(English version below / Versión en inglés más abajo)*

## 🇪🇸 ¿De qué va este addon?

Inspirado en la mítica pelea de Goku contra Bills: cuando el tiempo del ritual de **Super Saiyajin Dios** llega a su recta final, ya no te destransformas en seco. Tu cuerpo pelea por retener esa energía con una transición orgánica hasta asentarse en **SSJ Dominado**... y si tienes suerte (o ya entrenaste tu cuerpo), te quedas con el poder del Dios en el pecho.

### ✨ Características principales

* **Transición natural (últimos 30s):** Vaivén moderado entre **SSJ God** y **SSJ** con relevo fluido de auras 3D (8 pasos sinusoidales) y transición progresiva de ojos hasta caer en **SSJ Dominado** al llegar a `0`.
* **Poder Divino Absorbido (5 minutos):** Al cerrar el ritual, puedes retener los multiplicadores del Dios en **SSJ Dominado (Poder Divino)**, encendiendo fuego en el pecho, un outline dorado con destellos carmesí, brasas ambientales sutiles y un icono personalizado con temporizador en pantalla.
* **Memoria corporal / Maestría Divina (`12%` → hasta `45%`):** Partes con un 12% de puro azar. Mientras más tiempo aguantes el buff encendido, más golpes metas (`+0.7%`) y más golpes te comas (`+0.7%`), tu cuerpo recuerda el ki divino y sube tu probabilidad hasta un tope de 45%.
* **Apagado progresivo y aviso sonoro:** En los últimos 12 segundos el outline divino se va afinando y apagando poco a poco en 24 etapas suaves, cerrando con un sonido sutil de energía apagándose al llegar a `00:00`.
* **Modo Adrenalina (premio al 100% de Maestría):** Al llegar al 100% de Maestría Divina, si recibes un golpe que te deja con poca vida (`<= 55%` HP) estando en **SSJ Dominado (Poder Divino)**, tienes una probabilidad configurable (`35%` por defecto) de desatar una **explosión de poder carmesí** y volver al **SSJ Dios** por **1 minuto y 30 segundos** con bono de velocidad de ataque (`+35%`) y movimiento (`+25%`).
* **Logros (Advancements) propios:** Incluye 3 logros bilingües (*¡Ya, deja de destruir cosas!* / *I will not let you destroy my world!*, *Memoria Divina* y *El último destello carmesí*).
* **Todo configurable:** Probabilidades, duración, tasas de maestría, Modo Adrenalina, partículas, colores y sonidos editables en `config/dmzgodritualmastered-common.toml`.

### 🛠️ Comandos `/dmzgod`

| Comando | Permiso | Qué hace |
| :--- | :---: | :--- |
| `/dmzgod status` o `/dmzgod mastery` | Todos | Muestra tu Maestría Divina actual, probabilidad real y si el buff está activo. |
| `/dmzgod mastery set <jugador> <0-100>` | OP | Ajusta la Maestría Divina a un valor exacto. |
| `/dmzgod mastery add <jugador> <cantidad>` | OP | Suma o resta Maestría Divina. |
| `/dmzgod test flicker [jugador]` | OP | Salta directo a los últimos 30s del ritual (estando en SSJ God). |
| `/dmzgod test divine [jugador] [minutos]` | OP | Activa directo el **SSJ Dominado (Poder Divino)** para probar visuales o sacar capturas. |
| `/dmzgod test adrenaline [jugador] [seg]` | OP | Activa directo el **Modo Adrenalina** (SSJ God + velocidad) para probarlo al instante. |
| `/dmzgod music play/stop [jugador]` | Todos / OP | Reproduce o detiene **HERO ~Song of Hope~ (FLOW)** al instante. |
| `/dmzgod test clear [jugador]` | OP | Limpia el estado de Poder Divino o Adrenalina activo. |

### 📦 Instalación

1. Instala **Minecraft Forge 1.20.1** y **Dragon Mine Z 2.2.x**.
2. Descarga el `.jar` más reciente desde la pestaña **[Releases](../../releases)**.
3. Colócalo en tu carpeta `mods` y listo. *(Si actualizas desde `v1.2.1`, borra tu `dmzgodritualmastered-common.toml` antiguo para que se generen las opciones nuevas).*

---

## 🇺🇸 What is this addon?

Inspired by Goku's iconic fight against Beerus: when the **Super Saiyan God** ritual timer runs out, you no longer drop out of the form abruptly. Instead, your body goes through an organic transition into **Mastered SSJ**—and if luck (or your training) is on your side, you absorb the God's power and keep fighting with it.

### ✨ Key Features

* **Organic Transition (last 30s):** Smooth back-and-forth between **SSJ God** and **SSJ** with an 8-step sinusoidal 3D aura relay and gradual eye color transition before settling into **Mastered SSJ**.
* **Absorbed Divine Power (5 minutes):** Retain the God's multipliers inside **Mastered SSJ (Divine Power)**, complete with a chest flame burst, golden-crimson outline, subtle ambient embers (positioned low so they won't block 1st-person view), and a custom status icon with a live timer.
* **Body Memory / Divine Mastery (`12%` → up to `45%`):** Starts at a base 12% RNG chance. Holding the buff active, landing hits (`+0.7%`), and taking hits (`+0.7%`) trains your body to remember the divine ki, scaling your absorption chance up to 45%.
* **Gradual Fade-out & Audio Cue:** During the final 12 seconds, the divine outline smoothly thins out over 24 steps, ending with a subtle power-down sound when the timer hits `00:00`.
* **Adrenaline Mode (100% Mastery Reward):** At 100% Divine Mastery, dropping to low HP (`<= 55%`) while in **Mastered SSJ (Divine Power)** gives you a configurable chance (`35%` default) to unleash a **crimson power explosion** and reignite **Super Saiyan God** for **1m 30s** with bonus attack speed (`+35%`) and movement speed (`+25%`).
* **Custom Advancements:** Includes 3 bilingual advancements (*I will not let you destroy my world!*, *Divine Memory*, and *The Last Crimson Flash*).
* **Fully Configurable:** Tweak every chance, timer, mastery rate, Adrenaline bonus, particle, color, and sound in `config/dmzgodritualmastered-common.toml`.

### 🛠️ `/dmzgod` Commands

| Command | Permission | Description |
| :--- | :---: | :--- |
| `/dmzgod status` or `/dmzgod mastery` | Everyone | Displays your current Divine Mastery, actual chance, and buff status. |
| `/dmzgod mastery set <player> <0-100>` | OP | Sets a player's Divine Mastery to an exact percentage. |
| `/dmzgod mastery add <player> <amount>` | OP | Adds or subtracts Divine Mastery. |
| `/dmzgod test flicker [player]` | OP | Jumps straight to the final 30s of an active SSJ God ritual. |
| `/dmzgod test divine [player] [minutes]` | OP | Instantly triggers **Mastered SSJ (Divine Power)** for quick testing or screenshots. |
| `/dmzgod test adrenaline [player] [sec]` | OP | Instantly triggers **Adrenaline Mode** (SSJ God + speed boosts) for testing. |
| `/dmzgod music play/stop [player]` | Everyone / OP | Plays or stops **HERO ~Song of Hope~ (FLOW)** on demand. |
| `/dmzgod test clear [player]` | OP | Clears any active Divine Power or Adrenaline state. |

### 📦 Installation

1. Make sure you have **Minecraft Forge 1.20.1** and **Dragon Mine Z 2.2.x** installed.
2. Download the latest `.jar` from the **[Releases](../../releases)** tab.
3. Drop it into your `mods` folder and play. *(If updating from `v1.2.1`, delete your old `dmzgodritualmastered-common.toml` so the new config options generate cleanly).*


---

### 🎵 Créditos de música / Music Credits
* **"HERO ~Song of Hope~"** por **FLOW** (*Dragon Ball Z: Battle of Gods*). Todos los derechos pertenecen a sus respectivos autores; incluido/soportado únicamente con fines personales y sin ánimo de lucro.
