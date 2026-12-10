# SIGOUAM — Base de datos, login y despliegue en producción

Basado en la página de Notion **"Documentación Técnica — Servidor e Infraestructura Prothec"**
(mismo patrón que ParkAlert: carpeta en `/var/www`, proceso en PM2, MySQL con usuario
propio, nginx como proxy y la app escuchando solo en `127.0.0.1`).

## 1. Resumen

| Elemento | Valor |
| --- | --- |
| URL pública | `https://prothec.com.mx/sigouam/` |
| Flujo | Internet → nginx :443 (sitio `prothec`) → `127.0.0.1:8090` (Tomcat 11) → contexto `/sigouam` |
| Servidor | VPS Hostinger `82.180.161.33` |
| Carpeta | `/var/www/sigouam/production/` (`tomcat/`, `start.sh`, `actualizar.sh`, `.env`, `CREDENCIALES.txt`, `logs/`) |
| Proceso PM2 | `sigouam` (bash → `start.sh` → `catalina.sh run` como usuario `sigouam`) |
| Java / Tomcat | Java 21 (ya instalado para ParkAlert) / Tomcat 11.0.27 |
| Memoria | `-Xms128m -Xmx256m`; PM2 reinicia si pasa de 500 MB |
| Base de datos | `sigouam_prod`, usuario MySQL `sigouam_prod@localhost` (`SELECT`, `INSERT`, `UPDATE`, `DELETE` solo sobre esa base) |
| nginx | `/etc/nginx/snippets/sigouam.conf`, incluido en el bloque 443 de `/etc/nginx/sites-available/prothec` |

¿Por qué `prothec.com.mx/sigouam/` con HTTPS y no por IP como ParkAlert? Porque ahora hay
login con contraseña: por HTTP viajaría en texto plano. El certificado de `prothec.com.mx` ya existe.

## 2. Base de datos

Script: `database/sigouam.sql`. Una sola tabla:

| Columna | Tipo | Notas |
| --- | --- | --- |
| `id_rol` | INT UNSIGNED, PK, AUTO_INCREMENT | |
| `nombre` | VARCHAR(30), UNIQUE | `doctor`, `farmacia`, `recepcionista` (es el "usuario" del login) |
| `descripcion` | VARCHAR(150) | Se muestra en la lista del login |
| `contrasena_hash` | VARCHAR(255) | PBKDF2-HMAC-SHA256, 120 000 iteraciones, sal aleatoria |
| `activo` | TINYINT(1) | `0` = el rol no puede entrar |
| `creado_en` | TIMESTAMP | |

Tablas del sistema: `database/sigouam_tablas.sql` (se ejecuta después de `sigouam.sql`, no borra datos).

| Tabla | Qué guarda | Estructura del código que la usa |
| --- | --- | --- |
| `pacientes` | Pacientes de triage (`estado`: espera / en_atencion / atendido) | `ColaPrioridad` (los que esperan) |
| `consultas` | Consultas (`estado`: borrador / finalizada; `en_historial`) | Consulta en curso y `Pila` del historial del día |
| `acciones_clinicas` | Diagnósticos, estudios y medicamentos de cada consulta | `Pila` de deshacer (las de la consulta en curso) |
| `recetas` | Recetas para farmacia (`estado`: pendiente / despachada); folio = `RX-` + id | `Cola` de farmacia |
| `medicamentos` | Inventario (`activo` = 0 cuando se elimina) | `Lista` del inventario (MergeSort y búsqueda binaria) |

La base impide dos pacientes en atención o dos consultas en curso al mismo tiempo (columnas generadas con `UNIQUE`),
aunque varias computadoras usen la misma base. Para crear las tablas en una base que ya existe: `deploy/bd-tablas.sh`.

Contraseñas de **desarrollo** (solo en tu PC): `Doctor2026!`, `Farmacia2026!`, `Recepcion2026!`.
En producción el instalador genera contraseñas nuevas al azar y las guarda en
`/var/www/sigouam/production/CREDENCIALES.txt` (permisos 600, solo root).

Cambiar la contraseña de un rol:

```bash
# En la PC (después de compilar):
java -cp target/classes mx.edu.utez.int_nelida.auth.Contrasenas "NuevaContraseña"
# En MySQL:
UPDATE roles SET contrasena_hash = '<hash>' WHERE nombre = 'doctor';
```

En el servidor, cambia las contraseñas de los roles con `superadmin` (la app nunca modifica la tabla `roles`).

## 3. Login y permisos

