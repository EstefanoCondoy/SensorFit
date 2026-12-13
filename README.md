# SensorFit

SensorFit es una aplicación Android para la **Tarea 06 · Sensores**. Permite contar pasos con el acelerómetro del teléfono y detectar cuándo una mano u objeto se acerca al sensor de proximidad. Está hecha en Kotlin con interfaces XML y Material Design. Las pantallas se abren con Intents y las mediciones se procesan en el dispositivo.

## Pantallas

| Pantalla | Función |
| --- | --- |
| Inicio | Presenta la aplicación y permite abrir cualquiera de las dos funciones. |
| Contador de pasos | Muestra los pasos de hoy, el avance hacia 10.000, los ejes X, Y y Z y dos estimaciones. Permite iniciar, pausar y reiniciar el conteo. |
| Detector de proximidad | Muestra el estado, el valor en centímetros y los acercamientos de la sesión. Cambia a rojo al detectar un objeto cercano, a verde al detectarlo lejano y vibra brevemente en cada acercamiento nuevo. |

Dentro de **Detector de proximidad** también está el modo opcional **Palma (luz)**. Selecciónalo, pulsa **Activar** con la parte superior de la pantalla libre y espera a que aparezca «Sensor descubierto». Cubre esa zona con la palma hasta que aparezca «Palma detectada» y retírala para volver a intentarlo. Este modo usa `TYPE_LIGHT`, muestra lux y registra cada caída marcada de luz, que también puede producirse al hacer sombra. Si cambia la iluminación del lugar, desactívalo y vuelve a activarlo con el teléfono descubierto.

## Abrir y ejecutar en Android Studio

1. Abre la carpeta raíz `SensorFit` desde **File > Open**. Es la que contiene `settings.gradle.kts` y `gradlew.bat`.
2. Usa una versión de Android Studio compatible con Android Gradle Plugin 9.5 y con el SDK de Android 17 (API 37). En **Tools > SDK Manager**, comprueba que tienes instalada la plataforma API 37. El proyecto usa Gradle 9.6, JDK 25 para ejecutar Gradle y admite teléfonos con Android 8.0 (API 26) o posterior.
3. En **Settings > Build, Execution, Deployment > Build Tools > Gradle**, selecciona el JDK integrado de Android Studio si es la versión 25. Si tu Android Studio incluye otra versión, selecciona un JDK 25 instalado. Sincroniza el proyecto. La primera sincronización puede requerir internet para descargar herramientas y dependencias.
4. Selecciona la configuración **app** y el dispositivo. Presiona **Run**. Un teléfono físico permite comprobar la marcha, la cercanía y la vibración.

