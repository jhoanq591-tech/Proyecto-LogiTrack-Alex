# LogiTrack · Interfaz visual

Maqueta **enteramente visual** del proyecto LogiTrack: muestra todas las pantallas y el comportamiento del sistema con **datos de ejemplo**. No se conecta al backend de Spring Boot ni guarda nada: al recargar la página, los datos vuelven al inicio.

## Qué contiene

- Login y registro, con roles ADMIN y EMPLEADO y cuenta atrás del token de 15 minutos.
- Dashboard, categorías, bodegas, productos, movimientos (ENTRADA, SALIDA, TRANSFERENCIA y anulación), reportes y auditoría.
- Las mismas reglas del backend: stock insuficiente (400), capacidad de bodega (400), eliminaciones con datos asociados (409), acceso restringido (403) y sesión vencida (401).

En la demostración, cualquier correo y contraseña entran. Un correo que contenga «empleado» entra como EMPLEADO; cualquier otro, como ADMIN.

## Cómo ejecutarla

Requiere Node.js 20 o superior.

```bash
cd web
npm install
npm run dev
```

Para generar la versión estática:

```bash
npm run build
```

## Tecnología

Vite, React y TypeScript; animaciones con Motion; iconos de Lucide.

## Créditos

El estilo visual se inspira en «Admin File Manager Page Design Figma», de Haris UX UI, publicado en la comunidad de Figma con licencia [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Solo se toma la idea de composición (barra lateral lila, tarjetas pastel y tablas limpias); no se reutilizan sus ilustraciones.
