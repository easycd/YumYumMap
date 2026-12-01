package com.easycd.nyamnyam.core.data.device

import com.easycd.nyamnyam.domain.port.TimeProvider
import java.time.Instant
import javax.inject.Inject

class SystemTime
    @Inject
    constructor() : TimeProvider {
        override fun now(): Instant = Instant.now()
    }
