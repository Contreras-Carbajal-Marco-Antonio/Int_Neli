#!/bin/bash
# =====================================================================
#  SIGOUAM - Base de datos de DESARROLLO accesible desde cualquier PC
#
#  Se corre UNA vez, como root, en el VPS (82.180.161.33):
#    ssh root@82.180.161.33 "mkdir -p /tmp/sigouam-deploy"
#    scp deploy/bd-remota.sh database/sigouam.sql database/sigouam_tablas.sql root@82.180.161.33:/tmp/sigouam-deploy/
#    ssh -t root@82.180.161.33 "bash /tmp/sigouam-deploy/bd-remota.sh"
#
#  Qué hace:
#   1. Crea la BD sigouam_dev (SEPARADA de sigouam_prod: desarrollar no toca
#      los datos reales) con database/sigouam.sql y database/sigouam_tablas.sql
#   2. Crea el usuario MySQL sigouam_dev@'%' (puede entrar desde cualquier IP)
#      con contraseña aleatoria y permisos SOLO sobre sigouam_dev.
#      Si el servidor tiene SSL, el usuario queda obligado a conectarse cifrado.
#   3. Hace que MySQL escuche en todas las interfaces (bind-address 0.0.0.0)
#      y abre el puerto 3306 en ufw. ESTO REINICIA MySQL unos segundos.
#   4. Imprime el contenido para el db.properties de cada computadora y lo
#      guarda en /var/www/sigouam/dev-db.properties (solo root lo lee).
#
#  Los demás usuarios de MySQL (root, superadmin, sigouam_prod, ParkAlert)
#  siguen siendo @localhost: aunque el puerto esté abierto, desde fuera no entran.
# =====================================================================
set -euo pipefail

ORIGEN="$(cd "$(dirname "$0")" && pwd)"
BD=sigouam_dev
BD_USUARIO=sigouam_dev
HOST_PUBLICO=82.180.161.33
PUERTO=3306
GUARDAR=/var/www/sigouam/dev-db.properties

paso() { echo; echo "==> $*"; }
falla() { echo "ERROR: $*" >&2; exit 1; }

[ "$(id -u)" -eq 0 ] || falla "corre este script como root"
[ -f "$ORIGEN/sigouam.sql" ] || falla "no encuentro sigouam.sql junto al script"

echo "Este script abre MySQL a internet (puerto ${PUERTO}) y REINICIA MySQL unos segundos"
echo "(ParkAlert y SIGOUAM producción pierden la BD mientras reinicia)."
read -r -p "¿Continuar? (s/n): " RESP
[ "$RESP" = "s" ] || [ "$RESP" = "S" ] || falla "cancelado"

paso "Contraseña del usuario superadmin de MySQL (no se muestra)"
read -r -s -p "superadmin: " MYSQL_PWD; echo
export MYSQL_PWD
mysql -u superadmin -e "SELECT 1" >/dev/null || falla "no se pudo entrar a MySQL con superadmin"

paso "1. Base de datos ${BD}"
if mysql -u superadmin -N -e "SHOW DATABASES LIKE '${BD}'" | grep -q "${BD}"; then
    echo "${BD} ya existe: no se toca (para reiniciarla bórrala con DROP DATABASE ${BD};)"
else
    tr -d '\r' < "$ORIGEN/sigouam.sql" \
        | sed -e "s/^CREATE DATABASE IF NOT EXISTS sigouam\$/CREATE DATABASE IF NOT EXISTS ${BD}/" \
              -e "s/^USE sigouam;\$/USE ${BD};/" \
        | mysql -u superadmin
    if [ -f "$ORIGEN/sigouam_tablas.sql" ]; then tr -d '\r' < "$ORIGEN/sigouam_tablas.sql" | mysql -u superadmin "$BD"; fi
    echo "${BD} creada con las contraseñas de desarrollo (Doctor2026!, Farmacia2026!, Recepcion2026!)"
fi

paso "2. Usuario ${BD_USUARIO}@'%'"
# validate_password de MySQL exige mayúscula, minúscula, número y símbolo: se agregan al final
BD_PASS="$(openssl rand -base64 30 | tr -d '/+=' | cut -c1-28)_Aa1"
TIENE_SSL="$(mysql -u superadmin -N -e "SHOW VARIABLES LIKE 'have_ssl'" | awk '{print $2}')"
if [ "$TIENE_SSL" = "YES" ]; then
    REQUIERE="REQUIRE SSL"
    URL_SSL="sslMode=REQUIRED"
    echo "El servidor tiene SSL: la conexión irá cifrada."
else
    REQUIERE="REQUIRE NONE"
    URL_SSL="useSSL=false"
    echo "AVISO: este MySQL no tiene SSL; la conexión NO irá cifrada."
fi
mysql -u superadmin <<SQL
CREATE USER IF NOT EXISTS '${BD_USUARIO}'@'%' IDENTIFIED BY '${BD_PASS}';
ALTER USER '${BD_USUARIO}'@'%' IDENTIFIED BY '${BD_PASS}' ${REQUIERE};
GRANT SELECT, INSERT, UPDATE, DELETE ON ${BD}.* TO '${BD_USUARIO}'@'%';
FLUSH PRIVILEGES;
SQL

paso "3. MySQL escuchando fuera de localhost"
if [ -d /etc/mysql/mysql.conf.d ]; then
    CONF_DIR=/etc/mysql/mysql.conf.d; SERVICIO=mysql        # MySQL de Oracle/Ubuntu
elif [ -d /etc/mysql/mariadb.conf.d ]; then
    CONF_DIR=/etc/mysql/mariadb.conf.d; SERVICIO=mariadb    # MariaDB
else
    falla "no encuentro la carpeta de configuración de MySQL en /etc/mysql"
fi
# Archivo propio con nombre "zz-" para que se lea al final y gane sobre mysqld.cnf
cat > "$CONF_DIR/zz-sigouam-remoto.cnf" <<CNF
# Creado por SIGOUAM bd-remota.sh: MySQL acepta conexiones remotas.
# Para volver a solo-localhost: borra este archivo y reinicia ${SERVICIO}.
[mysqld]
bind-address = 0.0.0.0
CNF
systemctl restart "$SERVICIO"
sleep 2
ss -ltn | awk '{print $4}' | grep -q "0.0.0.0:${PUERTO}\$\|\*:${PUERTO}\$\|\[::\]:${PUERTO}\$" \
    || falla "MySQL no quedó escuchando en el puerto ${PUERTO} para todas las IPs (revisa: ss -ltn)"
if command -v ufw >/dev/null && ufw status | grep -q "Status: active"; then
    ufw allow ${PUERTO}/tcp
fi

paso "4. Configuración para las computadoras"
URL="jdbc:mysql://${HOST_PUBLICO}:${PUERTO}/${BD}?${URL_SSL}&allowPublicKeyRetrieval=true&serverTimezone=America/Mexico_City&characterEncoding=UTF-8"
mkdir -p "$(dirname "$GUARDAR")"
cat > "$GUARDAR" <<PROPS
db.url=${URL}
db.user=${BD_USUARIO}
db.password=${BD_PASS}
PROPS
chmod 600 "$GUARDAR"

echo
echo "LISTO. Pega esto en src/main/resources/db.properties de cada computadora:"
echo "---------------------------------------------------------------------"
cat "$GUARDAR"
echo "---------------------------------------------------------------------"
echo "(también quedó guardado en ${GUARDAR})"
echo
echo "Si desde tu PC no conecta: en el panel de Hostinger (VPS > Firewall)"
echo "agrega una regla que permita TCP ${PUERTO} de entrada."
