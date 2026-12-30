@echo off
rem Hides the commands themselves so only our messages appear in the window.
rem Lets variables change inside blocks needed for the JAVA_HOME code below .
setlocal EnableDelayedExpansion
rem Sets the window title.
title Pharmacy FEFO - Servlets + JDBC
rem Moves into the folder where start.bat lives, so relative paths work wherever you start it.
cd /d "%~dp0"

rem ---------------------------------------------------------------
rem  Pharmacy FEFO launcher
rem  1. checks Java   2. downloads Tomcat + MySQL driver (first run)
rem  3. compiles the servlets   4. deploys   5. starts Tomcat
rem  Before the first run: put your MySQL password in db.properties
rem ---------------------------------------------------------------

rem Sets the Tomcat version to use.
set "TOMCAT_VER=10.1.34"
rem Sets the folder where Tomcat will be unpacked inside `tools` .
set "TOMCAT_DIR=%~dp0tools\apache-tomcat-%TOMCAT_VER%"
rem Sets the path of the MySQL JDBC driver file inside `lib` .
set "MYSQL_JAR=%~dp0lib\mysql-connector-j-8.4.0.jar"
rem Sets the folder where the web app is assembled `build\ROOT` .
set "APP=%~dp0build\ROOT"

rem ---- 1. Java (needs the JDK, not just the JRE) ----
rem Looks for the `javac` compiler; output is hidden.
where javac >nul 2>nul
rem If javac was not found...
if errorlevel 1 (
  rem ...print an error asking to install JDK 17 or newer...
  echo [ERROR] javac not found. Install JDK 17 or newer and add it to PATH:
  rem ...with the download website.
  echo         https://adoptium.net
  rem Wait for a key press, then stop the script.
  pause & exit /b 1
)
rem If JAVA_HOME is not set...
if not defined JAVA_HOME (
  rem ...find the path of javac and store it in JAVAC.
  for /f "delims=" %%i in ('where javac') do set "JAVAC=%%i"
  rem ...and derive JAVA_HOME from it the folder above `bin` .
  for %%i in ("!JAVAC!") do set "JAVA_HOME=%%~dpi.."
)
rem Prints which Java is being used.
echo Using JAVA_HOME=%JAVA_HOME%

rem ---- 2. Download Tomcat and the MySQL driver once ----
rem If Tomcat is not already unpacked...
if not exist "%TOMCAT_DIR%\bin\catalina.bat" (
  rem ...print a download message.
  echo Downloading Tomcat %TOMCAT_VER% ...
  rem ...create the `tools` folder if needed.
  if not exist tools mkdir tools
  rem Uses PowerShell to download the Tomcat zip, unzip it into `tools`, and delete the zip.
  powershell -NoProfile -Command "[Net.ServicePointManager]::SecurityProtocol='Tls12'; $ProgressPreference='SilentlyContinue'; Invoke-WebRequest 'https://archive.apache.org/dist/tomcat/tomcat-10/v%TOMCAT_VER%/bin/apache-tomcat-%TOMCAT_VER%.zip' -OutFile 'tools\tomcat.zip'; Expand-Archive 'tools\tomcat.zip' -DestinationPath 'tools' -Force; Remove-Item 'tools\tomcat.zip'"
  rem Checks again that Tomcat now exists...
  if not exist "%TOMCAT_DIR%\bin\catalina.bat" (
    rem ...if not, print an error about the download.
    echo [ERROR] Tomcat download failed. Check your internet connection.
    rem Wait for a key press and stop.
    pause & exit /b 1
  )
)
rem If the MySQL driver jar is missing...
if not exist "%MYSQL_JAR%" (
  rem ...print a download message.
  echo Downloading MySQL JDBC driver ...
  rem ...create the `lib` folder if needed.
  if not exist lib mkdir lib
  rem Uses PowerShell to download the MySQL connector jar from Maven Central.
  powershell -NoProfile -Command "[Net.ServicePointManager]::SecurityProtocol='Tls12'; $ProgressPreference='SilentlyContinue'; Invoke-WebRequest 'https://repo1.maven.org/maven2/com/mysql/mysql-connector-j/8.4.0/mysql-connector-j-8.4.0.jar' -OutFile 'lib\mysql-connector-j-8.4.0.jar'"
  rem Checks again that the jar now exists...
  if not exist "%MYSQL_JAR%" (
    rem ...if not, print an error.
    echo [ERROR] MySQL driver download failed.
    rem Wait for a key press and stop.
    pause & exit /b 1
  )
)

rem ---- 3. Build the web app into build\ROOT ----
rem Prints 'Compiling servlets ...'.
echo Compiling servlets ...
rem Deletes the previous build folder so old files never stay behind.
if exist build rmdir /s /q build
rem Creates the folders `WEB-INF\classes` and `WEB-INF\lib` that Tomcat expects.
mkdir "%APP%\WEB-INF\classes" "%APP%\WEB-INF\lib"
rem Copies the whole front end index.html, css, js into the build folder.
xcopy /e /i /q /y "src\main\webapp\*" "%APP%\" >nul
rem Compiles all Java files, using Tomcat's servlet-api.jar, and puts the .class files in WEB-
rem INF\classes.
javac -encoding UTF-8 -cp "%TOMCAT_DIR%\lib\servlet-api.jar" -d "%APP%\WEB-INF\classes" src\main\java\pharmacy\*.java
rem If the compiler reported errors...
if errorlevel 1 (
  rem ...print an error message...
  echo [ERROR] Compilation failed. Fix the errors above.
  rem ...wait for a key press and stop.
  pause & exit /b 1
)
rem Copies db.properties next to the classes so Db.java can read it.
copy /y db.properties "%APP%\WEB-INF\classes\" >nul
rem Copies schema.sql next to the classes so Setup.java can read it.
copy /y database\schema.sql "%APP%\WEB-INF\classes\" >nul
rem Copies the MySQL driver into WEB-INF\lib so Tomcat can load it.
copy /y "%MYSQL_JAR%" "%APP%\WEB-INF\lib\" >nul

rem ---- 4. Deploy as the root application ----
rem Deletes Tomcat's old ROOT app, if any.
if exist "%TOMCAT_DIR%\webapps\ROOT" rmdir /s /q "%TOMCAT_DIR%\webapps\ROOT"
rem Copies our build into Tomcat's webapps\ROOT, so the site opens at `http://localhost:8080/`.
xcopy /e /i /q /y "%APP%" "%TOMCAT_DIR%\webapps\ROOT\" >nul

rem ---- 5. Start Tomcat and open the browser ----
rem Tells Tomcat's scripts where Tomcat is installed.
set "CATALINA_HOME=%TOMCAT_DIR%"
rem Prints an empty line.
echo.
rem Prints the address and how to stop the server.
echo  Starting on http://localhost:8080   (press Ctrl+C to stop)
rem Reminds you that MySQL must be running.
echo  MySQL must be running. Database is created automatically.
rem Prints an empty line.
echo.
rem Starts a background task that waits 6 seconds and then opens the browser at
rem http://localhost:8080.
start "" /b cmd /c "timeout /t 6 >nul & start http://localhost:8080"
rem Starts Tomcat in this window `run` keeps it in the foreground and shows the logs .
call "%TOMCAT_DIR%\bin\catalina.bat" run
rem Keeps the window open after Tomcat stops so you can read messages.
pause
