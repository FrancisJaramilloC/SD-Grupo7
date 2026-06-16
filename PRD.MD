Aquí tienes el **Product Requirements Document (PRD)** actualizado para la Práctica Nro. 10. He incorporado los nuevos requerimientos arquitectónicos, elevando la solución de un script de consola a una aplicación web moderna y desacoplada utilizando **Spring Boot** para el backend y un framework moderno para el frontend, bajo los estándares más estrictos de *Clean Code*.

---

# Product Requirements Document (PRD) - Versión 2.0

## Práctica 10: Algoritmo de Elección de Coordinador (Bully Algorithm) con Arquitectura Web

## 1. Visión General del Proyecto

El objetivo es implementar una aplicación web interactiva que simule, analice y visualice el funcionamiento del **Algoritmo Bully** para la elección dinámica de un coordinador en un sistema distribuido. La aplicación permitirá activar/desactivar nodos en tiempo real desde una interfaz gráfica, observar el flujo de mensajes distribuidos y analizar las métricas de convergencia del sistema.

---

## 2. Pila Tecnológica (Tech Stack)

* **Backend:** Java con **Spring Boot 3.x** (REST API / WebSockets para tiempo real).
* **Frontend:** Framework SPA moderno (**Angular**, **React** o **Vue.js**).
* 
**Herramientas de Desarrollo:** Visual Studio Code o IntelliJ IDEA, Maven o Gradle.


* 
**Estructura del Proyecto:** Proyecto monorrepo o repositorios separados organizados en la carpeta raíz `Practica_Bully`.



---

## 3. Arquitectura y Estándares de Código (*Clean Code*)

Para garantizar un desarrollo profesional, mantenible y escalable, el código debe regirse estrictamente por los principios de **Clean Code** y desarrollo **Modular**:

* **Responsabilidad Única (SRP):** Cada clase y componente debe tener una sola razón para cambiar. Los controladores manejan peticiones, los servicios la lógica del algoritmo Bully y las entidades representan el estado del proceso.
* **Nombres Significativos y Auto-descriptivos:** Funciones como `notificarFalloYIniciarEleccion()`, `enviarMensajeElection()` o variables como `procesoCoordinadorActual`. Evitar abreviaciones confusas.
* **Funciones Pequeñas y Monádicas:** Los métodos de negocio no deben superar las 20 líneas de código y deben realizar una única tarea conceptual.
* **Código Altamente Comentado y Documentado:** * Uso de **Javadoc** en métodos clave del backend explicando parámetros, retornos y excepciones.
* Comentarios concisos en secciones del frontend donde se gestione el estado complejo de los componentes de red o animaciones.


* **Desacoplamiento:** El algoritmo no debe conocer la capa de presentación (Frontend) ni el protocolo de transporte (HTTP/WebSockets). Se comunicará a través de interfaces y servicios intermedios.

---

## 4. Requisitos Funcionales y Módulos del Sistema

### Módulo Backend (Spring Boot)

Debe estructurarse de manera modular en las siguientes capas básicas:

1. **Capa de Modelo/Entidad (`domain/model`):**
* 
**`Proceso`**: Objeto con `id` (int), `activo` (boolean) y `coordinador` (boolean).




2. **Capa de Servicio (`service`):**
* **`BullyElectionService`**: Contiene la lógica nuclear del algoritmo:
* Simular envío de mensajes `ELECTION`, `OK` y `COORDINATOR`.


* Gestión del estado de los 5 procesos iniciales (`P1` a `P5`).


* Contador analítico e hilos para simular la latencia/tiempo de convergencia.






3. **Capa de Controladores / Tiempo Real (`controller`):**
* 
`ProcesoController` (REST API): Endpoints para obtener el estado de la red de procesos y forzar la caída/reactivación de nodos (ej. `POST /api/procesos/{id}/desactivar`).


* `ElectionWebSocketHandler`: Canal bidireccional para transmitir cada mensaje enviado en el backend hacia el frontend en tiempo real (evitando consultas repetitivas/polling).



### Módulo Frontend (React / Angular / Vue)

Diseño de una interfaz limpia, intuitiva y modularizada por componentes:

* **`DashboardComponent`**: Contenedor principal que coordina la vista.
* 
**`NetworkTopologyComponent`**: Representación visual y gráfica de los nodos (`P1` a `P5`). Debe cambiar de color según su estado (Verde: Activo, Rojo: Inactivo , Corona/Icono: Coordinador ).


* 
**`ConsoleLogComponent`**: Panel que simula una terminal donde se imprimen cronológicamente los mensajes intercambiados (ej: `[P2] -> ELECTION -> [P3]`).


* 
**`MetricsPanelComponent`**: Cuadro de estadísticas que muestre dinámicamente el total de mensajes generados y el ID del líder vigente.



---

## 5. Flujo de Simulación Requerido (Casos de Uso)

1. 
**Inicialización:** Al levantar la app, el frontend consume el endpoint REST y dibuja los 5 procesos distribuidos, marcando a `P5` como el coordinador inicial.


2. 
**Simulación del Fallo:** El usuario hace clic en un botón en el frontend para "Matar" a `P5`. El backend actualiza su estado a inactivo.


3. 
**Detección y Elección:** El usuario presiona "Iniciar simulación desde P2". El servicio de Spring Boot ejecuta el hilo del algoritmo:


* 
`P2` envía `ELECTION` a `P3`, `P4` y `P5`.


* 
`P3` y `P4` responden `OK` a `P2` a través de WebSockets, actualizando la consola del frontend inmediatamente.


* 
`P4` (mayor ID activo) toma el control e inicia su ronda de elección.


* Al no recibir respuesta de `P5`, `P4` se proclama `COORDINATOR`.




4. 
**Convergencia:** La interfaz del frontend actualiza visualmente la corona de líder a `P4` y despliega el conteo final de mensajes en el panel de métricas.



---

## 6. Criterios de Aceptación Técnicos

* [ ] El backend compila sin errores usando Spring Boot y provee endpoints REST documentados o limpios.
* [ ] El código de Java cumple con las reglas esenciales de *Clean Code* (métodos de una sola responsabilidad, sin código duplicado y modularizado por paquetes).
* [ ] Cada clase, método complejo y algoritmo cuenta con comentarios claros y concisos.
* [ ] El frontend está desarrollado con componentes reutilizables utilizando el framework seleccionado.
* [ ] El flujo de comunicación de la elección se transmite fluidamente desde el servidor a la interfaz visual sin congelar la aplicación.

---

El framework para el frontend es React