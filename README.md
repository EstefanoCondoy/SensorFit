# SensorFit

**Tu movimiento. Tu control.** Aplicación académica Android para experimentar con cuatro sensores desde tres módulos. El menú comprueba qué sensores ofrece el dispositivo. Cada módulo explica cómo interactuar y tiene un panel de datos desplegable. La aplicación funciona sin conexión.

| Inicio | Motion | Pet | Dodge |
| --- | --- | --- | --- |
| <img src="docs/inicio.png" width="200" alt="Menú y disponibilidad de los sensores"> | <img src="docs/motion.png" width="200" alt="Contador deportivo"> | <img src="docs/pet.png" width="200" alt="Milo durante una caricia"> | <img src="docs/dodge.png" width="200" alt="Partida en tres carriles"> |

Capturas de la aplicación en un emulador Android 36 con sensores simulados.

## Compilar e instalar

Abre el directorio que contiene `settings.gradle.kts` en Android Studio. El proyecto usa Gradle 9.6.0, Android Gradle Plugin 9.5.3, JDK 25 para el proceso de Gradle, compatibilidad Java 11, SDK 37 y Android 8.0 (API 26) como mínimo. Configura el SDK mediante Android Studio o `local.properties`. La primera compilación puede descargar herramientas y dependencias.

