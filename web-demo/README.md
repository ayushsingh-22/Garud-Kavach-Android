# Garud Kavach Android: web demo

An interactive browser version of the Android app's **demo mode**, hosted on GitHub Pages so anyone can try the app without installing an APK.

It recreates the native screens for the five office roles (Super Admin, Manager, HR, Finance, Customer). It uses the same sample data as the app's `DemoStore` and the same Material 3 colour tokens as `core/designsystem`, in light and dark versions. All state lives in memory and resets on **Exit demo**.

| Android | Web demo |
|---|---|
| `core/network/.../demo/DemoStore.kt` | `src/data.js` |
| `core/designsystem` theme and components | `src/styles.css`, `src/ui.jsx` |
| Role NavHosts, drawer, bottom nav, chat, notifications | `src/App.jsx`, `src/chrome.jsx` |
| Feature and shared screens | `src/screens/*.jsx` |
| osmdroid live map | Leaflet with the same OpenStreetMap tiles |
| Vico trend chart | Inline SVG chart |

## Run locally

```bash
cd web-demo
npm install
npm run dev        # http://localhost:5173
npm run build      # static site in dist/
```

## Links

Routes are hash-based, so deep links work on any static host:

- `#/` opens the role picker.
- `#/<role>` opens that role's home screen.
- `#/<role>/<screen>` opens a specific screen, for example `#/superadmin/map` or `#/finance/invoices`.

## Deploy

`.github/workflows/web-demo.yml` builds this folder and publishes it to GitHub Pages on every push to `main` that touches `web-demo/`. Enable it once: **Settings → Pages → Build and deployment → Source: GitHub Actions**.
