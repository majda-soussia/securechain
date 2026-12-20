@echo off
REM Lance le backend SecureChain sur le reseau local (port 8000)
cd /d %~dp0
call venv\Scripts\activate
uvicorn app.main:app --host 0.0.0.0 --port 8000
