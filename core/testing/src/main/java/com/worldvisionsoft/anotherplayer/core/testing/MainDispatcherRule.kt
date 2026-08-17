package com.worldvisionsoft.anotherplayer.core.testing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Replaces the main dispatcher for tests of components that use `viewModelScope`, which is
 * hard-wired to it. [StandardTestDispatcher] is the default rather than an unconfined one so
 * that coroutine ordering has to be advanced explicitly and tests cannot pass by accident of
 * eager execution.
 */
class MainDispatcherRule(
    val testDispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(testDispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
