#!/bin/bash
# =====================================================================
#  SIGOUAM - Crea las tablas del sistema (pacientes, consultas, recetas,
#  inventario) en una base que ya existe en el VPS.
#
#  Se corre como root en el servidor (82.180.161.33):
#    ssh root@82.180.161.33 "mkdir -p /tmp/sigouam-deploy"
#    scp deploy/bd-tablas.sh database/sigouam_tablas.sql root@82.180.161.33:/tmp/sigouam-deploy/
#    ssh -t root@82.180.161.33 "bash /tmp/sigouam-deploy/bd-tablas.sh"
#
#  Por defecto usa la base de desarrollo sigouam_dev. Para otra base:
#    ssh -t root@82.180.161.33 "bash /tmp/sigouam-deploy/bd-tablas.sh sigouam_prod"
#
#  No borra nada (CREATE TABLE IF NOT EXISTS): se puede correr otra vez sin perder datos.
#  Si la base es sigouam_prod, además deja que su usuario pueda guardar datos
#  (antes solo podía leer los roles).
# =====================================================================
set -euo pipefail

ORIGEN="$(cd "$(dirname "$0")" && pwd)"
BD="${1:-sigouam_dev}"

falla() { echo "ERROR: $*" >&2; exit 1; }

[ "$(id -u)" -eq 0 ] || falla "corre este script como root"
[ -f "$ORIGEN/sigouam_tablas.sql" ] || falla "no encuentro sigouam_tablas.sql junto al script"
case "$BD" in sigouam_dev|sigouam_prod) ;; *) falla "base no válida: $BD (usa sigouam_dev o sigouam_prod)";; esac

echo "Contraseña del usuario superadmin de MySQL (no se muestra)"
read -r -s -p "superadmin: " MYSQL_PWD; echo
export MYSQL_PWD
mysql -u superadmin -e "SELECT 1" >/dev/null || falla "no se pudo entrar a MySQL con superadmin"
mysql -u superadmin -N -e "SHOW DATABASES LIKE '${BD}'" | grep -q "${BD}" || falla "la base ${BD} no existe"

echo
echo "==> Creando tablas en ${BD}"
tr -d '\r' < "$ORIGEN/sigouam_tablas.sql" | mysql -u superadmin "$BD"

if [ "$BD" = "sigouam_prod" ]; then
    echo
    echo "==> Permisos de escritura para sigouam_prod@localhost"
    mysql -u superadmin -e "GRANT SELECT, INSERT, UPDATE, DELETE ON sigouam_prod.* TO 'sigouam_prod'@'localhost'; FLUSH PRIVILEGES;"
fi

echo
echo "LISTO. Tablas en ${BD}:"
mysql -u superadmin "$BD" -e "SHOW TABLES;"
