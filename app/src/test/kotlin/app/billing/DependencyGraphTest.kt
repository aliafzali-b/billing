package app.billing

import android.content.Context
import org.junit.Test
import org.koin.test.verify.verify

class DependencyGraphTest {
    @Test
    fun everyDependencyIsProvided() {
        appModule.verify(extraTypes = listOf(Context::class, Long::class))
    }
}
