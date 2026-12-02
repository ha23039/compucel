# Registro de cambios

Aquí anotamos los cambios importantes de cada versión. El formato se basa en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/) y usamos [versionado semántico](https://semver.org/lang/es/).

## [Sin publicar]

### Agregado

- Órdenes de reparación: lista con búsqueda por folio, cliente o dispositivo y filtros por estado o "Sin asignar"; detalle con cliente, dispositivo y falla, cotización, técnico y repuestos usados.
- Asistente de tres pasos para crear la orden (cliente, dispositivo y falla, cotización con resumen) y edición en una sola pantalla. El folio es correlativo (OR-0001).
- Cambio de estado con las transiciones permitidas (Pendiente, En progreso, Completada, Cancelada). Para empezar la orden hace falta un técnico.
- Asignación de técnico: solo disponibles y con la especialidad de la categoría; los demás salen deshabilitados con su motivo.
- Repuestos en la orden: descuentan stock en una sola operación y no dejan pasar más de lo disponible. Al cancelar, el inventario recupera las unidades y el diálogo avisa cuántas.
- El detalle del repuesto muestra lo comprometido en órdenes abiertas; eliminar un repuesto o inactivar un técnico avisa si tienen órdenes abiertas.
- Reportes: índice y seis reportes (reparaciones por estado, ingresos, repuestos más utilizados, órdenes sin asignar, productividad por técnico y estado de inventario). Filtro Hoy, 7 días, Mes o Rango de fechas, y exportación a CSV con botón Compartir.
- Las órdenes guardan cuándo se cerraron (base local en versión 6), para que los ingresos y la productividad se cuenten por fecha de cierre.
- Órdenes en la sincronización y en las reglas de Firestore (`ordenes`, `ordenesRepuestos`). Base de datos local en versión 5.
- Roles de Administrador y Técnico. El registro público crea Administradores; solo el Administrador crea cuentas de técnico, dentro del alta o edición del técnico (sección "Acceso a la app": correo y contraseña temporal) y puede restablecerles la contraseña.
- Vistas del Técnico: barra inferior con Mis órdenes, Repuestos y Cuenta. Mis órdenes muestra solo sus órdenes con el resumen de pendientes y en progreso; el detalle tiene un botón contextual (Iniciar reparación, Marcar como completada), llamada al cliente y agregar repuestos. Los repuestos son de solo lectura. No ve clientes, técnicos ni reportes.
- El Técnico no puede cancelar ni tocar órdenes ajenas (se valida también en los repositorios). Su teléfono solo descarga sus órdenes, y si el administrador lo inactiva la sesión se cierra.
- Base de datos local en versión 7 (rol y ficha de la cuenta, acceso del técnico, teléfono del cliente en la orden) y prueba de que una instalación de la v0.3.0 llega a la versión actual con sus datos.
- Sincronización automática: los cambios pendientes se envían solos al volver internet y al abrir la app con conexión, con un aviso de cuántos se enviaron.
- Inicio del Administrador con el resumen de órdenes (pendientes, en progreso y sin asignar) y el acceso rápido a Servicios como tarjeta, como los demás.
- Historial de órdenes en el detalle del cliente (cada tarjeta abre la orden).
- Detalle del técnico con estadísticas por periodo (7 días, mes o todo: reparaciones completadas, tiempo promedio, repuestos usados, órdenes en progreso) e historial de reparaciones.
- El registro rechaza símbolos raros: nombres y apellidos solo llevan letras (con tildes) y espacios, y el negocio letras, números y espacios. La contraseña ya aceptaba solo letras y números.
- El registro pide nombres, apellidos, nombre del negocio y teléfono. Base de datos local en versión 8 (negocio y teléfono de la cuenta); `usuarios` acepta esos dos campos en las reglas de Firestore.
- Catálogo de servicios con operaciones para agregar, editar y eliminar; se guarda en Room y se sincroniza con Firestore. Se abre desde Más y desde el acceso rápido de Inicio (la barra inferior ya tiene sus 5 pestañas). Base de datos local en versión 9 (tabla `servicios`).

## [0.3.0] - 2026-10-24

Primera versión de la app, entregada en el Parcial 2.

### Agregado

- Pantalla de inicio (splash) con el logo de CompuCel.
- Inicio de sesión con correo y contraseña, validaciones y chip Recordarme. La contraseña recordada se guarda cifrada con el Android Keystore.
- Registro de usuarios con correo, nombre completo, contraseña y confirmación. Las contraseñas se guardan con BCrypt.
- Base de datos local con Room y remota con Cloud Firestore.
- Inicio con resumen de clientes, accesos rápidos, aviso de cambios pendientes y banner sin conexión.
- Menú de la barra superior con Perfil, Ubicación del taller y Cerrar sesión.
- Gestión de clientes: lista con búsqueda y filtros, detalle, agregar, editar, inactivar y eliminar.
- Funcionamiento sin conexión con cambios pendientes y botón "Sincronizar ahora".
- Perfil con cambio de nombre y de contraseña, apariencia clara, oscura o del sistema, y estado de sincronización.
- Pantalla de sincronización con pendientes por módulo y errores.
- Mapa con la ubicación del taller y los tipos de mapa.
- Base de la API REST con Spring Boot: entidades de usuario y cliente, BCrypt y Swagger.
- Endpoints de clientes en la API (listar, buscar, crear o reemplazar y eliminar) y colección de Postman.
- Reglas de Firestore y documento de arquitectura.

## [0.2.0] - 2026-09-19

Diseño de la interfaz (Laboratorio 2). No incluye código.

### Agregado

- Sistema de diseño en Figma: colores claro y oscuro, tipografía Inter, espaciado, radios y componentes.
- 52 pantallas en modo claro y oscuro: autenticación, inicio, clientes, órdenes de reparación, inventario, técnicos, reportes y cuenta.
- Archivo de diseño: [CompuCel en Figma](https://www.figma.com/design/VSeVRwc7lqx1PfJ2wSAE4E).

## [0.1.0] - 2026-08-30

Documento del proyecto (Laboratorio 1, semana del 24 al 30 de agosto). No incluye código.

### Agregado

- Objetivos, alcance, módulos y restricciones de CompuCel.
- Arquitectura propuesta: base local con sincronización, modelo DAO y API REST desplegada en la nube.
