---
title: "08 - Análisis y Fortalecimiento de Seguridad"
tags:
  - security
  - owasp
  - hardening
  - csp
  - privacy
  - android
  - calculave
created: 2026-10-13
updated: 2027-01-01
author: "Luis David Rivero Carmona (@eLerivero)"
github: "https://github.com/eLerivero"
linkedin: "https://www.linkedin.com/in/luis-rivero-b88603241/"
---

# 08 - Análisis y Fortalecimiento de Seguridad en CalculaVE (v1.1.0)

> **Auditoría Técnica, Cumplimiento OWASP MASVS, Hardening de WebView/Android 16 y Cumplimiento Google Play**

---

## 1. Medidas de Fortalecimiento Implementadas (Hardening)

### A. Bloqueo Total de Copias de Seguridad y Transferencias D2D
En `android/app/src/main/AndroidManifest.xml` y `android/app/src/main/res/xml/data_extraction_rules.xml`:
- `android:allowBackup="false"`
- `android:fullBackupContent="false"` (Android 7–11)
- `android:dataExtractionRules="@xml/data_extraction_rules"` (Android 12–16, excluyendo `cloud-backup` y `device-transfer`)
- **Propósito:** Impide la extracción física vía `adb backup`, copias en la nube o transferencias dispositivo-a-dispositivo de los datos locales.

### B. Endurecimiento Explícito de `WebSettings` en `MainActivity.java`
En `MainActivity.hardenWebViewSettings()`:
- `setAllowFileAccess(false)` y `setAllowContentAccess(false)` (Capacitor sirve los activos locales mediante `https://localhost`, sin acceso al sistema de archivos).
- `setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW)`
- `setGeolocationEnabled(false)`
- `setSafeBrowsingEnabled(true)` (API 26+)

### C. Configuración de Seguridad de Red (`network_security_config.xml`)
- `cleartextTrafficPermitted="false"` global y por dominio (`dolarapi.com`, `criptoya.com`, `er-api.com`), bloqueando tráfico HTTP sin cifrar a nivel de sistema operativo.

### D. Política de Seguridad de Contenido (CSP) y Validación Defensiva
- CSP restrictiva en `index.html`: `default-src 'self' data:`, `frame-src 'none'`, `object-src 'none'`, `media-src 'none'`, `form-action 'none'`, `base-uri 'self'` y `connect-src` acotado únicamente a los 3 dominios oficiales de tasas.
- Sanitización HTML (`escapeHTML()`) al renderizar el historial local y validación numérica defensiva (`parseTasaValida()` + `Array.isArray()`) sobre todas las respuestas JSON externas antes de escribir en `localStorage`.
- Todos los enlaces externos utilizan `rel="noopener noreferrer"`.

### E. Monetización Transparente y Cumplimiento UMP / Google Play
- Integración de **Google AdMob** condicionada a **Google UMP (RGPD)**: solo se inicializa y solicitan anuncios si `canRequestAds === true` tras una consulta fresca.
- **Separación automática Debug / Release:** `CalculaVENative.isDebugBuild()` evalúa `ApplicationInfo.FLAG_DEBUGGABLE` para servir anuncios de prueba (`Test Ad`) en builds Debug y anuncios reales en Release, evitando tráfico inválido.
- Supresión formal de `FOREGROUND_SERVICE` y `SystemForegroundService` en `AndroidManifest.xml` para cumplir con las políticas de servicios en primer plano de API 34+.

### F. R8, Ofuscación y Eliminación de Logs en Producción
- En `android/app/build.gradle`: `minifyEnabled true` y `shrinkResources true`.
- En `android/app/proguard-rules.pro`: reglas R8 precisas (delegando en las *consumer rules* oficiales de Capacitor y Play Services Ads, preservando plugins y `@JavascriptInterface`) + eliminación de llamadas `Log.v/d/i`.

### G. Aislamiento de `FileProvider` y Disponibilidad Offline de Privacidad
- `android/app/src/main/res/xml/file_paths.xml` acotado exclusivamente a `<files-path>` y `<cache-path>`.
- `sw.js` (`calculave-v1.8`) precachea `privacy.html` junto con todos los activos locales para disponibilidad ininterrumpida offline en PWA (en Android nativo el Service Worker se desregistra automáticamente).

---

## 2. Matriz OWASP Mobile Top 10

| Riesgo OWASP Mobile | Estado en CalculaVE v1.1.0 |
| :--- | :--- |
| **M1: Improper Platform Usage** | Mitigado — Intents acotados, `FileProvider` no exportado, `FOREGROUND_SERVICE` suprimido, esquema HTTPS. |
| **M2: Insecure Data Storage** | Mitigado — `allowBackup="false"`, `fullBackupContent="false"`, `dataExtractionRules`, sin PII ni credenciales. |
| **M3: Insecure Communication** | Mitigado — `network_security_config.xml` + `MIXED_CONTENT_NEVER_ALLOW`; solo TLS/HTTPS. |
| **M4: Insecure Authentication** | N/A — Sin cuentas de usuario ni sesiones remotas. |
| **M5: Insufficient Cryptography** | Mitigado — Canales TLS estándar del sistema operativo; firma de producción con keystore dedicado. |
| **M6: Insecure Authorization** | N/A — Utilidad local sin privilegios remotos. |
| **M7: Client Code Quality** | Mitigado — Sanitización numérica estricta, `parseTasaValida()`, `escapeHTML()`, sin `eval()`. |
| **M8: Code Tampering** | Mitigado — Minificación, reducción de recursos y ofuscación R8 en compilación Release. |
| **M9: Reverse Engineering** | Mitigado — R8 activo + eliminación de logs de depuración en Release. |
| **M10: Extraneous Functionality** | Mitigado — Sin telemetría propia; único SDK de terceros es Google AdMob con consentimiento UMP declarado en `PRIVACY_POLICY.md` y Play Console Data Safety. |

---

## 3. Autoría

- **Desarrollador:** Luis David Rivero Carmona (@eLerivero)
- **Repositorio:** [https://github.com/eLerivero/calculave](https://github.com/eLerivero/calculave)
