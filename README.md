# CalculaVE · Calculadora Venezolana de Porcentajes, Tasas & IVA

[![Licencia: MIT](https://img.shields.io/badge/Licencia-MIT-emerald.svg)](LICENSE)
[![Versión](https://img.shields.io/badge/Versión-1.2.1-10b981.svg)](package.json)
[![Autor](https://img.shields.io/badge/Autor-Luis%20David%20Rivero%20Carmona-blue.svg)](https://github.com/eLerivero)
[![GitHub](https://img.shields.io/badge/GitHub-@eLerivero-181717?logo=github)](https://github.com/eLerivero)
[![LinkedIn](https://img.shields.io/badge/LinkedIn-Luis%20Rivero-0A66C2?logo=linkedin)](https://www.linkedin.com/in/luis-rivero-b88603241/)
[![Offline First](https://img.shields.io/badge/Arquitectura-100%25%20Offline-success.svg)](#-arquitectura-técnica)
[![Capacitor Android](https://img.shields.io/badge/Android-Capacitor%207%20%7C%20SDK%2036-brightgreen.svg)](android/)

**CalculaVE** es una aplicación financiera y PWA diseñada para el ecosistema económico venezolano. Combina una estética **Fintech minimalista** (iconografía vectorial SVG sin emojis, Modo Claro y Modo Oscuro con sincronización nativa de barras del sistema) con cálculo instantáneo de porcentajes, descuentos, **IVA (16%)**, **IGTF (3% sobre base + IVA)**, **USDT P2P (Compra y Venta en Binance P2P)** con brecha cambiaria y ahorro real, operando **100% offline** para cálculos locales y sincronizando tasas públicas en vivo.

---

## Capturas de Pantalla (v1.2.0)

| Modo Claro (Fintech) | Modo Oscuro (Fintech) | Vender USDT · Brecha | Comprar USDT · P2P | Guía Interactiva |
| :---: | :---: | :---: | :---: | :---: |
| <img src="store-assets/screenshot_1.png" alt="CalculaVE Modo Claro" width="180" /> | <img src="store-assets/screenshot_2.png" alt="CalculaVE Modo Oscuro" width="180" /> | <img src="store-assets/screenshot_3.png" alt="Vender USDT y Brecha" width="180" /> | <img src="store-assets/screenshot_4.png" alt="Comprar USDT Binance P2P" width="180" /> | <img src="store-assets/screenshot_5.png" alt="Guía interactiva de 5 pasos" width="180" /> |

---

## Autor & Desarrollador Principal

- **Nombre:** Luis David Rivero Carmona
- **Portafolio Oficial:** [miportafolio-mu-three.vercel.app](https://miportafolio-mu-three.vercel.app)
- **GitHub:** [@eLerivero](https://github.com/eLerivero)
- **LinkedIn:** [linkedin.com/in/luis-rivero-b88603241](https://www.linkedin.com/in/luis-rivero-b88603241/)
- **Repositorio Oficial:** [https://github.com/eLerivero/calculave](https://github.com/eLerivero/calculave)
- **Ubicación:** Caracas, Venezuela

---

## Características Principales (v1.2.0)

- **Diseño Fintech Minimalista (Modo Claro & Oscuro):**
  - Interfaz limpia sin cajas anidadas en móvil, iconografía vectorial SVG (sin emojis) y tipografía numérica tabular.
  - Sincronización nativa Edge-to-Edge de la barra de estado y barra de navegación en Android 7–16 (`WindowInsetsControllerCompat`).
  - Persistencia inmediata en `localStorage` sin parpadeos (*Zero-FOUC*).
- **Tasas Multimoneda en Vivo con TTL Inteligente:**
  - **BCV (USD y Euro)**, **Dólar Paralelo**, **USDT Binance P2P (`bid` venta y `ask` compra)** y **Tasa Manual** con atajos rápidos (`+3%`, `+5%`, `+10%`).
  - Sincronización paralela con timeout de 4.5s, respaldo automático (`open.er-api.com`), validación defensiva de rangos y caché inteligente (TTL de 5 min en apertura silenciosa + botón de refresco inmediato).
- **Conversión, Descuentos e Impuestos Venezolanos:**
  - Conversión bidireccional instantánea Divisa ↔ Bolívares.
  - Panel de **% Descuento** colapsable por defecto para mantener toda la app visible en una sola pantalla.
  - Toggles de **+ IVA 16%** e **+ IGTF 3%** (calculado sobre `subtotal + IVA` cuando ambos están activos).
  - Historial local de hasta 15 cálculos que restaura monto, tasa, descuento e impuestos con un toque.
- **USDT P2P · Compra, Venta y Brecha Cambiaria:**
  - Sincronizado automáticamente con tu cálculo principal al abrir el modal.
  - **Vender USDT:** Usa la tasa de venta (`bid`), calcula cuántos USDT vender cubriendo la comisión y muestra el **ahorro real frente a pagar en divisas en efectivo**.
  - **Comprar USDT:** Usa la tasa de compra (`ask`), calcula los **USDT netos** a recibir tras la comisión y muestra el **costo efectivo por USDT**.
- **Copia Rápida, Recibo Imagen y Guía Interactiva:**
  - Copia en 1 toque para **Pago Móvil**, **Binance P2P** (formato decimal plano) o **Divisa**.
  - Compartir por WhatsApp en 3 plantillas o como **Recibo en Imagen PNG** generado 100% offline con HTML5 Canvas.
  - **Guía interactiva de 5 pasos** automática en la primera visita y repetible en cualquier momento.
- **Actualizaciones Automáticas, Privacidad y Rendimiento:**
  - **Google Play In-App Updates** (`play:app-update:2.1.0`): avisa automáticamente dentro de la app cuando existe una nueva versión disponible en Play Store.
  - Sin cuentas ni backend propio; `allowBackup="false"`, `fullBackupContent="false"`, `dataExtractionRules`, `WebSettings` endurecidos y `network_security_config.xml` HTTPS estricto.
  - **Google AdMob + UMP (RGPD)** con detección automática de modo prueba en builds Debug y anuncios reales en Release, sin permiso `FOREGROUND_SERVICE`.

---

## Instalación y Compilación

### 1. Instalar como PWA (Web / iOS / Android)
- **iPhone / iPad:** Abre en Safari → **Compartir** → **Añadir a pantalla de inicio**.
- **Android / Escritorio:** Abre en Chrome / Edge / Brave → **Instalar aplicación**.

### 2. Compilar para Android (Capacitor 7 · SDK 36)

```bash
# Instalar dependencias
npm install

# Construir www/ y sincronizar con el proyecto Android
npm run cap:sync

# Compilar AAB y APK Release firmados y optimizados con R8
npm run build:release

# Abrir proyecto nativo en Android Studio
npm run cap:android
```

Salidas generadas:
- Google Play App Bundle: `android/app/build/outputs/bundle/release/app-release.aab`
- APK Release firmado: `android/app/build/outputs/apk/release/app-release.apk`

---

## Arquitectura Técnica

```text
calculave/
├── index.html               # App principal Zero-CDN (UI Fintech + JS + SVG)
├── privacy.html             # Política de privacidad offline/web
├── manifest.webmanifest     # Manifiesto PWA
├── sw.js                    # Service Worker (caché calculave-v1.9)
├── capacitor.config.json    # Configuración Capacitor (esquema HTTPS)
├── package.json             # Dependencias y scripts de build/release (v1.2.0)
├── app-ads.txt              # Verificación oficial de Google AdMob
├── store-assets/            # Capturas oficiales v1.2.0 y assets de Play Store
├── scripts/
│   ├── build.js             # Empaquetado a www/
│   └── generar-keystore.sh  # Generación de keystore de producción
├── www/                     # Salida generada (no editar manualmente)
├── android/                 # Proyecto nativo Android (Gradle, R8, MainActivity.java)
├── docs-obsidian/           # Documentación técnica detallada
└── PRIVACY_POLICY.md        # Declaración y guía Data Safety para Google Play
```

---

## Licencia

Distribuido bajo licencia **MIT**. Consulta [LICENSE](LICENSE) para más detalles.
Desarrollado por **[Luis David Rivero Carmona](https://github.com/eLerivero)**.
