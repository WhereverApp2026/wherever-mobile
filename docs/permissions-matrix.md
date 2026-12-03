# Permissions Matrix — vivo

> Constitución §6. Los permisos se piden en contexto y la app funciona sin ellos.

| Permiso | Cuándo se pide | Sin el permiso | Spec |
|---|---|---|---|
| `INTERNET` | siempre (normal) | — | nv-01 |
| `ACCESS_NETWORK_STATE` | siempre (normal, sin diálogo): detectar Sin conexión con `ConnectivityManager` | — | nv-16 |
| `POST_NOTIFICATIONS` | en `08_Permisos` (paso 3 del alta) con "Permitir y continuar"; si no se decidió ahí, al llegar a Inicio (Android 13+) | la app funciona; no hay push | nv-11, nv-46 |
| `ACCESS_COARSE_LOCATION` | en `08_Permisos` (paso 3 del alta) y en Inicio, tras la tarjeta que explica para qué (US-004); solo aproximada y mientras se usa la app. También al tocar «Usar mi ubicación» en la llegada a una parada (nv-30), solo para ese check-in, y en 44_NegUbic al tocar «Estoy en mi negocio» (nv-34) | recomendaciones generales; tras 2 rechazos solo un aviso que abre Ajustes (US-009) | nv-47, nv-30, nv-34 |
| `ACCESS_FINE_LOCATION` | solo al tocar «Iniciar ruta» en 15_Llegar o 14_MapaFull (nv-30, D-30k) o «Empezar» en Tu recorrido (nv-94), junto con la aproximada; se usa mientras 18_Navegando está abierta. La posición no se guarda ni se registra: viaja solo como `desde` a `GET /geo/ruta`. También al tocar «Estoy en mi negocio» en 44_NegUbic (nv-98, D-98a): una posición de GPS para el punto del local, que se publica en su ficha; no se registra ni se guarda aparte | navega con la aproximada (avanza a saltos) y lo avisa; en 44_NegUbic guarda la aproximada con aviso y «Abrir ajustes» | nv-30, nv-94, nv-98 |
| `CAMERA` | al tocar Escanear en 25_MiCodigo y «Escanear el código del negocio» en la llegada (nv-30): lo declara y lo pide en contexto el lector de ZXing (`zxing-android-embedded`). También al tocar el disparador de 71_Camara (nv-31): como el manifiesto ya lo declara, `TakePicture` lo necesita concedido. La foto de perfil usa la cámara del sistema (`TakePicture`) y el Photo Picker | Escanear queda deshabilitado; el código se escribe a mano en Agregar amigos. En 71_Camara se elige la foto de la galería | nv-20, nv-50, nv-31 |
| `READ_CONTACTS` | solo al tocar «Buscar en mis contactos» en 07_EncuentraAmigos (Agregar amigo → Mis contactos). Se leen solo los números, se mandan por HTTPS a `POST /personas/contactos` (el servidor los busca por HMAC y no los guarda) y la app no los guarda ni los registra | aviso propio; se agrega por usuario, código o QR | nv-20 |
| `USE_BIOMETRIC`, `USE_FINGERPRINT` | normales (sin diálogo): los agrega `androidx.biometric` (constitución E-05); se usan solo si la persona enciende «Desbloquear con huella o rostro» en Ajustes | la app abre sin bloqueo | 2026-11-23 |
| `NFC` | normal (sin diálogo): lo declara la PaymentSheet de Stripe (`com.stripe:paymentsheet`, E-08) para leer la tarjeta acercándola, dentro de la hoja; la app no lo usa ni ve la tarjeta | la tarjeta se escribe en la hoja de Stripe | nv-68 |

Medir antes de agregar un permiso nuevo; cada uno exige fila aquí (principio empírico §2.5).