- `login.jsp` muestra los roles activos (leídos de la BD). Se elige el rol y se escribe su contraseña.
- `AuthFilter` protege todo excepto `login.jsp`, `/login`, `Css/` y `js/`.
  - Sin sesión: las páginas redirigen a `login.jsp`; las llamadas AJAX responden `401` en JSON
    (el JS manda al login).
  - Con sesión pero sin permiso: las páginas redirigen a `index.jsp`; AJAX responde `403` en JSON.
- Sesión de 30 min; cookie `HttpOnly`, `SameSite=Lax` y, en producción, `Secure`.
- 5 contraseñas incorrectas para el mismo rol desde la misma IP → ese rol queda bloqueado 5 minutos en esa IP.

| Vista / endpoint | recepcionista | doctor | farmacia |
| --- | :-: | :-: | :-: |
| Triage (`/triage`) | ✅ | ✅ (para llamar al siguiente paciente) | ❌ |
| Consultorio (`/consultorio`) | ❌ | ✅ | ❌ |
| Historial (`/historial`) | ❌ | ✅ | ❌ |
| Farmacia (`/farmacia`) | ❌ | ❌ | ✅ |
| Administración / inventario (`/medicamento`) | ❌ | ❌ | ✅ |
| Vista al entrar | Triage | Consultorio | Farmacia |

## 4. Endpoints

Todos son `POST` con formulario (`application/x-www-form-urlencoded; charset=UTF-8`).
Base: `https://prothec.com.mx/sigouam`.

**Cómo responden:**
- Con el encabezado `X-Requested-With: XMLHttpRequest` (así llama `js/sigouam.js`) responden JSON:
  `{"exito": true|false, "mensaje": "..."}` con `200` si sale bien, `400` si hay un error de validación,
  `401` sin sesión, `403` sin permiso y `409` en conflicto (llamar paciente con otro en consulta).
- Sin ese encabezado (formulario normal) redirigen a `index.jsp?vista=...` y el error se muestra en la vista.

### Sesión

| Endpoint | Parámetros | Resultado |
| --- | --- | --- |
| `POST /login` | `rol`, `contrasena` | `302` → `index.jsp?vista=<vista inicial>` o `302` → `login.jsp` con el error |
| `POST /logout` | — | `302` → `login.jsp?salio=1` |

### Triage — `POST /triage` (recepcionista, doctor)

| `accion` | Parámetros | Qué hace |
| --- | --- | --- |
| `registrar` | `nombre`, `edad` (1–120), `genero`, `motivo`, `prioridad` (1 alta, 2 media, 3 baja) | Agrega el paciente a la cola de prioridad |
| `actualizar` | `id` + los mismos de `registrar` | Edita un paciente en espera |
| `eliminar` | `id` | Lo quita de la cola |
| `llamar` | `consultorio` (opcional) | Pasa al siguiente paciente a consulta (`409` si ya hay uno en atención) |

### Consultorio — `POST /consultorio` (doctor)

| `accion` | Parámetros | Qué hace |
| --- | --- | --- |
| `agregar_accion` | `tipo` = `medicamento` (`medicamentoId`, `dosis`, `frecuencia`, `cantidad`), `diagnostico` (`diagnosticoTexto`) o `estudio` (`estudioTexto`); además `sintomas`, `signos`, `antecedentes`, `observaciones` | Agrega una indicación a la pila de la consulta |
| `deshacer` | campos clínicos | Quita la última indicación |
| `guardar_borrador` | campos clínicos | Guarda sin finalizar |
| `finalizar` | `sintomas`, `signos`, `antecedentes` (obligatorios) | Cierra la consulta, la manda al historial y la receta a farmacia |

### Historial — `POST /historial` (doctor)

| `accion` | Qué hace |
| --- | --- |
| `pop` | Saca la consulta más reciente de la pila para revalorarla |

### Farmacia — `POST /farmacia` (farmacia)

| `accion` | Qué hace |
| --- | --- |
| `despachar` | Despacha la primera receta de la cola y descuenta existencias |

### Inventario — `POST /medicamento` (farmacia)

| `accion` | Parámetros |
| --- | --- |
| `crear` | `nombre`, `categoria`, `cantidad`, `caducidad` (AAAA-MM-DD) |
| `actualizar` | `id` + los de `crear` |
| `eliminar` | `id` |

### Ejemplo con curl

```bash
U=https://prothec.com.mx/sigouam
curl -c s.txt -d rol=recepcionista --data-urlencode 'contrasena=<contraseña>' $U/login
curl -b s.txt -H 'X-Requested-With: XMLHttpRequest' \
     --data-urlencode 'nombre=Juan Pérez' -d edad=40 -d genero=Masculino \
     -d motivo=Dolor -d prioridad=1 -d accion=registrar $U/triage
# {"exito":true,"mensaje":"Paciente registrado en la cola de triage."}
```

