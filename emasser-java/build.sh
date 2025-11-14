#!/bin/bash

# Build script for eMASSer Java CLI

echo "Building eMASSer Java CLI..."

# Check if Maven is installed
if ! command -v mvn &> /dev/null; then
    echo "ERROR: Maven is not installed or not in PATH"
    echo "Please install Maven from https://maven.apache.org/download.cgi"
    exit 1
fi

# Clean and build
echo "Cleaning previous builds..."
mvn clean

echo "Compiling and packaging..."
mvn package -DskipTests

if [ $? -eq 0 ]; then
    echo ""
    echo "Build successful!"
    echo "JAR file location: target/emasser-1.0.0.jar"
    echo ""
    echo "To run the application:"
    echo "  java -jar target/emasser-1.0.0.jar [command]"
    echo ""
    echo "To create a standalone executable, run: ./build-exe.sh"
else
    echo ""
    echo "Build failed! Check the errors above."
    exit 1
fi
