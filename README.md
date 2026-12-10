# EEBEinfo

Aplicación Android que reúne una guía práctica del campus EEBE y del entorno UPC en un único lugar. Está pensada para consultar información académica y servicios del campus desde el móvil.

## Qué incluye

- Guía del campus y acceso a información útil para estudiantes.
- Información sobre asignaturas y planes de estudio, incluido el grado en Ingeniería Eléctrica.
- Mapa interactivo del Campus Diagonal-Besòs y orientación por edificios.
- Información sobre servicios, espacios y laboratorios docentes.
- Guías de conexión a la red Wi-Fi UPC (eduroam).
- Orientación sobre cuentas UPC, trámites, matrícula y procedimientos académicos.
- Información sobre revisión de exámenes, calificaciones y normativa.
- Interfaz web integrada en una aplicación Android mediante WebView.
- Adaptación de las barras del sistema al tema claro u oscuro del dispositivo.

## APK Android

El proyecto utiliza Gradle y Android nativo. El identificador de aplicación es `com.eebeinfo.app`.

El workflow de GitHub Actions está en `.github/workflows/build-apk.yml`. Cuando una ejecución termina correctamente, consulta la sección **Actions** del repositorio y descarga el artefacto APK generado por esa ejecución.

La APK generada por CI sirve para instalar y probar la aplicación. Antes de distribuirla públicamente, revisa la firma, la privacidad, los enlaces y el contenido académico.

## Seguridad y cuentas

El acceso que aparece en la interfaz es actualmente una demostración local. El repositorio incluye documentación para una futura integración con Firebase, pero todavía no está conectado a un proyecto Firebase real. No introduzcas ni compartas contraseñas UPC dentro de la aplicación.

Consulta [docs/firebase-setup.md](docs/firebase-setup.md) para conocer el estado y los requisitos de esa integración.

## Tecnologías

- Android nativo con Java.
- Gradle.
- HTML, CSS y JavaScript dentro de Android WebView.

## Compilar

Abre el proyecto con Android Studio o ejecuta las tareas Gradle desde un entorno con Android SDK instalado. La compilación automatizada se gestiona mediante GitHub Actions.
