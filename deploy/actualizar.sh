#!/bin/bash
# Sube una versión nueva de SIGOUAM (no toca la BD ni las contraseñas).
#   En tu PC:      ./mvnw -DskipTests package
#                  scp target/sigouam.war root@82.180.161.33:/tmp/sigouam.war
#   En el servidor: bash /var/www/sigouam/production/actualizar.sh
set -euo pipefail
BASE=/var/www/sigouam/production
NUEVO=${1:-/tmp/sigouam.war}

[ -f "$NUEVO" ] || { echo "No encuentro $NUEVO" >&2; exit 1; }
pm2 stop sigouam
cp "$BASE/tomcat/webapps/sigouam.war" "$BASE/sigouam.war.anterior" 2>/dev/null || true
rm -rf "$BASE/tomcat/webapps/sigouam" "$BASE/tomcat/webapps/sigouam.war"
install -o sigouam -g sigouam -m 644 "$NUEVO" "$BASE/tomcat/webapps/sigouam.war"
pm2 start sigouam
for i in $(seq 1 30); do
    CODIGO=$(curl -s -o /dev/null -w '%{http_code}' http://127.0.0.1:8090/sigouam/login.jsp || true)
    [ "$CODIGO" = "200" ] && break
    sleep 2
done
echo "login.jsp local -> HTTP ${CODIGO}"
echo "Si algo falla, la versión anterior quedó en $BASE/sigouam.war.anterior"
