@echo off
REM =====================================================================
REM  Deploiement des trois .war sur un Tomcat 9 local (Windows).
REM
REM  Usage :  scripts\deploy-tomcat.bat C:\java-dev-tools\apache-tomcat-9.0.112
REM =====================================================================
setlocal

set TOMCAT=%~1
if "%TOMCAT%"=="" set TOMCAT=%CATALINA_HOME%

if "%TOMCAT%"=="" (
  echo Tomcat introuvable. Passez son chemin en argument :
  echo    scripts\deploy-tomcat.bat C:\java-dev-tools\apache-tomcat-9.0.112
  exit /b 1
)

set RACINE=%~dp0..

echo == 1/2  Construction des modules ==
call mvn -f "%RACINE%\pom.xml" clean install
if errorlevel 1 exit /b 1

echo == 2/2  Copie des .war vers %TOMCAT%\webapps ==
copy /Y "%RACINE%\ihm\target\ihm.war"                 "%TOMCAT%\webapps\"
copy /Y "%RACINE%\api\target\api.war"                 "%TOMCAT%\webapps\"
copy /Y "%RACINE%\webservices\target\webservices.war" "%TOMCAT%\webapps\"

echo.
echo Demarrez Tomcat puis ouvrez :
echo    http://localhost:8080/ihm/
echo    http://localhost:8080/api/
echo    http://localhost:8080/webservices/
endlocal
