package app.billing

import android.content.Context
import androidx.work.WorkerParameters
import org.junit.Test
import org.koin.test.verify.verify

class DependencyGraphTest {
    @Test
    fun everyDependencyIsProvided() {
        appModule.verify(
            extraTypes = listOf(Context::class, WorkerParameters::class, Long::class, String::class),
        )
    }
}
