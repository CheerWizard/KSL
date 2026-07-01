./gradlew :core:publishToMavenLocal
./gradlew :runtime:publishToMavenLocal
./gradlew :compiler-plugin:publishToMavenLocal
./gradlew :gradle-plugin:publishToMavenLocal
cd ../sample && ./gradlew compileKotlin