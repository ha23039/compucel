# Arquitectura de la app (fase 1)

En esta primera versión la app guarda los datos en el teléfono con Room y en la nube con Cloud Firestore. La idea que seguimos es simple: **el teléfono manda**. Todo se escribe primero en la base local y después se intenta enviar a la nube. Si no hay internet, el cambio queda marcado como pendiente y se envía más tarde.

## Capas

```
ui/            Pantallas (Activities y Fragments)
datos/         Repositorios y sincronización
  local/       Room: AppDatabase, entidades y DAOs
  remoto/      RemotoDatos (interfaz) y FirestoreRemoto
util/          Validaciones, BCrypt, cifrado local y sesión
```

Las pantallas solo hablan con los repositorios (`UsuarioRepositorio`, `ClienteRepositorio`, `ServicioRepositorio` y `Sincronizador`). Los repositorios usan Room y una implementación de `RemotoDatos`. Hoy esa implementación es `FirestoreRemoto`; en la fase 2 vamos a escribir otra que hable con la API REST de CompuCel, sin cambiar las pantallas.

Room nunca se usa en el hilo principal: los repositorios trabajan en un hilo aparte y las pantallas observan los datos con `LiveData`.

## Flujo de escritura sin conexión

1. Se guarda el registro en Room con `estadoSync = PENDIENTE`.
2. Si hay internet, se envía a Firestore. Solo cuando Firestore confirma, el registro pasa a `SINCRONIZADO`.
3. Si no hay internet, o la nube no responde en 15 segundos, el registro sigue `PENDIENTE`. En la lista se ve la nube ámbar y en Inicio el contador de pendientes.
4. Desde **Perfil** o **Sincronización**, el botón "Sincronizar ahora" reenvía todo lo pendiente.

Algunas reglas que tomamos:

- El id de cada cliente y servicio es un UUID que se genera en el teléfono y se usa igual en Firestore. Así, reintentar un envío no crea duplicados.
- Un cambio pendiente en el teléfono nunca se sobrescribe con lo que viene de la nube.
- Al eliminar sin conexión, el cliente se marca como eliminado y desaparece de la lista; se borra de Room cuando la nube confirma el borrado.
- Desactivamos la caché propia de Firestore para que la única base local sea Room y los pendientes se vean en la app.

## Contraseñas

- En Room y en Firestore la contraseña se guarda solo como **hash BCrypt** (`$2a$10$...`), el mismo formato que usa la API de la clase. Al iniciar sesión se compara la contraseña escrita con el hash; nunca se guarda en texto plano.
- La opción **Recordarme** guarda el correo y la contraseña en SharedPreferences, pero la contraseña va **cifrada con AES/GCM** y la clave de cifrado vive en el Android Keystore, que no permite sacarla del teléfono. Esto permite rellenar el campo al volver a abrir la app.

## Inicio de sesión sin conexión

El inicio de sesión revisa primero la base local. Si el usuario ya entró alguna vez en este teléfono, puede volver a hacerlo sin internet. El registro de una cuenta nueva sí necesita internet, porque hay que comprobar que el correo no exista en la nube.

## Mapa

La pantalla "Ubicación del taller" usa Google Maps (`SupportMapFragment`) con un marcador de CompuCel y el menú para cambiar el tipo de mapa. La clave de Maps está restringida a nuestro paquete y a la huella SHA-1 de cada equipo de desarrollo.

## Roles

Hay dos roles, **Administrador** y **Técnico** (matriz de permisos en el PRD, sección 2.2). La cuenta guarda su `rol` y, si es técnico, el `tecnicoId` de su ficha; las cuentas anteriores a los roles son Administrador. La sesión abierta recuerda ambos datos y la barra de navegación cambia según el rol: el Técnico solo ve Mis órdenes, Repuestos (solo lectura) y Cuenta.

- El registro público crea Administradores. Un técnico entra con la cuenta que le crea el Administrador en la sección "Acceso a la app" del alta (necesita internet para comprobar que el correo esté libre). La contraseña temporal se cambia desde Cuenta, o el Administrador la restablece.
- Los permisos viven en `Permisos` y los repositorios los comprueban: el Técnico solo inicia o completa y agrega repuestos en las órdenes asignadas a él; cancelar es del Administrador.
- El teléfono del Técnico solo descarga sus órdenes (consulta por `tecnicoId`) y la copia local de una orden que le quitan se elimina del teléfono. Para ver el teléfono del cliente sin bajar la lista de clientes, la orden guarda ese dato al crearse.
- Si el Administrador inactiva al técnico, su teléfono se entera al abrir la app (consulta su propia ficha) y cierra la sesión.

Limitación conocida: la app todavía no usa Firebase Authentication, así que las reglas de Firestore no pueden distinguir quién escribe. Los permisos se aplican en la app y en los repositorios, pero no en la nube. En la fase 2 la API REST con JWT los hará cumplir en el servidor.

