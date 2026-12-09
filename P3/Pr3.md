# Práctica 3. Comunicación entre agentes

**DESARROLLO BASADO EN AGENTES · CURSO 2026/2027**  
**Autor:** Manuel Jesús Cobo Martín  
**Departamento:** Departamento de Ciencias de la Computación e Inteligencia Artificial | Universidad de Granada

---

## 1 Motivación

La misión comienza en Rovaniemi, junto al Círculo Polar Ártico, en la Laponia finlandesa. Una ventisca ha dispersado a los renos de Santa Claus. Rudolph, el único reno que sigue en contacto con Santa, necesita ayuda para encontrar a sus ocho compañeros y llevarlos a la cabaña de Santa antes del viaje de Navidad. Según la tradición finlandesa, Santa vive en Korvatunturi, donde termina nuestra misión.

En la práctica 2 desarrollasteis un agente capaz de llegar a un destino en un mapa que percibe parcialmente. Ahora reutilizaréis esa capacidad para resolver una misión con varios destinos. El buscador tendrá que conseguir las coordenadas hablando con Rudolph y coordinar con Santa tanto el inicio como la entrega. Santa se comunica en finlandés y el buscador habla como la generación Z. Un elfo traductor ayudará al buscador a entender y hacerse entender.

## 2 Qué debéis desarrollar

Desarrollad cuatro agentes JADE que se ejecuten localmente y diseñad e implementad su protocolo de comunicación conforme a FIPA. Podéis reutilizar la política de navegación de la práctica 2. Adaptad el buscador para recibir nuevos destinos, desplazarse hasta ellos y continuar la misión tras cada llegada. Puede conservar el conocimiento del mapa que haya obtenido mediante sus percepciones durante esa ejecución.

| Agente | Responsabilidad |
| :--- | :--- |
| **Santa Claus** | Busca un voluntario para la misión. Recibida su propuesta, crea una ejecución en DBA Lab y solicita la validación del candidato. Comunica el resultado y, si se acepta al buscador, le proporciona el `runId`. Cuando el buscador declara la entrega, Santa solicita a DBA Lab que la compruebe. Si el laboratorio confirma el éxito, Santa responde «HoHoHo!». |
| **Buscador** | Se ofrece para realizar la misión y recurre al elfo para comunicarse con Santa. Si se acepta su propuesta, utiliza el `runId` para actuar en la partida y se lo transmite a Rudolph. Navega a los destinos que le comunica Rudolph, le avisa cuando llega a cada reno y avisa a Santa cuando llega a la cabaña. |
| **Rudolph** | Usa el mismo `runId` para obtener los destinos de DBA Lab. Facilita al buscador las coordenadas de cada reno. Cuando el buscador le comunica una llegada, solicita al laboratorio que compruebe la recogida y habilite el siguiente destino. Tras el último reno, facilita la posición de la cabaña. |
| **Elfo traductor** | Traduce en ambos sentidos, entre el finlandés de Santa y el habla de la generación Z. Devuelve la traducción al buscador, que mantiene el intercambio directo con Santa. Los identificadores, las coordenadas y los datos de la misión deben conservarse en la traducción. |

DBA Lab mantiene el estado oficial de una única ejecución o *run*. Santa, el buscador y Rudolph usan esa misma ejecución. Solo el buscador se mueve por el mapa. El elfo traductor se comunica exclusivamente mediante mensajes JADE y no necesita conectarse a DBA Lab. El `runId` identifica la partida y cada estudiante utiliza su propio token para acceder al laboratorio.

## 3 El lenguaje de los agentes

Santa y el buscador se comunican directamente. En el contenido de los mensajes ACL debéis utilizar las siguientes expresiones de inicio y fin. Respetad las mayúsculas y las tildes, y separad cada expresión del cuerpo del mensaje con un espacio.

| Mensaje | Formato |
| :--- | :--- |
| Generación Z | `Bro <cuerpo> En Plan` |
| Para Santa | `Rakas Joulupukki <cuerpo> Kiitos` |
| De Santa | `Hyvää joulua <cuerpo> Nähdään pian` |

Antes de escribir a Santa, el buscador pide al elfo que traduzca su mensaje y envía a Santa la traducción. Cuando recibe un mensaje de Santa, pide al elfo que lo traduzca antes de interpretarlo. El elfo siempre devuelve la traducción al buscador y solo sustituye las expresiones de inicio y fin. El cuerpo del mensaje, incluidos los identificadores y los datos de la misión, se conserva íntegro.

