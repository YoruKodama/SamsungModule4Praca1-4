import kotlinx.coroutines.*
import java.io.File
import java.security.MessageDigest

suspend fun sha256(file: File): String = withContext(Dispatchers.IO) {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(8192)
        var bytesRead: Int
        while (input.read(buffer).also { bytesRead = it } != -1) {
            digest.update(buffer, 0, bytesRead)
        }
    }
    digest.digest().joinToString("") { "%02x".format(it) }
}

fun main() = runBlocking {
    val searchDir = File(System.getProperty("user.home"))
    println("Ищем файлы Json: ${searchDir.absolutePath}\n")

    val jsonFiles = withContext(Dispatchers.IO) {
        searchDir.walk()
            .filter { it.isFile && it.extension.equals("json", ignoreCase = true) }
            .take(50)
            .toList()
    }

    if (jsonFiles.isEmpty()) {
        println("Json не найдено.")
        return@runBlocking
    }

    println("Найдено ${jsonFiles.size} JSON файлов. Считаем хеши\n")

    val result = withTimeoutOrNull(10_000L) {
        coroutineScope {
            val deferreds = jsonFiles.map { file ->
                async {
                    val hash = sha256(file)
                    println("  Hashed: ${file.name} -> ${hash.take(16)}...")
                    file to hash
                }
            }
            deferreds.awaitAll()
        }
    }

    if (result == null) {
        println("\nПоиск прерван по таймауту")
        return@runBlocking
    }

    val byHash = result.groupBy({ it.second }, { it.first })
    val duplicates = byHash.filter { it.value.size > 1 }


    println("Всего файлов хешировано: ${result.size}")

    if (duplicates.isEmpty()) {
        println("Дупликаты не найдены.")
    } else {
        println("Дупликаты: ${duplicates.size}\n")
        duplicates.forEach { (hash, files) ->
            println("Hash: ${hash.take(16)}...")
            files.forEach { println("  ${it.absolutePath}") }
            println()
        }
    }
}
