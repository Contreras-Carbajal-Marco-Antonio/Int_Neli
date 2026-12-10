#!/bin/bash
# Arranca Tomcat de SIGOUAM. Lo ejecuta PM2 (proceso "sigouam").
# Lee las credenciales de la BD de .env (solo root puede leerlo) y
# después corre Tomcat como el usuario sin privilegios "sigouam".
cd /var/www/sigouam/production || exit 1
set -a
. ./.env
set +a
export CATALINA_HOME=/var/www/sigouam/production/tomcat
export CATALINA_BASE=/var/www/sigouam/production/tomcat
export CATALINA_OPTS="-Xms128m -Xmx256m -XX:+ExitOnOutOfMemoryError -Duser.timezone=America/Mexico_City"
exec setpriv --reuid=sigouam --regid=sigouam --init-groups "$CATALINA_HOME/bin/catalina.sh" run
