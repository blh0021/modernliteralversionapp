package com.benharrington.modernliteralversion

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform