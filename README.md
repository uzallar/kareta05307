# Kareta 05-307

## Требования для сборки

- JDK 21 (рекомендуется Temurin 21). Gradle 8.14.x официально поддерживает до Java 24, поэтому запуск на Java 25 может падать ещё на этапе обработки Kotlin DSL.
- `org.gradle.configuration-cache` по умолчанию выключен, т.к. в некоторых комбинациях Gradle/Kotlin/IDE импорт может падать с ошибками загрузки классов из Kotlin Gradle plugin.

Коротко о том, зачем нужен каждый важный файл проекта.

## Корневые файлы

- [build.gradle.kts](build.gradle.kts) - общий Gradle-файл для всего проекта.
- [settings.gradle.kts](settings.gradle.kts) - подключает модули проекта.
- [gradle.properties](gradle.properties) - общие настройки Gradle и Kotlin.
- [gradle/libs.versions.toml](gradle/libs.versions.toml) - версии зависимостей и плагинов.
- [gradle/wrapper/gradle-wrapper.properties](gradle/wrapper/gradle-wrapper.properties) - версия Gradle Wrapper.
- [gradlew](gradlew) и [gradlew.bat](gradlew.bat) - запуск Gradle в разных ОС.

## `communicator`

- [communicator/build.gradle.kts](communicator/build.gradle.kts) - сборка модуля с сетевым транспортом.
- [communicator/src/jvmMain/kotlin/ru/gr05307/net/Constants.kt](communicator/src/jvmMain/kotlin/ru/gr05307/net/Constants.kt) - типы сообщений протокола.
- [communicator/src/jvmMain/kotlin/ru/gr05307/net/ActionCompletionHandler.kt](communicator/src/jvmMain/kotlin/ru/gr05307/net/ActionCompletionHandler.kt) - мост между async API Java NIO и корутинами.
- [communicator/src/jvmMain/kotlin/ru/gr05307/net/Communicator.kt](communicator/src/jvmMain/kotlin/ru/gr05307/net/Communicator.kt) - синхронный вариант сетевого обмена.
- [communicator/src/jvmMain/kotlin/ru/gr05307/net/AsyncCommunicator.kt](communicator/src/jvmMain/kotlin/ru/gr05307/net/AsyncCommunicator.kt) - асинхронный вариант сетевого обмена.

## `server`

- [server/build.gradle.kts](server/build.gradle.kts) - сборка серверного модуля.
- [server/src/jvmMain/kotlin/ru.gr05307/Main.kt](server/src/jvmMain/kotlin/ru.gr05307/Main.kt) - точка входа асинхронного сервера.
- [server/src/jvmMain/kotlin/ru.gr05307/MainViewModel.kt](server/src/jvmMain/kotlin/ru.gr05307/MainViewModel.kt) - старый запуск сервера в синхронной версии.
- [server/src/jvmMain/kotlin/ru.gr05307/net/Server.kt](server/src/jvmMain/kotlin/ru.gr05307/net/Server.kt) - синхронный сервер.
- [server/src/jvmMain/kotlin/ru.gr05307/net/ConnectedClient.kt](server/src/jvmMain/kotlin/ru.gr05307/net/ConnectedClient.kt) - синхронная обработка одного клиента.
- [server/src/jvmMain/kotlin/ru.gr05307/net/AsyncServer.kt](server/src/jvmMain/kotlin/ru.gr05307/net/AsyncServer.kt) - асинхронный приём подключений.
- [server/src/jvmMain/kotlin/ru.gr05307/net/AsyncConnectedClient.kt](server/src/jvmMain/kotlin/ru.gr05307/net/AsyncConnectedClient.kt) - асинхронная логика клиента: имена, список пользователей, личные и общие сообщения.

## `composeApp`

- [composeApp/build.gradle.kts](composeApp/build.gradle.kts) - сборка десктопного Compose-приложения.
- [composeApp/src/jvmMain/kotlin/ru/gr05307/kareta05307/main.kt](composeApp/src/jvmMain/kotlin/ru/gr05307/kareta05307/main.kt) - запуск клиента и связывание UI с сетью.
- [composeApp/src/jvmMain/kotlin/ru/gr05307/kareta05307/App.kt](composeApp/src/jvmMain/kotlin/ru/gr05307/kareta05307/App.kt) - главный экран чата.
- [composeApp/src/jvmMain/kotlin/ru/gr05307/kareta05307/GraphicsUI.kt](composeApp/src/jvmMain/kotlin/ru/gr05307/kareta05307/GraphicsUI.kt) - состояние интерфейса и логика чата.
- [composeApp/src/jvmMain/kotlin/ru/gr05307/kareta05307/Message.kt](composeApp/src/jvmMain/kotlin/ru/gr05307/kareta05307/Message.kt) - модель одного сообщения.
- [composeApp/src/jvmMain/kotlin/ru/gr05307/kareta05307/ui/UI.kt](composeApp/src/jvmMain/kotlin/ru/gr05307/kareta05307/ui/UI.kt) - общий интерфейс для UI-слоя.
- [composeApp/src/jvmMain/kotlin/ru/gr05307/kareta05307/ui/ConsoleUI.kt](composeApp/src/jvmMain/kotlin/ru/gr05307/kareta05307/ui/ConsoleUI.kt) - консольная версия UI.
- [composeApp/src/jvmMain/kotlin/ru/gr05307/kareta05307/net/Client.kt](composeApp/src/jvmMain/kotlin/ru/gr05307/kareta05307/net/Client.kt) - синхронный клиент.
- [composeApp/src/jvmMain/kotlin/ru/gr05307/kareta05307/net/AsyncClient.kt](composeApp/src/jvmMain/kotlin/ru/gr05307/kareta05307/net/AsyncClient.kt) - асинхронный клиент.

## В двух словах

В проекте сохранены и синхронная, и асинхронная версии, но для выполнения ТЗ используется асинхронная цепочка: `AsyncServer` -> `AsyncConnectedClient` -> `AsyncClient` -> `GraphicsUI` -> `App`.