> Los pacientes, colas, recetas e inventario siguen viviendo **en memoria** (pilas/colas/listas del
> proyecto). Solo los roles están en MySQL. Si se reinicia Tomcat, esos datos se reinician.

## 5. Cómo se despliega (primera vez)

En la PC, desde la carpeta del proyecto:

```powershell
.\mvnw -DskipTests package
ssh root@82.180.161.33 "mkdir -p /tmp/sigouam-deploy"
scp deploy/* target/sigouam.war database/sigouam.sql root@82.180.161.33:/tmp/sigouam-deploy/
ssh -t root@82.180.161.33 "bash /tmp/sigouam-deploy/instalar.sh"
```

`instalar.sh` pide la contraseña de `superadmin` de MySQL (está en Notion) y hace:

1. Crea el usuario de sistema `sigouam` (Tomcat no corre como root).
2. Descarga Tomcat 11.0.27, verifica su SHA-512, borra las apps de ejemplo y el manager,
   desactiva el puerto de apagado, deja el conector solo en `127.0.0.1:8090`, agrega
   `RemoteIpValve` (para que Tomcat sepa que el usuario llegó por HTTPS) y oculta las trazas de error.
3. Crea la BD `sigouam_prod` con `database/sigouam.sql` y `database/sigouam_tablas.sql`, y el usuario `sigouam_prod` (solo puede leer y escribir datos de esa base).
4. Genera contraseñas nuevas para los 3 roles → `CREDENCIALES.txt`.
5. Escribe `.env` (600) con `DB_URL`, `DB_USER` y `DB_PASSWORD` **entre comillas simples**
   (la lección de ParkAlert: sin comillas, el `&` de la URL corta la variable).
6. `pm2 start start.sh --name sigouam` + `pm2 save` (sobrevive a reinicios con `pm2-root`).
7. Copia el bloque de nginx a `/etc/nginx/snippets/sigouam.conf` y prueba `login.jsp` en local.

**Paso manual de nginx** (el sitio `prothec` sirve a varios clientes, por eso no se edita automáticamente):

```bash
cp /etc/nginx/sites-available/prothec /root/nginx-prothec.bak-$(date +%Y%m%d-%H%M%S)
nano /etc/nginx/sites-available/prothec
#   dentro del bloque "listen 443 ssl" agregar:   include snippets/sigouam.conf;
nginx -t && systemctl reload nginx
curl -s -o /dev/null -w "%{http_code}\n" https://prothec.com.mx/sigouam/login.jsp   # 200
curl -s -o /dev/null -w "%{http_code}\n" https://prothec.com.mx/                     # 200 (lo demás sigue igual)
```

## 6. Operación diaria

```bash
pm2 list                                   # sigouam debe decir online
pm2 logs sigouam --lines 50 --nostream     # logs recientes
pm2 restart sigouam                        # reiniciar (borra pacientes en memoria)
cat /var/www/sigouam/production/CREDENCIALES.txt
curl -s -o /dev/null -w "%{http_code}\n" http://127.0.0.1:8090/sigouam/login.jsp
```

## 7. Subir una versión nueva

```powershell
.\mvnw -DskipTests package
scp target/sigouam.war root@82.180.161.33:/tmp/sigouam.war
ssh root@82.180.161.33 "bash /var/www/sigouam/production/actualizar.sh"
```

`actualizar.sh` guarda el WAR anterior en `sigouam.war.anterior`, cambia el WAR y espera a que
`login.jsp` responda 200. No toca la BD ni las contraseñas.

## 8. Pruebas hechas (local, Tomcat 11.0.27 + MariaDB de XAMPP, 09/dic/2026)

- Sin sesión: `index.jsp` y `/` → 302 al login; AJAX a `/triage` → 401 JSON.
- El login lista los 3 roles desde la BD; contraseña incorrecta → "Rol o contraseña incorrectos."
- Cookie de sesión `HttpOnly; SameSite=Lax`; páginas con `Cache-Control: no-store`.
- Cada rol ve solo sus pestañas; `?vista=` de otro rol cae en su vista inicial;
  abrir `Farmacia.jsp` directo → 302; AJAX a endpoints de otro rol → 403.
- Flujo completo: recepcionista registra → doctor llama, receta y finaliza → farmacia despacha
  (RX-1000) → aparece en el historial.
- 5 fallos en `farmacia` bloquean solo `farmacia`; `doctor` sigue entrando.
- Hash PBKDF2 generado en Python (instalador) verificado por la clase Java.
