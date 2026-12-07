# Guía de operación

## 1. Primer ingreso
1. Entra a `/admin` con el usuario propietario (`owner` y la contraseña definida en `BOOTSTRAP_OWNER_PASSWORD`).
2. **Configuración → Mi contraseña**: cámbiala de inmediato.
3. **Configuración → Tienda**: nombre comercial, número de WhatsApp Business (con lada: `521…`), dirección,
   horarios y umbral de existencia baja.
4. **Usuarios**: crea una cuenta por persona. Nunca compartan cuentas: cada movimiento queda registrado a nombre
   de quien lo hizo.

| Rol | Para quién |
|---|---|
| Propietario | Acceso total; único que asigna Propietario/Gerente y configura la tienda |
| Gerente | Operación completa: productos, inventario, pedidos y usuarios operativos |
| Catálogo | Productos, categorías y fotografías (ve existencias, no las modifica) |
| Inventario | Entradas, salidas y ajustes |
| Pedidos | Confirmar, preparar, entregar y cancelar pedidos |

## 2. Captura de productos (sin Excel previo)

Empieza con **30–50 productos** representativos; ajusta el proceso y después captura el resto.

Por cada pieza física:
1. **Identifica** el producto y agrúpalo: un "producto" es el modelo comercial; cada talla/modelo/acabado vendible
   es una **variante** con su propio SKU y existencia.
2. **Asigna el SKU** con el formato `CAT-0000` y, para variantes, un sufijo: `ANI-0001-07` (talla 7).
   Prefijos sugeridos: `ANI` anillos, `ARE` aretes, `COL` collares, `PUL` pulseras, `DIJ` dijes, `CAD` cadenas.
   Etiqueta físicamente la pieza o su bolsa con el SKU.
3. **Fotografíala** (ver estándar abajo) y nombra el archivo con el SKU: `ani-0001.webp`.
4. **Productos → Nuevo producto**: categoría, nombre, precio, material **verificado** (sólo "Plata 925" si está
   comprobado), acabado, peso si lo conoces, descripción.
   - Sin tallas (aretes, dijes): deja desmarcado "tiene variantes" y escribe la existencia inicial.
   - Con tallas/modelos: marca "tiene variantes", guarda y agrega cada variante con su existencia inicial.
5. **Fotografías**: súbelas en la pestaña del producto y elige la principal.
6. **Publica** (casilla "Publicado") cuando tenga foto, precio y existencias.

Al terminar, **Productos → Exportar CSV** te da el catálogo completo en Excel.

| Campo | Ejemplo |
|---|---|
| Código | ANI-0001 |
| Producto | Anillo corazón |
| Categoría | Anillos |
| Material | Plata 925 |
| Precio | 599 |
| Variante (talla) | 7 → SKU ANI-0001-07 |
| Existencia | 2 |
| Fotografía | ani-0001.webp |

## 3. Estándar fotográfico
- Fondo blanco o neutro, sin sombras duras; misma iluminación en toda la sesión.
- Por producto: **principal** (frente), **detalle** (piedra, grabado, cierre) y **escala** (en mano o junto a una
  referencia) cuando aplique.
- Formato cuadrado, mínimo 1200×1200 px; exporta en **WebP** (calidad ~80) para que pese menos de 500 KB.
- Formatos aceptados: JPG, PNG, WebP; máximo 5 MB.

## 4. Inventario
- La existencia **nunca se edita**: se registra un movimiento (Inventario → Movimiento).
  - *Entrada por compra*: llegó mercancía del proveedor.
  - *Devolución*: un cliente regresó una pieza.
  - *Ajuste (+/−)*: conteo físico, daño, extravío. **Requiere motivo.**
  - *Venta*: venta directa en mostrador sin pedido.
- Si te equivocas, registra un movimiento compensatorio (no se pueden borrar).
- **Disponible = existencia − reservado.** Lo reservado está apartado para pedidos confirmados.

## 5. Pedidos por WhatsApp
1. El cliente arma su lista en la tienda en línea y pulsa "Enviar por WhatsApp": se registra la solicitud
   (`PED-…`) y se abre WhatsApp con el mensaje. **Una solicitud no aparta mercancía.**
2. En **Pedidos → Pendiente**, revisa y pulsa **Confirmar y apartar**: el sistema reserva las piezas (si alguna ya
   no está disponible, lo indica y no aparta nada).
3. Usa **Avisar al cliente por WhatsApp**: el mensaje se genera según el estado.
4. **Listo para recoger** → cuando el cliente pague y recoja, **Registrar entrega**: sale definitivamente del
   inventario.
5. **Cancelar** libera lo apartado. Las solicitudes sin confirmar expiran solas a las 48 horas.

## 6. Rutina sugerida
- Diario: revisar solicitudes pendientes y pedidos listos.
- Semanal: revisar "existencias bajas" en el resumen e inventario.
- Mensual: conteo físico de una categoría y ajustes con motivo; revisar la bitácora de auditoría.
