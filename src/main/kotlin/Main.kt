import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.util.InternalAPI
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.time.LocalDateTime

@OptIn(InternalAPI::class)
fun main() = runBlocking {
    // CHANGE ME
    val baseUrl = System.getenv("BROKER_REPORTING_API_BASE_URL")
    val authToken = System.getenv("AUTH_TOKEN")
    val baseUrl = System.getenv("API_BASE_URL")
    val startPage = System.getenv("START_PAGE")?.toIntOrNull() ?: 1
    val endPage = System.getenv("END_PAGE")?.toIntOrNull() ?: 31
    val parallelism = System.getenv("PARALLELISM")?.toIntOrNull() ?: 10

    if (authToken == null) {
        println("Error: AUTH_TOKEN environment variable is not set.")
        return@runBlocking
    }

    val client = HttpClient(CIO) {
        engine {
            requestTimeout = 0 // 0 to disable, or a millisecond value to fit your needs
        }
    }

    val semaphore = Semaphore(parallelism)

    println("Starting parallel requests to $baseUrl with parallelism of $parallelism.")
    println("Will process pages from $startPage to $endPage.")
    val start = System.currentTimeMillis()
    coroutineScope {
//        val responseTimes = (0..30).flatMap {
//            println(it)
        val responseTimes =  (startPage..endPage).map { page ->
                async {
                    semaphore.withPermit {
                        // CHANGE ME
                        val url = "$baseUrl/api/v1/reporting/partners/clients?date=2025-06-04&page=$page&size=1000"
//                    val url = "https://google.com"

                        println("${LocalDateTime.now()}: Call for page - $page")

                        // Measure actual total time
                        val requestStart = System.currentTimeMillis()
                        val response: HttpResponse = client.get(url) {
                            header("Authorization", authToken)
                        }
                        val requestEnd = System.currentTimeMillis()
                        val actualResponseTime = requestEnd - requestStart

                        // Keep the original Ktor timing for comparison
                        val ktorResponseTime = response.responseTime.timestamp - response.requestTime.timestamp

                        println(
                            "${LocalDateTime.now()}: Request for page $page -> Status: ${response.status} - " +
                                    "actual time: ${actualResponseTime}ms, ktor time: ${ktorResponseTime}ms, size: ${response.content.availableForRead}"
                        )
                        // Optionally, you can do something with the response body
                        // val responseBody = response.bodyAsText()
                        // println("Response body: $responseBody")
                        return@async actualResponseTime to ktorResponseTime
                    }
                }
//            }
            }.awaitAll()

            println("Total time: ${(System.currentTimeMillis() - start) / 1000}s")
            val actualTimes = responseTimes.map { it.first }
            val ktorTimesTimes = responseTimes.map { it.second }

            println("Actual max time: ${actualTimes.max()}ms")
            println("Actual min time: ${actualTimes.min()}ms")
            println("Actual avg time: ${actualTimes.average()}ms")

            println("Ktor max time: ${ktorTimesTimes.max()}ms")
            println("Ktor min time: ${ktorTimesTimes.min()}ms")
            println("Ktor avg time: ${ktorTimesTimes.average()}ms")
        }

    client.close()
    println("Finished.")
}