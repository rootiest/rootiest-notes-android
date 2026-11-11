# Justfile for Rootiest Notes (the rootiest flavor; add Upstream to a task name for Moe Memos as upstream ships it)
# https://github.com/casey/just

# List available commands
default:
    @just --list

# Build the project
build:
    ./gradlew build

# Build without running lint checks
build-no-lint:
    ./gradlew build -x lint

# Run the app on a connected device or emulator
dev:
    ./gradlew installRootiestDebug

# Run lint checks
lint:
    ./gradlew lint

# Clean the project
clean:
    ./gradlew clean

# Run tests
test:
    ./gradlew test

# Build and run the app
run: build-no-lint dev
    @echo "App built and installed"

# Create a release build
release:
    ./gradlew assembleRootiestRelease

# Generate APK
apk:
    ./gradlew assembleRootiestDebug
    @echo "APK generated at app/build/outputs/apk/rootiest/debug/app-rootiest-debug.apk"
