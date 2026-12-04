# Preparación de autenticación y datos de EEBEinfo

## Estado

El repositorio todavía no está conectado a un proyecto Firebase. Por tanto, el formulario actual de acceso sigue siendo una demostración local. No debe presentarse como inicio de sesión UPC ni como una cuenta real.

Esta preparación define una ruta para añadir autenticación Firebase y sincronización sin almacenar contraseñas en EEBEinfo.

## Arquitectura prevista

- Firebase Authentication: inicio de sesión con correo y contraseña, y con Google.
- Cloud Firestore: perfiles y publicaciones de la comunidad.
- Android nativo: gestionar los flujos de autenticación desde la aplicación Android. La WebView recibirá únicamente el estado de sesión y datos mínimos mediante un puente controlado.
- Reglas Firestore: restringir cada perfil a su propietario y permitir publicaciones solo a usuarios autenticados.

No se deben pedir, guardar ni transmitir las contraseñas UPC. LOGIN UPC es un servicio institucional distinto y no se debe imitar su pantalla ni solicitar sus credenciales.

## Configuración pendiente en Firebase

1. Crear un proyecto Firebase bajo una cuenta administradora del proyecto.
2. Registrar una aplicación Android con el identificador `com.eebeinfo.app`.
3. Activar Authentication y habilitar los proveedores Email/Password y Google.
4. Configurar la huella SHA-1 y SHA-256 de la firma Android de desarrollo y de distribución.
5. Registrar la configuración OAuth de Google y comprobar los dominios y clientes autorizados.
6. Crear la base de datos Cloud Firestore.
7. Publicar las reglas de `firestore.rules` de este repositorio y probarlas con el emulador de reglas.
8. Descargar el archivo de configuración Android `google-services.json` y colocarlo en `app/`. No se debe compartir en el chat.
9. Añadir las dependencias y el plugin oficial de Google Services. Después, integrar los flujos nativos de acceso y recuperación.

## Modelo de datos inicial

### `users/{uid}`

- `displayName`: nombre público elegido por el usuario.
- `photoUrl`: URL opcional de imagen de perfil.
- `createdAt`: fecha de creación.
- `updatedAt`: fecha de actualización.

El correo de autenticación se obtiene de Firebase Authentication. No es necesario duplicar contraseñas ni tokens en Firestore.

### `posts/{postId}`

- `authorId`: UID del autor.
- `title`: título de la publicación, máximo 100 caracteres.
- `category`: una categoría admitida por las reglas.
- `body`: texto, máximo 2.000 caracteres.
- `createdAt`: marca temporal del servidor.

Las reglas permiten leer publicaciones a usuarios autenticados y solo permiten modificar o borrar una publicación a su autor. La moderación y los reportes deberán añadirse antes de abrir la comunidad a toda la base de usuarios.

## Seguridad y privacidad

- Nunca guardar contraseñas en localStorage, Firestore ni archivos de configuración.
- No incorporar claves privadas de cuentas de servicio al repositorio Android.
- Aplicar reglas de mínimo privilegio y probarlas antes de publicar.
- No exponer datos personales de estudiantes en publicaciones públicas.
- Añadir recuperación de cuenta, cierre de sesión y eliminación de cuenta.
- Definir una política de privacidad y un canal de contacto antes de activar usuarios reales.

## Qué falta para completar la integración

La integración final requiere que exista el proyecto Firebase y su configuración Android. Hasta entonces, este repositorio contiene la arquitectura y las reglas iniciales, pero el acceso seguirá siendo de demostración.
