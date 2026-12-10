#!/bin/bash
# =====================================================================
#  SIGOUAM - Instalación en el VPS de Hostinger (82.180.161.33)
#
#  Se corre UNA sola vez, como root, en el servidor:
#    bash /tmp/sigouam-deploy/instalar.sh
#
#  Antes de correrlo, copia desde tu PC los scripts, el WAR y el SQL:
#    ssh root@82.180.161.33 "mkdir -p /tmp/sigouam-deploy"
#    scp deploy/* target/sigouam.war database/sigouam.sql database/sigouam_tablas.sql root@82.180.161.33:/tmp/sigouam-deploy/
#
#  Qué hace (sigue el patrón de "Servidor e Infraestructura Prothec" en Notion):
#   1. Crea el usuario de sistema "sigouam" (Tomcat no corre como root)
#   2. Instala Tomcat 11.0.27 en /var/www/sigouam/production/tomcat
#      escuchando solo en 127.0.0.1:8090 (solo nginx llega a él),
#      sin mostrar trazas de error al usuario
#   3. Crea la BD sigouam_prod con todas sus tablas y el usuario MySQL sigouam_prod
#      (solo SELECT/INSERT/UPDATE/DELETE sobre esa base)
#   4. Genera contraseñas nuevas para los 3 roles y las guarda en CREDENCIALES.txt
#   5. Registra el proceso en PM2 ("sigouam") y hace pm2 save
#   6. Deja el bloque de nginx en /etc/nginx/snippets/sigouam.conf
#      (el include en el sitio prothec se agrega a mano, ver DESPLIEGUE.md)
# =====================================================================
set -euo pipefail

ORIGEN="$(cd "$(dirname "$0")" && pwd)"
BASE=/var/www/sigouam/production
TOMCAT_VER=11.0.27
TOMCAT_URL="https://archive.apache.org/dist/tomcat/tomcat-11/v${TOMCAT_VER}/bin/apache-tomcat-${TOMCAT_VER}.tar.gz"
PUERTO=8090
BD=sigouam_prod
BD_USUARIO=sigouam_prod

paso() { echo; echo "==> $*"; }
falla() { echo "ERROR: $*" >&2; exit 1; }

[ "$(id -u)" -eq 0 ] || falla "corre este script como root"
[ -f "$ORIGEN/sigouam.war" ] || falla "no encuentro sigouam.war junto al script"
[ -f "$ORIGEN/sigouam.sql" ] || falla "no encuentro sigouam.sql junto al script"
[ -f "$ORIGEN/sigouam_tablas.sql" ] || falla "no encuentro sigouam_tablas.sql junto al script"
[ ! -e "$BASE" ] || falla "$BASE ya existe. Para subir una versión nueva usa actualizar.sh"
command -v java >/dev/null || falla "falta Java (apt install openjdk-21-jre-headless)"
command -v pm2 >/dev/null || falla "falta PM2"
if ss -ltn | awk '{print $4}' | grep -q ":${PUERTO}\$"; then
    falla "el puerto ${PUERTO} ya está ocupado; cambia PUERTO en el script y en nginx-sigouam.conf"
fi

paso "Contraseña del usuario superadmin de MySQL (no se muestra)"
read -r -s -p "superadmin: " MYSQL_PWD; echo
export MYSQL_PWD
mysql -u superadmin -e "SELECT 1" >/dev/null || falla "no se pudo entrar a MySQL con superadmin"

paso "1. Usuario de sistema 'sigouam'"
id sigouam >/dev/null 2>&1 || useradd --system --no-create-home --shell /usr/sbin/nologin sigouam

paso "2. Tomcat ${TOMCAT_VER}"
mkdir -p "$BASE" "$BASE/logs"
TMP=$(mktemp -d)
curl -fsSL "$TOMCAT_URL" -o "$TMP/tomcat.tar.gz"
curl -fsSL "$TOMCAT_URL.sha512" -o "$TMP/tomcat.tar.gz.sha512"
( cd "$TMP" && echo "$(cut -d' ' -f1 tomcat.tar.gz.sha512)  tomcat.tar.gz" | sha512sum -c - ) \
    || falla "la firma SHA-512 de Tomcat no coincide"
