#!/usr/bin/env bash
# Builds the installation packages of the current operating system into dist/.
#   Windows: a portable ZIP with the app and its Java runtime
#   macOS:   a DMG and a ZIP of the app bundle (Apple Silicon or Intel, as the build machine)
#   Linux:   a DEB package and a tar.gz with the app and its Java runtime
set -euo pipefail
cd "$(dirname "$0")/.."
version=$(grep -E '^version = ' build.gradle.kts | sed -E 's/version = "(.*)"/\1/')
arch=$(uname -m)
case "$arch" in x86_64 | amd64) arch=x64 ;; arm64 | aarch64) arch=arm64 ;; esac
app=build/compose/binaries/main/app
rm -rf dist && mkdir -p dist

case "$(uname -s)" in
  MINGW* | MSYS* | CYGWIN*)
    ./gradlew createDistributable --console=plain
    (cd "$app" && powershell -NoProfile -Command "Compress-Archive -Path ExpenseCalculator -DestinationPath ExpenseCalculator.zip -Force")
    mv "$app/ExpenseCalculator.zip" "dist/ExpenseCalculator-$version-windows-$arch.zip"
    ;;
  Darwin)
    ./gradlew createDistributable packageDmg --console=plain
    ditto -c -k --keepParent "$app/ExpenseCalculator.app" "dist/ExpenseCalculator-$version-macos-$arch.zip"
    mv build/compose/binaries/main/dmg/*.dmg "dist/ExpenseCalculator-$version-macos-$arch.dmg"
    ;;
  Linux)
    ./gradlew createDistributable packageDeb --console=plain
    tar -C "$app" -czf "dist/ExpenseCalculator-$version-linux-$arch.tar.gz" ExpenseCalculator
    mv build/compose/binaries/main/deb/*.deb "dist/expense-calculator_${version}_linux-$arch.deb"
    ;;
  *)
    echo "Unsupported operating system: $(uname -s)" >&2
    exit 1
    ;;
esac
ls -la dist
