
package com.example.samsungpraca4module
import kotlinx.coroutines.*
import kotlin.system.measureTimeMillis
suspend fun fetchUsers(): List<String> {
    delay(1800)
    if ((1..5).random() == 1) throw RuntimeException("Users service unavailable")
    return listOf("Alice", "Bob", "Ivan", "Olga", "Maria", "Dmitry")
}

suspend fun fetchSales(): Map<String, Int> {
    delay(1200)
    if ((1..5).random() == 1) throw RuntimeException("Sales service unavailable")
    return mapOf("Coffee" to 42, "Tea" to 19, "Juice" to 7, "Water" to 31)
}

suspend fun fetchWeather(): List<String> {
    delay(2500)
    if ((1..5).random() == 1) throw RuntimeException("Weather service unavailable")
    return listOf(
        "Moscow: -18°C",
        "New York: -5°C",
        "Tokyo: +11°C"
    )
}

fun main() = runBlocking {
    println("Starting parallel data fetch...\n")

    val elapsed = measureTimeMillis {
        coroutineScope {
            val usersDeferred: Deferred<Result<List<String>>> = async {
                runCatching { fetchUsers() }
            }
            val salesDeferred: Deferred<Result<Map<String, Int>>> = async {
                runCatching { fetchSales() }
            }
            val weatherDeferred: Deferred<Result<List<String>>> = async {
                runCatching { fetchWeather() }
            }

            val usersResult = usersDeferred.await()
            val salesResult = salesDeferred.await()
            val weatherResult = weatherDeferred.await()

            usersResult.fold(
                onSuccess = { users ->
                    println("Users (${users.size}): ${users.joinToString()}")
                },
                onFailure = { println("Users: ERROR - ${it.message}") }
            )

            salesResult.fold(
                onSuccess = { sales ->
                    println("Sales: ${sales.entries.joinToString { "${it.key}=${it.value}" }}")
                },
                onFailure = { println("Sales: ERROR - ${it.message}") }
            )

            weatherResult.fold(
                onSuccess = { weather ->
                    println("Weather:")
                    weather.forEach { println("  $it") }
                },
                onFailure = { println("Weather: ERROR - ${it.message}") }
            )
        }
    }

    println("\nExecution time: ${elapsed / 1000.0} seconds")
    println("(Sequential would take ~5.5 seconds)")
}