mkdir -p "$BASE/tomcat"
tar -xzf "$TMP/tomcat.tar.gz" -C "$BASE/tomcat" --strip-components=1
rm -rf "$TMP"
# Sin las apps de ejemplo ni el manager
rm -rf "$BASE/tomcat/webapps/"*
# Puerto de apagado desactivado, conector solo en localhost:8090,
# y RemoteIpValve para que Tomcat sepa que el usuario llegó por HTTPS (cookie Secure)
SERVER_XML="$BASE/tomcat/conf/server.xml"
sed -i 's/port="8005" shutdown="SHUTDOWN"/port="-1" shutdown="SHUTDOWN"/' "$SERVER_XML"
sed -i "s/<Connector port=\"8080\"/<Connector port=\"${PUERTO}\" address=\"127.0.0.1\"/" "$SERVER_XML"
sed -i 's#</Host>#  <Valve className="org.apache.catalina.valves.RemoteIpValve" remoteIpHeader="X-Forwarded-For" protocolHeader="X-Forwarded-Proto" />\n        <Valve className="org.apache.catalina.valves.ErrorReportValve" showReport="false" showServerInfo="false" />\n      </Host>#' "$SERVER_XML"
grep -q "address=\"127.0.0.1\"" "$SERVER_XML" || falla "no se pudo ajustar el conector en server.xml"
cp "$ORIGEN/sigouam.war" "$BASE/tomcat/webapps/sigouam.war"
chown -R sigouam:sigouam "$BASE/tomcat"

paso "3. Base de datos ${BD} y usuario ${BD_USUARIO}"
BD_PASS="$(openssl rand -base64 24 | tr -d '/+=' | cut -c1-24)Aa1!"
tr -d '\r' < "$ORIGEN/sigouam.sql" \
    | sed -e "s/^CREATE DATABASE IF NOT EXISTS sigouam\$/CREATE DATABASE IF NOT EXISTS ${BD}/" \
          -e "s/^USE sigouam;\$/USE ${BD};/" \
    | mysql -u superadmin
tr -d '\r' < "$ORIGEN/sigouam_tablas.sql" | mysql -u superadmin "$BD"
mysql -u superadmin <<SQL
CREATE USER IF NOT EXISTS '${BD_USUARIO}'@'localhost' IDENTIFIED BY '${BD_PASS}';
ALTER USER '${BD_USUARIO}'@'localhost' IDENTIFIED BY '${BD_PASS}';
GRANT SELECT, INSERT, UPDATE, DELETE ON ${BD}.* TO '${BD_USUARIO}'@'localhost';
FLUSH PRIVILEGES;
SQL

paso "4. Contraseñas de producción de los roles"
generar_hash() {
    python3 - "$1" <<'PY'
import base64, hashlib, os, sys
sal = os.urandom(16)
h = hashlib.pbkdf2_hmac("sha256", sys.argv[1].encode("utf-8"), sal, 120000, 32)
print("pbkdf2_sha256$120000$" + base64.b64encode(sal).decode() + "$" + base64.b64encode(h).decode())
PY
}
: > "$BASE/CREDENCIALES.txt"
chmod 600 "$BASE/CREDENCIALES.txt"
echo "SIGOUAM producción - contraseñas de los roles ($(date '+%Y-%m-%d %H:%M'))" >> "$BASE/CREDENCIALES.txt"
for ROL in doctor farmacia recepcionista; do
    PASS_ROL="$(openssl rand -base64 12 | tr -d '/+=' | cut -c1-12)"
    HASH="$(generar_hash "$PASS_ROL")"
    mysql -u superadmin "$BD" -e "UPDATE roles SET contrasena_hash = '${HASH}' WHERE nombre = '${ROL}';"
    echo "  ${ROL}: ${PASS_ROL}" >> "$BASE/CREDENCIALES.txt"
done

paso "5. .env, start.sh y PM2"
cat > "$BASE/.env" <<ENV
DB_URL='jdbc:mysql://127.0.0.1:3306/${BD}?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Mexico_City&characterEncoding=UTF-8'
DB_USER='${BD_USUARIO}'
DB_PASSWORD='${BD_PASS}'
ENV
chmod 600 "$BASE/.env"
install -m 700 "$ORIGEN/start.sh" "$BASE/start.sh"
install -m 700 "$ORIGEN/actualizar.sh" "$BASE/actualizar.sh"
pm2 start "$BASE/start.sh" --name sigouam --interpreter bash \
    --max-memory-restart 500M --restart-delay 5000 \
    --output "$BASE/logs/out.log" --error "$BASE/logs/error.log" --time
pm2 save

paso "6. Snippet de nginx"
install -m 644 "$ORIGEN/nginx-sigouam.conf" /etc/nginx/snippets/sigouam.conf

paso "Esperando a que Tomcat arranque"
for i in $(seq 1 30); do
    CODIGO=$(curl -s -o /dev/null -w '%{http_code}' "http://127.0.0.1:${PUERTO}/sigouam/login.jsp" || true)
    [ "$CODIGO" = "200" ] && break
    sleep 2
done
echo "login.jsp local -> HTTP ${CODIGO}"

echo
echo "LISTO. Contraseñas de los roles:"
cat "$BASE/CREDENCIALES.txt"
echo
echo "Falta un paso manual: agregar 'include snippets/sigouam.conf;' en el bloque"
echo "listen 443 de /etc/nginx/sites-available/prothec (ver DESPLIEGUE.md)."
