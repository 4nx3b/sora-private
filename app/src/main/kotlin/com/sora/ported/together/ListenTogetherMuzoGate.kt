package com.sora.ported.together

import com.sora.muzo.MuzoAccess
import com.sora.muzo.MuzoSession

fun listenTogetherAllowed(token: String?): Boolean = MuzoSession.accessFor(token) == MuzoAccess.SignedIn
