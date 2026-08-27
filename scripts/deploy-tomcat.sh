#!/usr/bin/env bash
# =====================================================================
#  Deploiement des trois .war sur un Tomcat 9 local.
#
#  Usage :  ./scripts/deploy-tomcat.sh /chemin/vers/apache-tomcat-9
#           (ou definir la variable CATALINA_HOME au prealable)
# =====================================================================
set -e

TOMCAT="${1:-$CATALINA_HOME}"

if [ -z "$TOMCAT" ] || [ ! -d "$TOMCAT/webapps" ]; then
  echo "Tomcat introuvable. Passez son chemin en argument :"
  echo "   ./scripts/deploy-tomcat.sh /c/java-dev-tools/apache-tomcat-9.0.112"
  exit 1
fi

RACINE="$(cd "$(dirname "$0")/.." && pwd)"

echo "== 1/2  Construction des modules =="
( cd "$RACINE" && mvn -q clean install )

echo "== 2/2  Copie des .war vers $TOMCAT/webapps =="
for module in ihm api webservices; do
  cp "$RACINE/$module/target/$module.war" "$TOMCAT/webapps/"
  echo "   $module.war deploye"
done

echo
echo "Demarrez Tomcat puis ouvrez :"
echo "   http://localhost:8080/ihm/"
echo "   http://localhost:8080/api/"
echo "   http://localhost:8080/webservices/"