[Configuración del SDK de Android](https://developer.android.com/about/versions/17/setup-sdk)

## Instalar en un teléfono

Conecta el teléfono con un cable USB de datos. En el teléfono, habilita **Opciones de desarrollador** tocando varias veces **Número de compilación**, activa **Depuración USB** y acepta la solicitud de autorización. Selecciona el teléfono en Android Studio y presiona **Run**.

Si ya tienes un APK generado, puedes copiarlo al teléfono y abrirlo desde **Archivos**. Si Android lo solicita, permite que esa aplicación instale el APK. Si tienes ADB configurado, también puedes instalar el APK de depuración desde la computadora.

```powershell
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
```

[Ejecutar aplicaciones en un dispositivo físico](https://developer.android.com/studio/run/device)

## Generar el APK

Desde la terminal PowerShell de Android Studio, ubicada en la raíz del proyecto, ejecuta:

```powershell
.\gradlew.bat :app:assembleDebug
```

El archivo se genera en `app/build/outputs/apk/debug/app-debug.apk`. Ese APK se firma automáticamente con una clave de depuración y sirve para instalar y presentar la tarea. También puedes generarlo desde **Build > Generate App Bundles or APKs > Generate APKs** con la variante `debug`. Para un APK de publicación, usa **Build > Generate Signed App Bundle or APK**, elige **APK** y firma la variante `release` con tu propia clave.

[Generar un APK con Gradle](https://developer.android.com/build/building-cmdline)

## Subir el código a GitHub

Crea un repositorio vacío llamado `SensorFit` en tu cuenta de GitHub. En la terminal, desde la carpeta raíz del proyecto, ejecuta los siguientes comandos. Cambia `TU_USUARIO` por tu usuario de GitHub.

```bash
git init -b main
git add .
git status --short
git commit -m "Crear SensorFit con acelerómetro y proximidad"
git remote add origin https://github.com/TU_USUARIO/SensorFit.git
git push -u origin main
```

Revisa la lista de `git status` antes del commit. El archivo `local.properties`, los archivos generados y las claves de firma están excluidos por `.gitignore`. El Gradle Wrapper sí debe incluirse para que otras personas puedan compilar.

[Subir un proyecto local a GitHub](https://docs.github.com/es/migrations/importing-source-code/using-the-command-line-to-import-source-code/adding-locally-hosted-code-to-github)

## Cómo explicarlo en la exposición

### Acelerómetro

> El acelerómetro nos entrega tres valores en metros por segundo al cuadrado, uno por eje. Calculamos la magnitud de esos tres valores y restamos una referencia suavizada que sigue la gravedad. Cada paso produce un pico en la señal. El programa lo cuenta cuando supera 1,6 m/s², cuando el detector se ha rearmado al bajar de 0,55 m/s² y cuando han pasado al menos 300 ms desde el paso anterior.

La distancia usa **0,75 m por paso** y el gasto usa **0,04 kcal por paso**. Son estimaciones con valores fijos. Prueba el conteo con el celular en el bolsillo y a un ritmo regular. Los movimientos bruscos pueden producir picos similares a los de un paso. El total y la fecha se guardan en `SharedPreferences`. Al cambiar el día del teléfono empieza un conteo nuevo.

### Proximidad

> El sensor reporta un valor en centímetros. La aplicación compara la lectura con el alcance máximo del sensor. Cuando la lectura llega al máximo, muestra «Objeto lejano». Cuando es menor, muestra «Objeto cercano». La primera lectura fija el estado inicial. Cada cambio de lejano a cercano suma uno y activa una vibración breve. Mantener el sensor cubierto conserva el total.

### Ciclo de vida

Las Activities usan `SensorManager` y reciben mediciones mediante `SensorEventListener`. Se registran al iniciar o activar la función y se liberan al pausarla, desactivarla o salir de la pantalla. Si la función estaba activa y se vuelve a la misma pantalla, `onResume` reanuda la escucha. Si falta un sensor, se muestra un mensaje y su botón queda deshabilitado. El único permiso declarado es `VIBRATE`.

## Pruebas para la demostración

1. Abre **Contador de pasos** y pulsa **Iniciar**. Camina unos pasos y comprueba que el total, las lecturas y las estimaciones se actualizan.
2. Pulsa **Pausar** y camina de nuevo. El total debe mantenerse. Regresa al menú, vuelve a abrir la pantalla y comprueba que se recupera el total. Pulsa **Reiniciar conteo** para dejarlo en cero.
3. Abre **Detector de proximidad**, deja el sensor descubierto y pulsa **Activar**. Acerca la mano a la zona superior de la pantalla. Comprueba el cambio a rojo, la vibración y que el total aumenta una sola vez mientras mantienes la mano cerca.
4. Retira la mano para volver al verde. Acércala nuevamente para sumar otra detección. Prueba los botones de reinicio y desactivación.

Las pruebas unitarias de los detectores de pasos y de palma pueden ejecutarse con `.\gradlew.bat :app:testDebugUnitTest`.

## Archivos principales

| Archivo | Responsabilidad |
| --- | --- |
| `MainActivity.kt` | Navegación entre las pantallas. |
| `StepCounterActivity.kt` | Lecturas del acelerómetro, meta diaria, estimaciones y almacenamiento. |
| `DetectorPasos.kt` | Filtro y detección de picos. |
| `ProximityActivity.kt` | Lecturas de proximidad, transiciones, ondas y vibración. |
| `app/src/main/res/layout` | Interfaces XML de las tres pantallas. |
| `app/src/main/res/values` y `drawable` | Textos, colores, tema, estilos e iconos. |
| `AndroidManifest.xml` | Activities, sensores opcionales y permiso de vibración. |
