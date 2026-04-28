@ECHO OFF
SETLOCAL

SET "BASE_DIR=%~dp0"
IF "%BASE_DIR:~-1%"=="\" SET "BASE_DIR=%BASE_DIR:~0,-1%"
SET "WRAPPER_DIR=%BASE_DIR%\.mvn\wrapper"
SET "DIST_URL=https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip"
SET "DIST_ZIP=%WRAPPER_DIR%\apache-maven-3.9.9-bin.zip"
SET "DIST_HOME=%WRAPPER_DIR%\apache-maven-3.9.9"
SET "MVN_CMD=%DIST_HOME%\bin\mvn.cmd"

IF NOT EXIST "%DIST_HOME%" (
  ECHO Downloading Maven 3.9.9...
  IF NOT EXIST "%WRAPPER_DIR%" MKDIR "%WRAPPER_DIR%"
  powershell -NoProfile -ExecutionPolicy Bypass -Command "Invoke-WebRequest -UseBasicParsing '%DIST_URL%' -OutFile '%DIST_ZIP%'"
  IF ERRORLEVEL 1 EXIT /B 1
  powershell -NoProfile -ExecutionPolicy Bypass -Command "Expand-Archive -Force '%DIST_ZIP%' '%WRAPPER_DIR%'"
  IF ERRORLEVEL 1 EXIT /B 1
)

IF "%JAVA_HOME%"=="" (
  ECHO JAVA_HOME is not set. Please install JDK 17 and set JAVA_HOME.
  EXIT /B 1
)

CALL "%MVN_CMD%" %*
ENDLOCAL

