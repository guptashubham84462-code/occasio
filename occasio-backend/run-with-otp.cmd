@echo off
setlocal
cd /d "%~dp0"
rem Enable only requested verification and recovery mail for this process.
call mvnw.cmd -B -ntp spring-boot:run "-Dspring-boot.run.arguments=--app.email.otp-enabled=true --spring.mail.test-connection=true --server.address=127.0.0.1"
exit /b %errorlevel%
