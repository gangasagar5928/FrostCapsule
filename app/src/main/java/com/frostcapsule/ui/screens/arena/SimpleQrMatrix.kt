package com.frostcapsule.ui.screens.arena

import java.security.MessageDigest

object SimpleQrMatrix {

    fun encode(payload: String, size: Int = 21): List<List<Boolean>> {
        val grid = Array(size) { BooleanArray(size) }

        fun drawFinder(rowOffset: Int, colOffset: Int) {
            for (r in 0..6) {
                for (c in 0..6) {
                    val isOuter = r == 0 || r == 6 || c == 0 || c == 6
                    val isCenter = r in 2..4 && c in 2..4
                    grid[rowOffset + r][colOffset + c] = isOuter || isCenter
                }
            }
        }

        drawFinder(0, 0)
        drawFinder(0, size - 7)
        drawFinder(size - 7, 0)

        val digest = MessageDigest.getInstance("SHA-256").digest(payload.toByteArray(Charsets.UTF_8))
        var bitIdx = 0
        for (r in 0 until size) {
            for (c in 0 until size) {
                val inTopLeft = r < 8 && c < 8
                val inTopRight = r < 8 && c >= size - 8
                val inBottomLeft = r >= size - 8 && c < 8
                if (inTopLeft || inTopRight || inBottomLeft) continue

                val byte = digest[(bitIdx / 8) % digest.size].toInt() and 0xFF
                val bit = ((byte shr (bitIdx % 8)) and 1) == 1
                grid[r][c] = bit
                bitIdx++
            }
        }

        return grid.map { row -> row.toList() }
    }
}
