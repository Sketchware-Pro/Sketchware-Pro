package com.besome.sketch.design

import a.a.a.jC
import a.a.a.wq
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

internal object UnsavedChangesSaver {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val saveMutex = Mutex()

    @JvmStatic
    fun execute(scId: String?) {
        if (scId == null) return
        val ecInstance = jC.a(scId) ?: return
        val baseDir = wq.a(ecInstance.a)
        val viewBuffer = StringBuffer()
        val logicBuffer = StringBuffer()
        // Snapshot eC's unsynchronized HashMaps on the calling (UI) thread before doing I/O.
        synchronized(ecInstance) {
            ecInstance.b(viewBuffer)
            ecInstance.a(logicBuffer)
        }
        val viewData = viewBuffer.toString()
        val logicData = logicBuffer.toString()
        val fileHelper = ecInstance.b

        scope.launch {
            saveMutex.withLock {
                try {
                    fileHelper.a(baseDir + File.separator + "view", fileHelper.d(viewData))
                    fileHelper.a(baseDir + File.separator + "logic", fileHelper.d(logicData))
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }
}
