# WhatsAutoAgent — Agente Autónomo de Respuestas para WhatsApp (Android)

Aplicación nativa de Android (`com.whatsauto.agent`) escrita en **Kotlin 2.0 + Jetpack Compose (Material 3)** que intercepta notificaciones entrantes de **WhatsApp** y **WhatsApp Business** sin necesidad de root ni APIs de pago, y responde automáticamente según reglas locales configurables.

---

## Características principales

- **100% local y sin costo:** motor de decisión en el dispositivo (`RuleMatcherEngine`) con normalización de tildes, mayúsculas y puntuación.
- **Soporte nativo sin root:** usa `NotificationListenerService` + `RemoteInput` para responder directamente a través de la acción rápida oficial de WhatsApp y WhatsApp Business.
- **Anti-spam y anti-bucles:**
  - Caché LRU/TTL por hash de notificación para evitar respuestas duplicadas.
  - Cooldown configurable por contacto (por defecto 3 minutos).
  - Retardo humano configurable antes de enviar (por defecto 2 segundos).
  - Ignora chats grupales por defecto, notificaciones resumen y mensajes antiguos.
  - Lista negra o lista blanca de contactos y horario activo opcional.
- **5 reglas listas para usar desde el primer segundo:** Saludo, Precios/Costos, Horarios/Ubicación, Urgencias/Llamadas y Respuesta General de respaldo (inactiva por defecto).
- **Variables dinámicas:** `{nombre}`, `{hora}` y `{fecha}`.
- **Probador integrado:** simula mensajes entrantes en tiempo real para verificar qué regla responde antes de activar el agente.

---

## Cómo descargar el APK desde GitHub Actions

1. Abre el repositorio en GitHub y entra a la pestaña **Actions**.
2. Selecciona la ejecución más reciente del workflow **Android Debug Build** con estado verde (✔).
3. En la sección **Artifacts**, descarga **`WhatsAutoAgent-debug-apk`**.
4. Descomprime el archivo `.zip`, transfiere `app-debug.apk` a tu teléfono Android e instálalo (habilitando *Instalar aplicaciones desconocidas* si Android lo solicita).

### Compilar localmente

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

El APK se generará en `app/build/outputs/apk/debug/app-debug.apk`.

---

## Cómo otorgar los 3 permisos en Android

Al abrir **WhatsAutoAgent**, el **Centro de Permisos Inteligente** en la pestaña **Panel** detecta automáticamente qué permisos faltan y te lleva con 1 toque a cada ajuste:

1. **Acceso a Notificaciones (Obligatorio):** activa **WhatsAutoAgent (Autorrespuesta)** en *Acceso a notificaciones* para leer mensajes entrantes y responder.
   > **Nota en Android 13, 14 y 15 (Ajustes restringidos):** si Android bloquea el interruptor por tratarse de un APK instalado fuera de Play Store, ve a *Ajustes > Aplicaciones > WhatsAutoAgent*, toca el menú de tres puntos (`⋮`) en la esquina superior derecha y selecciona **Permitir ajustes restringidos**. Luego vuelve y activa el permiso.
2. **Notificaciones de la App (Obligatorio en Android 13+):** permite mostrar la notificación discreta del servicio activo con el botón rápido **Pausar**.
3. **Ignorar optimización de batería (Recomendado 24/7):** evita que Android detenga el servicio cuando bloqueas la pantalla.

---

## Consejos para evitar cierres en segundo plano por fabricante

- **Xiaomi / Redmi / POCO (MIUI / HyperOS):**
  - *Ajustes > Aplicaciones > Administrar aplicaciones > WhatsAutoAgent*:
    - Activar **Inicio automático**.
    - En **Ahorro de batería**, seleccionar **Sin restricciones**.
  - En la vista de apps recientes, mantén pulsada la tarjeta de WhatsAutoAgent y toca el **candado** para fijarla en memoria.
- **Samsung (One UI):**
  - *Ajustes > Aplicaciones > WhatsAutoAgent > Batería* → seleccionar **Sin restricciones**.
  - *Ajustes > Cuidado del dispositivo > Batería > Límites de uso en segundo plano > Aplicaciones nunca inactivas* → añadir **WhatsAutoAgent**.
- **Motorola / Android stock:**
  - *Ajustes > Aplicaciones > WhatsAutoAgent > Batería de la app* → seleccionar **Sin restricciones**.
  - Desactivar **Pausar actividad de la app si no se usa**.

---

## Stack técnico

- Kotlin 2.0.21, Coroutines & `StateFlow`
- Jetpack Compose + Material 3 (Dark Mode)
- Room + KSP (`room.generateKotlin=true`)
- Jetpack DataStore (Preferences)
- Inyección de dependencias manual (`AppContainer`)
- `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`
