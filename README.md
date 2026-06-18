# SD-Grupo7

Simulacion web interactiva del Algoritmo Bully para la eleccion dinamica de un coordinador en sistemas distribuidos y del algoritmo de Consenso Bizantino para la aprobacion de transacciones. Permite activar/desactivar nodos en tiempo real, alternar comportamiento bizantino (traicionero), observar el flujo de mensajes distribuidos y analizar metricas de convergencia y tolerancia a fallos.

Preparado para escalar a un cluster real con procesos independientes ejecutandose en distintas maquinas.

## Stack Tecnologico

| Capa | Tecnologia |
|------|-----------|
| Backend / Gateway | Java + Spring Boot 3.4.4 |
| Procesos (cluster) | Java + Spring Boot 3.4.4 (modulo independiente) |
| Frontend | React 19 + TypeScript 6 + Vite 8 |
| Comunicacion | REST API (JSON) + WebSockets |
| Build | Maven, npm |
| Contenedores | Docker + docker-compose |

## Estructura del Proyecto

```
Practica_Bully/
├── backend/                        # Gateway / API principal (simulacion + proxy a cluster)
│   └── src/main/java/com/bully/
│       ├── BullyApplication.java
│       ├── config/                 # WebSocket, ClusterProperties
│       ├── controller/             # REST controller + WebSocket handler
│       ├── domain/model/           # Entidad Proceso
│       ├── dto/                    # EstadoRed, MensajeRed
│       └── service/                # BullyElectionService, ClusterElectionService, ProcessClient
├── process/                        # Modulo para ejecutar un Proceso individual en el cluster
│   └── src/main/java/com/bully/process/
│       ├── ProcessApplication.java
│       ├── client/                 # PeerClient (HTTP a procesos pares)
│       ├── config/                 # ProcessConfig (ID, peers)
│       ├── controller/             # API para comunicacion entre procesos
│       ├── model/                  # ProcessState
│       └── service/                # BullyProcessService (logica Bully y Consenso local)
├── frontend/                       # React SPA
│   └── src/
│       ├── components/             # Dashboard, NetworkTopology, ConsoleLog, MetricsPanel
│       └── services/               # bullyService (API + WebSocket)
├── docker-compose.yml              # Orquestacion del cluster completo
├── Dockerfile                      # En backend/ y process/
└── README.md
```

## Modos de Operacion

### 1. Simulacion Local (En Memoria)

El gateway gestiona 5 procesos en memoria. Es el modo por defecto.
```properties
cluster.enabled=false
```

### 2. Modo Distribuido (Cluster Real)

Cada proceso se ejecuta como una aplicacion Spring Boot independiente (una por maquina o contenedor). El gateway actua como proxy central de control, y los nodos se comunican de forma cruzada (peer-to-peer) para el consenso.
```properties
cluster.enabled=true
cluster.process-urls=http://192.168.1.10:8081,http://192.168.1.11:8082,http://192.168.1.12:8083,http://192.168.1.13:8084,http://192.168.1.14:8085
```

---

## Guia de Despliegue Simplificada en Cluster (Uso de IPs de la 192.168.1.10 a la 192.168.1.14)

Esta seccion explica paso a paso como desplegar el sistema usando la configuracion de red real de su equipo:

### Direcciones IP Asignadas a cada Nodo

* Maquina 1 (Computadora Fisica 1): `192.168.1.10` (Ejecuta el Gateway y el Proceso P1)
* Maquina 2 (Computadora Fisica 2): `192.168.1.11` (Ejecuta el Proceso P2)
* Maquina 3 (Computadora Fisica 3): `192.168.1.12` (Ejecuta el Proceso P3)
* Maquina 4 (Maquina Virtual en la Computadora 1): `192.168.1.13` (Ejecuta el Proceso P4)
* Maquina 5 (Computadora Fisica 4 o segunda VM): `192.168.1.14` (Ejecuta el Proceso P5)

### Paso 1: Configurar la Maquina Virtual (VirtualBox o similar)

