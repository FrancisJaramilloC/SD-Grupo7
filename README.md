# SD-Grupo7

Simulación web interactiva del **Algoritmo Bully** para la elección dinámica de un coordinador en sistemas distribuidos. Permite activar/desactivar nodos en tiempo real, observar el flujo de mensajes distribuidos y analizar métricas de convergencia.

Preparado para escalar a un **cluster real** con procesos independientes ejecutándose en distintas máquinas.

## Stack Tecnológico

| Capa | Tecnología |
|------|-----------|
| Backend / Gateway | Java + Spring Boot 3.4.4 |
| Procesos (cluster) | Java + Spring Boot 3.4.4 (módulo independiente) |
| Frontend | React 19 + TypeScript 6 + Vite 8 |
| Comunicación | REST API (JSON) + WebSockets |
| Build | Maven, npm |
| Contenedores | Docker + docker-compose |

## Estructura del proyecto

```
Practica_Bully/
├── backend/                        # Gateway / API principal (simulación + proxy a cluster)
│   └── src/main/java/com/bully/
│       ├── BullyApplication.java
│       ├── config/                 # WebSocket, ClusterProperties
│       ├── controller/             # REST controller + WebSocket handler
│       ├── domain/model/           # Entidad Proceso
│       ├── dto/                    # EstadoRed, MensajeRed
│       └── service/                # BullyElectionService, ClusterElectionService, ProcessClient
├── process/                        # Módulo para ejecutar un Proceso individual en el cluster
│   └── src/main/java/com/bully/process/
│       ├── ProcessApplication.java
│       ├── client/                 # PeerClient (HTTP a procesos pares)
│       ├── config/                 # ProcessConfig (ID, peers)
│       ├── controller/             # API para comunicación entre procesos
│       ├── model/                  # ProcessState
│       └── service/                # BullyProcessService (lógica Bully local)
├── frontend/                       # React SPA
│   └── src/
│       ├── components/             # Dashboard, NetworkTopology, ConsoleLog, MetricsPanel
│       └── services/               # bullyService (API + WebSocket)
├── docker-compose.yml              # Orquestación del cluster completo
├── Dockerfile                      # En backend/ y process/
└── README.md
```

## Modos de operación

### 1. Simulación local (por defecto)

El gateway gestiona 5 procesos en memoria. Ideal para desarrollo y pruebas.

```
cluster.enabled=false   # en application.properties
```

### 2. Modo distribuido (cluster real)

Cada proceso se ejecuta como una aplicación Spring Boot independiente
(una por máquina o contenedor). El gateway actúa como proxy consultando
cada proceso vía HTTP.

```
cluster.enabled=true    # en application.properties
cluster.process-urls=http://host1:8081,http://host2:8082,...
```

## Cómo funciona

1. **Inicialización**: 5 procesos (P1-P5), todos activos, el de mayor ID es coordinador.
2. **Fallo**: El usuario "mata" al coordinador desde la UI.
3. **Elección**: El proceso de menor ID activo inicia el algoritmo:
   - Envía `ELECTION` a los procesos con ID mayor.
   - Los procesos superiores responden `OK`.
   - El de mayor ID activo se proclama `COORDINATOR`.
4. **Convergencia**: La UI actualiza el nuevo coordinador y las métricas.

## Cómo ejecutar

### Simulación local

```bash
# Terminal 1: Backend (Gateway + simulación)
cd Practica_Bully/backend
mvn spring-boot:run          # http://localhost:8080

# Terminal 2: Frontend
cd Practica_Bully/frontend
npm install && npm run dev   # http://localhost:5173
```

### Cluster con Docker

```bash
cd Practica_Bully
docker-compose up --build
```

Esto levanta:
- `gateway` en `http://localhost:8080`
- `process1` a `process5` en puertos `8081`-`8085`
- El frontend se ejecuta aparte con `npm run dev`

### Cluster real (máquinas separadas)

En cada máquina:
```bash
cd Practica_Bully/process
mvn package
java -jar target/bully-process-1.0.0.jar \
  --server.port=8081 \
  --process.id=1 \
  --process.peers=http://maquina2:8082,http://maquina3:8083,...
```

## API REST

### Gateway (`/api/procesos`)

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| `GET` | `/api/procesos` | Estado completo de la red |
| `POST` | `/api/procesos/{id}/desactivar` | Desactivar un proceso |
| `POST` | `/api/procesos/{id}/activar` | Reactivar un proceso |
| `POST` | `/api/procesos/iniciar-eleccion` | Iniciar elección `{"procesoInicio": 2}` |

### Proceso individual (`/api/process`)

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| `GET` | `/api/process/state` | Estado del proceso |
| `GET` | `/api/process/health` | Health check |
| `POST` | `/api/process/receive-election` | Recibir ELECTION |
| `POST` | `/api/process/receive-ok` | Recibir OK |
| `POST` | `/api/process/receive-coordinator` | Recibir COORDINATOR |
| `POST` | `/api/process/deactivate` | Desactivar proceso |
| `POST` | `/api/process/activate` | Reactivar proceso |
| `POST` | `/api/process/start-election` | Iniciar elección |

## WebSocket

- **Endpoint**: `ws://localhost:8080/ws/election`
- Mensajes JSON con `remitente`, `tipo` (`ELECTION`, `OK`, `COORDINATOR`, `STATE_UPDATE`), `destinatario` y `timestamp`.
