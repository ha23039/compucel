# Hoja de ruta

Así planeamos construir CompuCel. Vamos marcando cada punto cuando queda terminado y probado.

## Fase 0: análisis y diseño

- [x] Documento del proyecto con objetivos, alcance y arquitectura (Laboratorio 1)
- [x] Diseño de UI/UX en Figma con 52 pantallas en modo claro y oscuro (Laboratorio 2)

## Fase 1: app base con Firebase (Parcial 2)

- [x] Pantalla de inicio (splash) con el logo
- [x] Inicio de sesión con validaciones y opción de recordar usuario
- [x] Registro de usuarios con contraseña cifrada
- [x] Base de datos local con Room y remota con Cloud Firestore
- [x] Pantalla principal con menú y perfil editable
- [x] Gestión de clientes (agregar, consultar, editar, inactivar y eliminar)
- [x] Funcionamiento sin conexión con sincronización de cambios pendientes
- [x] Mapa con la ubicación del taller

## Fase 1b: módulos del proyecto final (app con Room y Firestore)

- [x] Inventario de repuestos: lista con búsqueda y filtros, detalle, formulario, eliminación y aviso de stock bajo
- [x] Técnicos: lista con filtro por estado, detalle con disponibilidad, formulario con DUI y especialidades, inactivar y activar
- [x] Movimientos de inventario: historial de solo lectura y registro automático desde las órdenes (el registro desde órdenes llega con ese módulo)
- [x] Órdenes de reparación (asignación de técnico, repuestos usados y estados)
- [x] Reportes con exportación
- [x] Roles de administrador y técnico, con el acceso de cada técnico a la app

## Fase 2: API REST de CompuCel

- [x] Base del proyecto Spring Boot con entidades de usuarios y clientes
- [x] Documentación de la API con Swagger
- [x] Endpoints de clientes y colección de Postman
- [ ] Autenticación con JWT
- [ ] Órdenes de reparación, inventario de repuestos y técnicos

## Fase 3: integración y despliegue

- [ ] Despliegue de la API en la nube (IaaS)
- [ ] App conectada a la API con sincronización local y remota
- [ ] Pruebas en un dispositivo físico

## Fase 4: entrega final

- [ ] Presentación del proyecto (semana 17)
- [ ] Video demostrativo y archivo ZIP del proyecto