Para la Maquina Virtual (IP `192.168.1.13`):
1. Abra la configuracion de la Maquina Virtual antes de iniciarla.
2. Vaya a la seccion Red.
3. Cambie la opcion Conectado a de "NAT" a "Adaptador en puente" (Bridged Adapter).
4. En Nombre, seleccione la tarjeta de red Wi-Fi activa de su computadora fisica.
5. Inicie la Maquina Virtual y abra una terminal. Ejecute `ip a` (en Linux) o `ipconfig` (en Windows) para verificar que recibio la direccion IP asignada dentro del rango de la red local (en este caso, `192.168.1.13`).

### Paso 2: Compilar y Distribuir el Ejecutable

1. En la Maquina 1, compile el codigo del proceso individual ejecutando en su terminal:
   ```bash
   cd Practica_Bully/process
   mvn clean package -DskipTests
   ```
2. Esto generara el archivo ejecutable `bully-process-1.0.0.jar` dentro del directorio `process/target/`.
3. Transfiera este archivo `.jar` a las Maquinas 2, 3, 4 y 5 (puede usar memorias USB o comandos de red como `scp`):
   ```bash
   scp process/target/bully-process-1.0.0.jar usuario@192.168.1.11:/home/usuario/
   scp process/target/bully-process-1.0.0.jar usuario@192.168.1.12:/home/usuario/
   scp process/target/bully-process-1.0.0.jar usuario@192.168.1.13:/home/usuario/
   scp process/target/bully-process-1.0.0.jar usuario@192.168.1.14:/home/usuario/
   ```

### Paso 3: Ejecutar los Procesos en cada Maquina

Abra una terminal en cada maquina y ejecute el comando correspondiente de forma exacta.

#### Terminal de Maquina 1 (IP: 192.168.1.10): Iniciar Proceso P1 (Puerto 8081)
```bash
java -jar bully-process-1.0.0.jar --server.port=8081 --process.id=1 --process.ip=192.168.1.10 --process.peers=http://192.168.1.11:8082,http://192.168.1.12:8083,http://192.168.1.13:8084,http://192.168.1.14:8085 --process.gateway-url=http://192.168.1.10:8080
```

#### Terminal de Maquina 2 (IP: 192.168.1.11): Iniciar Proceso P2 (Puerto 8082)
```bash
java -jar bully-process-1.0.0.jar --server.port=8082 --process.id=2 --process.ip=192.168.1.11 --process.peers=http://192.168.1.10:8081,http://192.168.1.12:8083,http://192.168.1.13:8084,http://192.168.1.14:8085 --process.gateway-url=http://192.168.1.10:8080
```

#### Terminal de Maquina 3 (IP: 192.168.1.12): Iniciar Proceso P3 (Puerto 8083)
```bash
java -jar bully-process-1.0.0.jar --server.port=8083 --process.id=3 --process.ip=192.168.1.12 --process.peers=http://192.168.1.10:8081,http://192.168.1.11:8082,http://192.168.1.13:8084,http://192.168.1.14:8085 --process.gateway-url=http://192.168.1.10:8080
```

#### Terminal de Maquina 4 (Virtual - IP: 192.168.1.13): Iniciar Proceso P4 (Puerto 8084)
```bash
java -jar bully-process-1.0.0.jar --server.port=8084 --process.id=4 --process.ip=192.168.1.13 --process.peers=http://192.168.1.10:8081,http://192.168.1.11:8082,http://192.168.1.12:8083,http://192.168.1.14:8085 --process.gateway-url=http://192.168.1.10:8080
```

#### Terminal de Maquina 5 (IP: 192.168.1.14): Iniciar Proceso P5 (Puerto 8085)
```bash
java -jar bully-process-1.0.0.jar --server.port=8085 --process.id=5 --process.ip=192.168.1.14 --process.peers=http://192.168.1.10:8081,http://192.168.1.11:8082,http://192.168.1.12:8083,http://192.168.1.13:8084 --process.gateway-url=http://192.168.1.10:8080
```

### Paso 4: Iniciar el Gateway Principal (En la Maquina 1)

1. En la Maquina 1, edite el archivo `backend/src/main/resources/application.properties`.
2. Configure el modo cluster e ingrese la lista exacta de las URLs de los 5 procesos:
   ```properties
   cluster.enabled=true
   cluster.process-urls=http://192.168.1.10:8081,http://192.168.1.11:8082,http://192.168.1.12:8083,http://192.168.1.13:8084,http://192.168.1.14:8085
   ```
