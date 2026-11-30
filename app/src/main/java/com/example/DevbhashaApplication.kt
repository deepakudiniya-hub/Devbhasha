package com.example

import androidx.annotation.Keep

/**
 * Backwards-compatible Application alias delegating Firebase and App Check
 * initialization to [DevbhashaApp].
 */
@Keep
class DevbhashaApplication : DevbhashaApp()
