package com.blacksmith.quranlib.data.useCase

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class SharedSetupsTest {
    private val setups = SharedSetups<Int>()
    private val halfWay = QuranSetupState.Downloading("", 50)

    @Test
    fun aScreenThatIsLeftDoesNotStopTheSetup() = runBlocking {
        withTimeout(5_000) {
            var runs = 0
            val rest = CompletableDeferred<Unit>()
            val setup: suspend ((QuranSetupState) -> Unit) -> Unit = { publish ->
                runs++
                publish(halfWay)
                rest.await()
            }
            val first = setups.start(1, "", setup)
            val screen = launch { first.collect {} }
            first.first { it == halfWay }
            screen.cancel()

            val again = setups.start(1, "", setup)
            assertEquals(halfWay, again.value)
            rest.complete(Unit)
            again.first { it is QuranSetupState.Done }
            assertEquals(1, runs)
        }
    }

    @Test
    fun aFailedSetupStartsAgain() = runBlocking {
        withTimeout(5_000) {
            val failed = setups.start(1, "no message") { throw IOException() }
                .first { it is QuranSetupState.Error }
            assertEquals(QuranSetupState.Error("no message"), failed)
            setups.start(1, "") {}.first { it is QuranSetupState.Done }
            Unit
        }
    }

    @Test
    fun eachVersionHasItsOwnSetup() = runBlocking {
        withTimeout(5_000) {
            setups.start(1, "") { CompletableDeferred<Unit>().await() }
            setups.start(3, "") {}.first { it is QuranSetupState.Done }
            Unit
        }
    }
}