3. Ejecute el backend en la Maquina 1 (Puerto 8080):
   ```bash
   cd Practica_Bully/backend
   mvn spring-boot:run
   ```
4. Ejecute el frontend web en la Maquina 1 (Puerto 5173):
   ```bash
   cd Practica_Bully/frontend
   npm run dev
   ```
5. Abra el navegador en `http://localhost:5173`. Verificara que se muestran los 5 procesos y que P5 es el coordinador inicial.

---

## Guia de Comprobacion Paso a Paso

Siga estos pasos exactos para verificar todas las caracteristicas del sistema en el frontend web:

### Parte 1: Eleccion de Coordinador (Algoritmo Bully)

Esta prueba valida la deteccion de fallos y eleccion de un nuevo lider:

1. **Estado Inicial:**
   - Compruebe que la pantalla principal (Topologia de Red) muestra los 5 procesos (P1 a P5) encendidos.
   - Verifique que P5 esta marcado como "Coordinador" (tiene el identificador mas alto).

2. **Simulacion de Falla:**
   - Haga clic en el boton "Desactivar P5".
   - Verifique que el circulo del proceso P5 cambia a color rojo y muestra el estado "Inactivo".

3. **Disparo de Eleccion:**
   - Haga clic en el boton "Elegir desde P2".
   - Observe la consola de logs en tiempo real en la parte inferior:
     - P2 envia mensajes de tipo ELECTION a P3, P4 y P5.
     - P3 y P4 responden con OK a P2 (P5 no responde por estar inactivo).
     - P3 y P4 inician sus propias elecciones enviando mensajes a los superiores.
     - Al no recibir OK de ningun superior activo, P4 envia mensajes de tipo COORDINATOR a todos los nodos activos.
   - Verifique en la interfaz que el nodo P4 ahora es el "Coordinador".

4. **Reactivacion del Lider Anterior:**
   - Haga clic en el boton "Reactivar P5".
   - El proceso P5 iniciara su recuperacion y reclamara el rol de "Coordinador" de forma automatica al comprobar que su ID es superior.
   - Verifique que el rol de "Coordinador" retorna de P4 a P5 de forma automatica.

### Parte 2: Consenso Bizantino (Tolerancia a Fallos)

Esta prueba valida la capacidad del sistema de resistir mentiras de nodos bizantinos usando la formula de Lamport: `N >= 3f + 1`.

1. **Caso de Prueba 1: Sin fallas bizantinas (Todos los nodos son honestos)**
   - Asegurese de que los 5 nodos estan activos y todos estan marcados como "Honestos" (botones grises).
   - Seleccione el voto honesto como "SI" en la lista desplegable.
   - Haga clic en el boton "Iniciar Consenso".
   - **Resultado:**
     - En la matriz de votos cruzados, todas las celdas muestran "SI".
     - Todos los procesos deciden localmente "SI".
     - El resumen indica: "Consenso alcanzado. Todos los nodos honestos acordaron la misma decision local (SI) para aprobar la transaccion."
     - Analisis: `N = 5`, `f = 0`. Condicion `5 >= 3(0) + 1` (5 >= 1) se cumple.

2. **Caso de Prueba 2: Un nodo bizantino (f = 1)**
   - Configure a P3 como "Bizantino" haciendo clic en su boton (cambiara a color purpura).
   - Haga clic en "Iniciar Consenso".
   - **Analisis de Traicion:**
     - El nodo P3 (bizantino) envia "SI" a los nodos con ID impar (P1, P3, P5) y "NO" a los nodos con ID par (P2, P4).
   - **Resultado:**
     - Observe la fila de P3 en la matriz: tiene valores inconsistentes (celdas "SI" y "NO" mezcladas).
     - Revise las decisiones locales calculadas por mayoria simple en los nodos honestos:
       - P1 recibe: de P1(SI), P2(SI), P3(SI), P4(SI), P5(SI) -> Mayoria de "SI". Decide "SI".
       - P2 recibe: de P1(SI), P2(SI), P3(NO), P4(SI), P5(SI) -> Mayoria de "SI" (4 a 1). Decide "SI".
       - P4 recibe: de P1(SI), P2(SI), P3(NO), P4(SI), P5(SI) -> Mayoria de "SI" (4 a 1). Decide "SI".
       - P5 recibe: de P1(SI), P2(SI), P3(SI), P4(SI), P5(SI) -> Mayoria de "SI". Decide "SI".
     - Compruebe que todos los nodos honestos (P1, P2, P4 y P5) decidieron "SI" de manera uniforme. El consenso se alcanzo exitosamente.
     - Analisis: `N = 5`, `f = 1`. Condicion `5 >= 3(1) + 1` (5 >= 4) se cumple.