Estos ejemplos muestran cómo se ofrece el buscador como voluntario y cómo lo acepta Santa. Podéis elegir el texto del cuerpo de los mensajes al diseñar vuestro protocolo.

| Intercambio | Contenido del mensaje ACL |
| :--- | :--- |
| Original | `Bro I volunteer. En Plan` |
| Para Santa | `Rakas Joulupukki I volunteer. Kiitos` |
| De Santa | `Hyvää joulua Accepted runId=123. Nähdään pian` |
| Para el buscador | `Bro Accepted runId=123. En Plan` |

Estas reglas no se aplican a la comunicación con Rudolph. Además, Santa envía su despedida final, `HoHoHo!`, sin expresiones de inicio ni de fin. El buscador la entiende directamente, sin pedir traducción al elfo.

## 4 Cómo se completa una misión

Santa busca estudiantes que se hayan portado bien y no hayan usado la IA en exceso. Cuando el buscador se ofrece como voluntario, Santa consulta su base de datos para comprobar si ha sido bueno. Si pasa la comprobación, Santa lo acepta para esta delicada misión.

En la simulación, DBA Lab representa esa comprobación con un sorteo. Un rechazo termina ese intento. Hasta que la validación sea favorable, cualquier otra acción del mundo o lectura de un sensor provoca el fallo de la ejecución.

El buscador visita ocho renos en el orden que establece el reto. Rudolph obtiene un destino cada vez. El buscador descubre el terreno mediante sus sensores y recibe las coordenadas por mensajes de Rudolph. Cada recogida requiere que el buscador esté en la posición correcta y que Rudolph solicite su confirmación. La última recogida habilita la cabaña.

Para resolver el reto, el buscador debe llegar a la cabaña tras recoger los ocho renos y Santa debe verificar la entrega. La ejecución se considera resuelta cuando DBA Lab registra `SUCCEEDED` con motivo `RESCUE_DELIVERED`. Entrar en la cabaña por sí solo deja pendiente la comprobación. Si el reto tiene energía finita, el buscador debe llegar con energía disponible para que la ejecución siga activa hasta la comprobación.

## 5 Evaluación

Podéis resolver cualquier mapa sin haber resuelto los anteriores. Si resolvéis varios, **solo cuenta la puntuación más alta**. Las puntuaciones no se suman. El máximo es de 10 puntos. Podéis reutilizar la política de navegación de la práctica 2 en cualquier mapa y adaptarla si es necesario.

| Nivel | Mapa que debéis resolver | Puntos por resolución |
| :--- | :--- | :---: |
| M1 · 100 × 100 | M1 resuelto | 4 |
| M2 · 1.000 × 1.000 | M2 resuelto | 7 |
| M3 · 10.000 × 10.000 | M3 resuelto | 10 |

La calificación obtenida por la resolución de los mapas será ponderada por la correcta resolución del protocolo de comunicación, la adecuación del código, y la defensa realizada, pudiendo reducir la calificación obtenida en los retos.

Cabe recordar que la defensa no tiene una puntuación propia, pero es decisiva para validar que cada integrante comprende el código, el funcionamiento del agente y las decisiones tomadas. Puede reducir la calificación o dar lugar al suspenso, aunque los retos estén resueltos. Los miembros de un mismo grupo pueden obtener calificaciones distintas según su defensa.

Además, cada grupo presentará en clase de teoría un vídeo sobre el trabajo realizado durante estas semanas. El vídeo se evaluará por separado. La fecha orientativa de presentación figura en el calendario del apartado 6.

## 6 Entrega y materiales

Preparad el código fuente y una memoria breve con el diagrama de secuencia y la justificación de vuestras decisiones de comunicación. Llevad a la defensa una solución que se pueda ejecutar y cuyo funcionamiento podáis explicar.

Para conectar con el laboratorio, reutilizad la guía de conexión de la práctica 2. La documentación técnica entregada describe el descubrimiento de roles, las operaciones y los resultados del rescate. El tutorial de comunicación ofrece ejemplos generales de JADE.

El calendario de trabajo previsto es:

| Semana del | Actividad |
| :--- | :--- |
| 30/11/2026 | Desarrollo de los agentes y del protocolo de comunicación |
| 07/12/2026 | Desarrollo de los agentes y del protocolo de comunicación |
| 14/12/2026 | Entrega del código y resolución de retos el miércoles 16. Defensa de Grid y presentación del vídeo el viernes 18. |

La fecha de entrega del código y de resolución de los retos es el miércoles 16 de diciembre de 2026. El procedimiento de entrega se comunicará en clase.
