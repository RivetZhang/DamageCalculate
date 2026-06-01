#!/bin/bash
cd "$(dirname "$0")"
echo "Starting Damage Assessment Server..."
mvn spring-boot:run -Dspring-boot.run.profiles=h2 -DskipTests -Dmaven.test.skip=true