3. **Caso de Prueba 3: Dos nodos bizantinos (f = 2)**
   - Configure a P3 y P4 como "Bizantinos" (botones en color purpura).
   - Haga clic en "Iniciar Consenso".
   - **Analisis de Ruptura:**
     - Con 2 traidores en una red de 5 nodos activos, la condicion de Lamport todavia se cumple (`5 >= 3(2) + 1` -> `5 >= 7` es Falso).
     - Al recolectar votos, las mayorias locales de los nodos honestos se dividen debido a la alta proporcion de mentiras.
   - **Resultado:**
     - Observe las decisiones finales de los nodos honestos (P1, P2 y P5):
       - P1 (ID impar) recibe: de P1(SI), P2(SI), P3(SI), P4(SI), P5(SI) -> Decide "SI".
       - P2 (ID par) recibe: de P1(SI), P2(SI), P3(NO), P4(NO), P5(SI) -> Recibe 3 "SI" y 2 "NO". Mayoria de "SI". Decide "SI".
       - P5 (ID impar) recibe: de P1(SI), P2(SI), P3(SI), P4(SI), P5(SI) -> Decide "SI".
       - Si ahora desactivamos al nodo P1 (para tener `N = 4` activos y `f = 2` bizantinos):
         - P2 (ID par) recibe: de P2(SI), P3(NO), P4(NO), P5(SI) -> Recibe 2 "SI" y 2 "NO" (Empate). Decide "NO".
         - P5 (ID impar) recibe: de P2(SI), P3(SI), P4(SI), P5(SI) -> Recibe 4 "SI". Decide "SI".
         - Las decisiones finales difieren (P2 decide "NO" y P5 decide "SI"), rompiendo el consenso de la red.
     - Compruebe que la UI muestra la alerta roja: "Consenso fallido. La presencia de fallas bizantinas impidio que la mayoria honesta acordara un valor uniforme."
     - Analisis: `N = 4`, `f = 2`. Condicion `4 >= 3(2) + 1` (4 >= 7) no se cumple. El consenso fallado demuestra la exactitud practica de la cota de tolerancia.

---

## API REST

### Gateway Principal (`/api/procesos`)

| Metodo | Endpoint | Descripcion |
|--------|----------|-------------|
| `GET` | `/api/procesos` | Obtiene el estado de todos los procesos en la red |
| `POST` | `/api/procesos/{id}/desactivar` | Desactiva un proceso especifico por ID |
| `POST` | `/api/procesos/{id}/activar` | Activa un proceso especifico por ID |
| `POST` | `/api/procesos/{id}/toggle-byzantine` | Cambia el estado de un proceso de honesto a bizantino y viceversa |
| `POST` | `/api/procesos/iniciar-eleccion` | Inicia una ronda del algoritmo Bully desde un nodo |
| `POST` | `/api/procesos/iniciar-consenso` | Inicia una ronda de consenso bizantino en todos los nodos activos |

### Proceso Individual (`/api/process`)

| Metodo | Endpoint | Descripcion |
|--------|----------|-------------|
| `GET` | `/api/process/state` | Devuelve el estado actual de ejecucion del proceso |
| `GET` | `/api/process/health` | Verificacion basica de funcionamiento (ping) |
| `POST` | `/api/process/toggle-byzantine` | Cambia localmente el comportamiento a honesto o bizantino |
| `GET` | `/api/process/vote` | Solicita el voto del proceso actual para la transaccion |
| `POST` | `/api/process/start-consensus` | Ordena al proceso iniciar la solicitud de votos a sus pares |
| `GET` | `/api/process/consensus-results` | Obtiene la matriz local de votos recibidos y decision local |
