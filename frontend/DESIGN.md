# Guía visual de ISO-Guía 29110

Esta guía describe la implementación real. `diseño/DESING.md` se conserva solo como referencia visual externa, no como especificación de componentes o funcionalidades.

## Tokens y superficies

Los tokens se declaran en `src/index.css`. Usar variables, no duplicar colores:

| Token | Valor | Uso |
| --- | --- | --- |
| `--color-primary` | `#e60000` | Acciones principales y acentos |
| `--color-success` | `#166534` | Indicador de acceso de pago (texto e icono verde) |
| `--color-ink` | `#25282b` | Texto principal y superficies oscuras |
| `--color-body` | `#626262` | Texto secundario en superficies claras |
| `--color-mute` | `#666666` | Notas y placeholders en superficies claras |
| `--color-on-dark-muted` | `#bebebe` | Texto secundario de cabecera, estadísticas y pie oscuros |
| `--color-canvas` | `#ffffff` | Fondo claro |
| `--color-canvas-soft` | `#f2f2f2` | Fondo claro alternativo |

No reutilizar `--color-mute` sobre fondos oscuros. La fuente es Inter con alternativas de sistema; no se distribuye una fuente propietaria. Espacios: `--space-xxs` a `--space-3xl`; radios: `--radius-sm`, `--radius-card` y variantes pill.

## Componentes y clases reutilizables

`Speechmark`, en `src/components/Speechmark.tsx`, es decorativo y acepta `size="sm" | "md" | "lg"`. `FieldIcons.tsx` exporta iconos SVG decorativos con propiedades SVG, por ejemplo `SearchIcon` y `MailIcon`.

```tsx
import { Speechmark } from './components/Speechmark'
import { SearchIcon } from './components/FieldIcons'

<Speechmark size="sm" />
<div className="field">
  <label className="field-label" htmlFor="buscar">Buscar</label>
  <span className="field-control">
    <SearchIcon className="field-icon" />
    <input id="buscar" type="search" />
  </span>
</div>
<button type="button" className="button button-primary">Consultar</button>
```

Mantener asociación `htmlFor`/`id`, nombres accesibles y foco visible.

- Botones: `.button` más `.button-primary`, `.button-outline-dark`, `.button-outline-red` o `.button-outline-light`; tamaños `.button-sm` y `.button-block`.
- Pantallas: `.page`, `.page-head`, `.page-head-inner` y `.content-band`.
- Estados: `.empty-state`, `.org-notice`, `.org-notice-error`, `.status-page` y `.status-card`. Conservar `role="status"` para carga y `role="alert"` para errores.
- Organizaciones: `.org-layout`, `.org-list`, `.org-form-card`; tablas dentro de `.table-scroll` para desplazamiento interno.
- `Layout` contiene cabecera, navegación por rol, `Outlet` y pie. No sustituir `modulosPermitidos`, `ProtectedRoute`, `useAuth` ni las llamadas API al aplicar estilos.

## Adaptación real

- Hasta 1100 px: organizaciones pasa de dos columnas a una; formulario sin posición sticky.
- Hasta 1000 px: ajustes del hero y pie.
- Hasta 900 px: barra lateral se convierte en navegación horizontal con scroll interno; login de una columna. No hay menú hamburguesa.
- Hasta 760 px: tarjetas de una columna, buscador vertical y paginación adaptable. El buscador usa `flex: none` para no heredar altura de 320 px.
- Hasta 600 px: cabecera permite varias filas, marca sin contracción y acciones alineadas a la derecha; metadatos del usuario ocultos, acciones conservadas.
- Hasta 420 px: ajustes tipográficos y padding del login.

## Comprobaciones

Ejecutar desde `frontend`: `npm test`, `npm run lint`, `npm run build`.
`src/designTokens.test.ts` comprueba contraste mínimo 4.5:1 de textos secundarios sobre ambas superficies claras.
Probar cabecera, buscador, foco y navegación a 320, 375, 390, 768 y 1440 px. Confirmar recarga de `/biblioteca` con servidor SPA configurado; un build o Vite preview no demuestra por sí solo la configuración de cualquier servidor de producción.
Los módulos pendientes deben mantener su aviso; no se presentan como funcionalidad implementada.
