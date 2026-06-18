# Guía de Uso: Algoritmo Bully en un Cluster Real

Esta guía explica cómo desplegar y ejecutar el algoritmo Bully en un cluster
de computadoras reales, donde cada proceso (P1-P5) se ejecuta en una máquina
independiente comunicándose por la red.

---

## Arquitectura del cluster

```
┌──────────┐     ┌──────────┐     ┌──────────┐     ┌──────────┐     ┌──────────┐
│  Máquina 1 │     │  Máquina 2 │     │  Máquina 3 │     │  Máquina 4 │     │  Máquina 5 │
│  Proceso 1 │     │  Proceso 2 │     │  Proceso 3 │     │  Proceso 4 │     │  Proceso 5 │
│  :8081     │◄───►│  :8082     │◄───►│  :8083     │◄───►│  :8084     │◄───►│  :8085     │
└──────────┘     └──────────┘     └──────────┘     └──────────┘     └──────────┘
       ▲               ▲               ▲               ▲               ▲
       │               │               │               │               │
       └───────────────┴───────────────┴───────────────┴───────────────┘
                                       │
                              ┌────────────────┐
                              │   Máquina G/W  │
                              │   Gateway      │
                              │   :8080        │
                              └────────────────┘
                                       │
                              ┌────────────────┐
                              │   Frontend     │
                              │   React (Vite) │
                              │   :5173        │
                              └────────────────┘
```

- **Gateway**: Máquina que ejecuta el backend como proxy, expone la API al frontend.
- **Frontend**: Puede ir en la misma máquina que el gateway o en otra.
- **Procesos (P1-P5)**: Cada uno en una máquina distinta (o en contenedores).

---

## Prerrequisitos

En cada máquina del cluster:

| Herramienta | Versión mínima |
|-------------|---------------|
| Java JDK | 21+ |
| Maven | 3.8+ |
| Git | (para clonar el repo) |

En la máquina del gateway, adicionalmente:
| Herramienta | Versión |
|-------------|---------|
| Node.js | 18+ |
| npm | 9+ |

### Verificar instalación

```bash
java -version
mvn -version
node -v
npm -v
```

---

## 1. Compilar el módulo process

En cada máquina que ejecutará un proceso, compilar el módulo `process`:

```bash
git clone <url-del-repositorio> sd-grupo7
cd sd-grupo7/Practica_Bully/process
mvn clean package -DskipTests
```

Esto genera `target/bully-process-1.0.0.jar`.

> También se puede compilar una sola vez y copiar el JAR a las demás máquinas
> si todas usan el mismo sistema operativo y arquitectura.

---

## 2. Configurar las máquinas

Asignar IPs fijas a cada máquina del cluster. Por ejemplo:

| Proceso | IP | Puerto |
|---------|----|--------|
| P1 | 192.168.1.101 | 8081 |
| P2 | 192.168.1.102 | 8082 |
| P3 | 192.168.1.103 | 8083 |
| P4 | 192.168.1.104 | 8084 |
| P5 | 192.168.1.105 | 8085 |
| Gateway | 192.168.1.100 | 8080 |
| Frontend | 192.168.1.100 | 5173 |

> Todas las máquinas deben poder comunicarse entre sí en los puertos indicados.
> Verificar que no hay firewalls bloqueando las conexiones.

---

## 3. Ejecutar los procesos

En cada máquina, ejecutar su proceso correspondiente.

### Máquina P1 (192.168.1.101)

```bash
cd sd-grupo7/Practica_Bully/process
java -jar target/bully-process-1.0.0.jar \
  --server.port=8081 \
  --process.id=1 \
  --process.peers=http://192.168.1.102:8082,http://192.168.1.103:8083,http://192.168.1.104:8084,http://192.168.1.105:8085 \
  --process.gateway-url=http://192.168.1.100:8080
```

### Máquina P2 (192.168.1.102)