En PowerShell, desde la raíz del proyecto, ejecuta las tareas que necesites.

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
.\gradlew.bat :app:connectedDebugAndroidTest
```

La última tarea requiere un dispositivo o emulador conectado. Los informes locales están en `app/build/reports/`. En Windows, si el proceso de pruebas lanza `ClassNotFoundException` para todas las clases en una ruta con tildes, ejecuta `.\probar-en-windows.ps1`. El script ejecuta la misma tarea unitaria en una copia temporal sin tildes, copia los informes de vuelta y elimina la copia. También puedes abrir el proyecto en una ruta ASCII.

El APK firmado para depuración queda en **`app/build/outputs/apk/debug/app-debug.apk`**. Usa el botón de ejecución de Android Studio o conecta el teléfono con depuración USB y autoriza la conexión. Con las herramientas de plataforma del SDK en el PATH puedes instalarlo así.

```powershell
adb devices
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
```

## Guía de demostración

| Experiencia | Sensor Android | Lecturas |
| --- | --- | --- |
| Motion | `TYPE_ACCELEROMETER` | Aceleración X, Y, Z en m/s², incluida la gravedad |
| Pet | `TYPE_PROXIMITY` | Distancia reportada en cm, a menudo binaria |
| Pet y modo palma | `TYPE_LIGHT` | Iluminancia en lux (lx) |
| Dodge | `TYPE_GYROSCOPE` | Velocidad angular X, Y, Z en rad/s. Giro relativo integrado en grados |

### Motion

1. Pulsa **Iniciar** y camina con el teléfono en el bolsillo. Cambia el ritmo y detente. El personaje y las capas del paisaje reaccionan a los pasos aceptados. Tras unos dos segundos de silencio vuelve al reposo.
2. Abre **Ver datos del sensor**. La gráfica muestra los tres ejes, el impulso y las marcas de pasos en los últimos seis segundos. El búfer circular admite 360 muestras.
3. Pulsa **Pausar** y vuelve a abrir Motion para comprobar que el total diario se conserva. **Reiniciar** pone a cero el día actual. Hay celebraciones al llegar a diez pasos, cada mil y al completar la meta de 10.000.

`DetectorPasos` resta a la magnitud una referencia de gravedad suavizada. Un impulso de al menos 1,6 m/s² cuenta si el detector se rearmó por debajo o al nivel de 0,55 m/s² y han pasado 300 ms. Esto limita el conteo a unos 200 pasos/min. `DetectorCadencia` usa hasta doce pasos en cuatro segundos, suaviza las estimaciones sucesivas con un peso de 0,45 y aplica un margen descendente de 5 pasos/min. El primer paso activa la caminata, el segundo permite estimar un intervalo. Los umbrales iniciales de trote y carrera son 110 y 150 pasos/min.

La distancia supone 0,75 m por paso y la energía 0,04 kcal por paso. La colocación, las sacudidas y la marcha pueden alterar las estimaciones. La fecha local y el total se conservan en `SharedPreferences` y se comprueba el cambio de día.

### Pet

1. Abre Pet con la zona superior del teléfono libre. Acerca la mano, mantenla y retírala. Una transición de lejos a cerca suma una caricia y ocho puntos de felicidad hasta 100. La primera lectura fija la referencia. Prueba varios acercamientos seguidos y deja a Milo esperando unos veinte segundos.
2. Baja la luz de la habitación con la mano retirada. Al oscurecer, Milo se asusta. Acarícialo durante 1,5 s para calmarlo y durante 5,5 s para que se duerma. Retira la mano y vuelve a iluminar la habitación.
3. En el panel técnico revisa la proximidad, los lux, el ambiente y el total. Para probar **Usar palma con el sensor de luz**, activa el interruptor con el sensor descubierto y cúbrelo. Desactiva y reactiva la detección para renovar la referencia.

`PetStateMachine` elige una sola emoción. La proximidad considera cerca una lectura inferior al menor valor entre 5 cm y el alcance máximo. No mide la posición de la mano. `DetectorAmbiente` suaviza la luz y exige 1,2 s de persistencia por debajo de 10 lx o por encima de 25 lx. En la banda intermedia mantiene la escena. Congela la decisión al cubrir y espera 800 ms tras descubrir. Los umbrales son ajustables en el constructor. El paisaje representa la luz ambiental, sin consultar la hora.

`DetectorPalma` toma como referencia una lectura de al menos 5 lx. Detecta cobertura al bajar al 40 % y se rearma al recuperar el 65 %. Solo la fuente seleccionada puede contar caricias. Sin proximidad se selecciona palma automáticamente. Una sombra o un cambio de iluminación pueden confundirse con una palma y mantener congelada la escena hasta recuperar la luz. Sin fotómetro la escena queda fija. Sin ambos sensores se desactiva la interacción.

### Dodge

1. Mantén el teléfono vertical, pulsa **Jugar** y quédate quieto unos 900 ms. Durante la cuenta regresiva prueba a girarlo como un volante. Enderézalo para volver al centro.
2. Evita los carriles señalados antes de que lleguen los pulsos, cajas, guantes y barreras. Una barrera deja una sola salida. Hay tres vidas y 1,6 s de protección al recibir un impacto.
3. Abre los datos para ver el nombre del giroscopio, sus tres ejes, el sesgo Z, la calibración, el giro y el carril. Ajusta la sensibilidad entre 14° y 4°. Usa **Recalibrar** si el centro se desplaza.
4. Prueba **Pausar**, cambia de aplicación y vuelve. **Reanudar** repite la calibración y la cuenta. Al terminar puedes volver a jugar. El récord y la sensibilidad se guardan localmente.

`DetectorGiroscopio` estima la media de Z en reposo, resta ese sesgo, aplica una zona muerta de 0,025 rad/s y un filtro de primer orden. Integra por trapecios con el intervalo entre marcas de `SensorEvent.timestamp`. Z positivo es antihorario, por lo que la interfaz invierte el signo para expresar un giro a la derecha como positivo. El umbral inicial es ±8° y el retorno se produce al 60 % del umbral. Una discontinuidad superior a 300 ms reinicia la calibración. El giro es relativo y acumula deriva. El desplazamiento lineal no selecciona carriles. Sin giroscopio el juego queda deshabilitado.

`DodgeGameEngine` otorga 10 puntos por segundo y 25 por esquiva. La dificultad aumenta cada 15 s hasta el nivel 8. `Generador` separa las oleadas y garantiza un carril libre. `Colisiones` comprueba la posición lateral y la ventana de impacto en subpasos de hasta 1/90 s. El motor limita a 250 ms el avance de un fotograma tardío.

## Arquitectura y ciclo de vida

El código está en `app/src/main/java/com/example/sensorfit/`. Kotlin, Activities e Intents enlazan las pantallas XML con ViewBinding y Material Design. Los detectores, las emociones y el motor son independientes de Android. `Escena`, `MotionSceneView`, `PetAnimationView`, `GraficaView` y `DodgeGameView` dibujan con Canvas, Paint y trazados locales. Las ilustraciones del menú reutilizan los personajes.

- Los cuatro sensores son opcionales en el manifiesto. El único permiso solicitado por la app es `VIBRATE`.
- Motion solicita muestras cada 20 ms y Dodge cada 16.667 µs. Pet solicita la frecuencia normal y procesa los cambios de luz y proximidad por separado. Las frecuencias reales dependen del teléfono. Se descartan valores no finitos, lecturas negativas de luz o distancia y eventos fuera de orden.
- Las pantallas separan la adquisición de los refrescos de texto de 8 a 10 Hz. El dibujo usa `postInvalidateOnAnimation` y tiempo transcurrido. Las imágenes del menú son estáticas.
- Al pausar o salir se liberan los listeners y se detienen los refrescos. Motion y Pet recuperan la intención de uso al reanudar. No hay conteo en segundo plano. Dodge se pausa también al perder el foco, conserva la partida en un `ViewModel` durante cambios de configuración y requiere reanudación explícita. Si Android termina el proceso, la partida en curso se pierde.

## Validación

Las pruebas en `app/src/test` incluyen secuencias sintéticas de aceleración, luz, proximidad y velocidad angular, transiciones de estado y partidas con semillas reproducibles. Las pruebas en `app/src/androidTest` comprueban el paquete y la navegación por las tres pantallas y sus paneles técnicos.

La comprobación en emulador permite reproducir señales y revisar la interfaz. En un teléfono real aún hay que contrastar la precisión del conteo, el alcance de proximidad, los umbrales de luz, el sentido y la deriva del giro, la vibración y la fluidez. No se han medido FPS.
