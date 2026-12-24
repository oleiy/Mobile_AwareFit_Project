package pl.hedrzak.awarefit

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner

private const val TEST_DATABASE = "test-ekrany.db"

/** Aplikacja pod testami: ta sama, ale na własnym, pustym pliku bazy. */
class TestAwareFitApp : AwareFitApp() {
    override val databaseName: String = TEST_DATABASE

    override fun onCreate() {
        deleteDatabase(TEST_DATABASE)
        super.onCreate()
    }
}

class AwareFitTestRunner : AndroidJUnitRunner() {
    override fun newApplication(cl: ClassLoader, className: String, context: Context): Application =
        super.newApplication(cl, TestAwareFitApp::class.java.name, context)
}