```bash
java -jar target/bully-process-1.0.0.jar \
  --server.port=8082 \
  --process.id=2 \
  --process.peers=http://192.168.1.101:8081,http://192.168.1.103:8083,http://192.168.1.104:8084,http://192.168.1.105:8085 \
  --process.gateway-url=http://192.168.1.100:8080
```

### Máquina P3 (192.168.1.103)

```bash
java -jar target/bully-process-1.0.0.jar \
  --server.port=8083 \
  --process.id=3 \
  --process.peers=http://192.168.1.101:8081,http://192.168.1.102:8082,http://192.168.1.104:8084,http://192.168.1.105:8085 \
  --process.gateway-url=http://192.168.1.100:8080
```

### Máquina P4 (192.168.1.104)

```bash
java -jar target/bully-process-1.0.0.jar \
  --server.port=8084 \
  --process.id=4 \
  --process.peers=http://192.168.1.101:8081,http://192.168.1.102:8082,http://192.168.1.103:8083,http://192.168.1.105:8085 \
  --process.gateway-url=http://192.168.1.100:8080
```

### Máquina P5 (192.168.1.105)

```bash
java -jar target/bully-process-1.0.0.jar \
  --server.port=8085 \
  --process.id=5 \
  --process.peers=http://192.168.1.101:8081,http://192.168.1.102:8082,http://192.168.1.103:8083,http://192.168.1.104:8084 \
  --process.gateway-url=http://192.168.1.100:8080
```

### Verificar que cada proceso está vivo

```bash
curl http://localhost:8081/api/process/health
# Respuesta esperada: 200 OK

curl http://192.168.1.101:8081/api/process/state
# {"id":1,"activo":true,"coordinador":false}
```

---

## 4. Configurar y ejecutar el Gateway

En la máquina gateway (192.168.1.100):

### 4.1. Compilar el backend

```bash
cd sd-grupo7/Practica_Bully/backend
mvn clean package -DskipTests
```

### 4.2. Ejecutar en modo distribuido

```bash
java -jar target/bully-backend-1.0.0.jar \
  --server.port=8080 \
  --cluster.enabled=true \
  --cluster.process-urls=http://192.168.1.101:8081,http://192.168.1.102:8082,http://192.168.1.103:8083,http://192.168.1.104:8084,http://192.168.1.105:8085
```

### 4.3. Verificar el gateway

```bash
curl http://localhost:8080/api/procesos
```

Respuesta esperada:
```json
{
  "procesos": [
    {"id":1,"activo":true,"coordinador":false},
    {"id":2,"activo":true,"coordinador":false},
    {"id":3,"activo":true,"coordinador":false},
    {"id":4,"activo":true,"coordinador":false},
    {"id":5,"activo":true,"coordinador":true}
  ],
  "totalMensajes": 0,
  "coordinadorId": 5
}
```

---

## 5. Ejecutar el Frontend

En la máquina gateway (o en cualquier máquina con acceso a la red):

```bash
cd sd-grupo7/Practica_Bully/frontend

# Editar la URL del backend si es necesario
# bullyService.ts → API_BASE = 'http://192.168.1.100:8080/api'
# bullyService.ts → WS_URL = 'ws://192.168.1.100:8080/ws/election'

npm install
npm run dev
```

Abrir en el navegador: `http://192.168.1.100:5173`

---

## 6. Interacción con el sistema

### Estado inicial
- Los 5 procesos aparecen en verde (activos).
- P5 tiene borde dorado y corona (coordinador).
- El panel de métricas muestra 0 mensajes, 5/5 activos, coordinador P5.

### 6.1. Matar al coordinador
1. Hacer clic en **"Matar P5 (Coordinador)"**.
2. El proceso P5 se vuelve rojo (inactivo) y pierde su corona.
3. El métrico "Coordinador" cambia a `---`.

