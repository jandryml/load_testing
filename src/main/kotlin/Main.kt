import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking

fun main() = runBlocking {
    // CHANGE ME
    val baseUrl = System.getenv("BROKER_REPORTING_API_BASE_URL") ?: "http://localhost:8080"
    val authToken = System.getenv("AUTH_TOKEN") ?: "a"
    val delayMillis = System.getenv("DELAY_MS")?.toLongOrNull() ?: 1000L
    val startPage = System.getenv("START_PAGE")?.toIntOrNull() ?: 1
    val endPage = System.getenv("END_PAGE")?.toIntOrNull() ?: 10

    if (authToken == null) {
        println("Error: AUTH_TOKEN environment variable is not set.")
        return@runBlocking
    }

    val client = HttpClient(CIO)

    println("Starting requests to $baseUrl with a delay of $delayMillis ms between requests.")
    println("Will process pages from $startPage to $endPage.")

    for (page in startPage..endPage) {
        // CHANGE ME
        val url = "$baseUrl/api/v1/reporting/partners/clients?date=2025-06-01&page=$page&size=1000"

        println("Call for page $page")
        try {
            val response: HttpResponse = client.get(url) {
                header("Authorization", authToken)
            }
            println("Request for page $page -> Status: ${response.status} - time: ${response.responseTime.timestamp - response.requestTime.timestamp}ms")
            // Optionally, you can do something with the response body
            // val responseBody = response.bodyAsText()
            // println("Response body: $responseBody")
        } catch (e: Exception) {
            println("Error for page $page: ${e.message}")
        }

        delay(delayMillis)
    }

    client.close()
    println("Finished.")
}
