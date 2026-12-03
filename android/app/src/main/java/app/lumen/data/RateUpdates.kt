package app.lumen.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

private const val DAILY = "rates-daily"
private const val NOW = "rates-now"

private val ONLINE = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

/** Fetches the rates of the ticked currencies from Google Finance and saves them. It reads and writes nothing but rates. */
class RatesWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): Result {
        val wanted = (loadEnabledCurrencies(applicationContext) ?: emptySet()) + loadCurrency(applicationContext)
        val fresh = refreshRates(wanted, loadRates(applicationContext), System.currentTimeMillis())
        return when {
            fresh != null -> {
                saveRates(applicationContext, fresh)
                Result.success()
            }
            runAttemptCount < 3 -> Result.retry()
            else -> Result.success() // the next daily run tries again
        }
    }
}

/** Once every 24 hours while the phone is online. A schedule that already exists is kept. */
fun scheduleDailyRates(context: Context) {
    val request = PeriodicWorkRequestBuilder<RatesWorker>(24, TimeUnit.HOURS).setConstraints(ONLINE).build()
    WorkManager.getInstance(context).enqueueUniquePeriodicWork(DAILY, ExistingPeriodicWorkPolicy.KEEP, request)
}

/** One update as soon as the phone is online: for a currency that has no rate yet. */
fun updateRatesNow(context: Context) {
    val request = OneTimeWorkRequestBuilder<RatesWorker>().setConstraints(ONLINE).build()
    WorkManager.getInstance(context).enqueueUniqueWork(NOW, ExistingWorkPolicy.REPLACE, request)
}