### 6.2. Iniciar elección
1. Hacer clic en **"Iniciar simulación desde P2"**.
2. Observar en la consola cómo fluyen los mensajes:
   - `P2 → ELECTION → P3`
   - `P2 → ELECTION → P4`
   - `P3 → OK → P2`
   - `P4 → OK → P2`
   - `P4 → COORDINATOR → P1`
   - `P4 → COORDINATOR → P2`
   - `P4 → COORDINATOR → P3`
   - `P4 → COORDINATOR → ALL`
3. P4 se marca como nuevo coordinador (borde dorado + corona).
4. Las métricas se actualizan con el total de mensajes.

### 6.3. Reactivar P5
1. Hacer clic en **"Reactivar P5"**.
2. P5 vuelve a verde (activo), pero ya no es coordinador.

### 6.4. Refrescar estado
Usar el botón **"Refrescar Estado"** para forzar una actualización manual.

---

## 7. Verificar comunicación entre procesos

### Probar comunicación directa entre procesos

Desde P1, enviar un ELECTION manual a P2:

```bash
curl -X POST http://192.168.1.102:8082/api/process/receive-election \
  -H "Content-Type: application/json" \
  -d '{"type":"ELECTION","senderId":1,"receiverId":2}'
```

Desde P2, responder OK a P1:

```bash
curl -X POST http://192.168.1.101:8081/api/process/receive-ok \
  -H "Content-Type: application/json" \
  -d '{"type":"OK","senderId":2,"receiverId":1}'
```

### Iniciar elección directamente desde un proceso

```bash
curl -X POST http://192.168.1.102:8082/api/process/start-election
```

---

## 8. Solución de problemas

### 8.1. No se puede conectar a un proceso

Verificar:
```bash
# ¿El proceso está corriendo?
ps aux | grep bully-process

# ¿El puerto está escuchando?
ss -tlnp | grep 8081

# ¿Firewall permitiendo?
sudo ufw status
# Si está activo: sudo ufw allow 8081/tcp

# ¿La IP es correcta?
ping 192.168.1.101
```

### 8.2. El gateway no ve los procesos

Revisar los logs del gateway:
```bash
# Buscar errores de conexión
curl http://localhost:8080/api/procesos
# Si algún proceso falla, el gateway lo marca como inactivo por defecto
```

### 8.3. La UI no se actualiza

- Verificar que el WebSocket esté conectado (consola del navegador).
- Verificar que el gateway esté corriendo en el puerto 8080.
- Hacer clic en "Refrescar Estado".

### 8.4. Puerto ocupado

Si el puerto ya está en uso, cambiar a otro:
```bash
# Encontrar el proceso usando el puerto
lsof -i :8081
kill -9 <PID>

# O usar otro puerto
java -jar bully-process-1.0.0.jar --server.port=9091 ...
```

---

## 9. Ejecutar sin gateway (solo procesos)

Si se quiere probar la comunicación entre procesos sin el gateway:

1. Iniciar los 5 procesos en sus máquinas.
2. Comunicarse directamente con cada uno vía curl.
3. Iniciar una elección manual desde cualquier proceso:

```bash
curl -X POST http://192.168.1.102:8082/api/process/start-election
```

4. Verificar el estado de cada proceso:

```bash
curl -s http://192.168.1.101:8081/api/process/state | jq .
curl -s http://192.168.1.102:8082/api/process/state | jq .
curl -s http://192.168.1.103:8083/api/process/state | jq .
curl -s http://192.168.1.104:8084/api/process/state | jq .
curl -s http://192.168.1.105:8085/api/process/state | jq .
```

El proceso con `"coordinador":true` y el ID más alto activo es el coordinador.

---

## 10. Ejecutar todo en una sola máquina (modo desarrollo)

Para pruebas locales sin cluster real, usar docker-compose:

```bash
cd Practica_Bully
docker-compose up --build
```

Esto levanta 5 contenedores de proceso + 1 gateway. Luego ejecutar el frontend:

```bash
cd Practica_Bully/frontend
npm install
npm run dev
```
