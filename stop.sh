#!/bin/bash
PID=$(lsof -ti:8080 2>/dev/null)
if [ -n "$PID" ]; then
    kill $PID 2>/dev/null
    echo "Stopped (PID: $PID)"
else
    echo "No process on port 8080"
fi
