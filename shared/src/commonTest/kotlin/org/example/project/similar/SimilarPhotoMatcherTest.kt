package org.example.project.similar

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SimilarPhotoMatcherTest {

    @Test
    fun identicalHashesHaveZeroDistance() {
        val hash = PerceptualHash(0b1011_0101_1010_0101L)

        assertEquals(0, hash.hammingDistance(hash))
        assertEquals(1f, hash.similarity(hash))
    }

    @Test
    fun hammingDistanceCountsDifferentBits() {
        val first = PerceptualHash(0b1111L)
        val second = PerceptualHash(0b0000L)

        assertEquals(4, first.hammingDistance(second))
        assertEquals(1f - 4f / 64f, first.similarity(second))
    }

    @Test
    fun averageHashMarksPixelsAboveMean() {
        // 32 пикселя по 10 и 32 по 200: средняя = 105.
        val gray = IntArray(64) { index -> if (index < 32) 10 else 200 }
        val hash = PerceptualHashCalculator.averageHash(gray)

        // Младшие 32 бита (первые пиксели) — 0, старшие 32 — 1.
        assertEquals(0xFFFFFFFF00000000uL.toLong(), hash.bits)
    }

    @Test
    fun differenceHashComparesNeighbours() {
        // Каждая строка: 0, 255, 0, 255... Пары (1,2), (3,4)... дают
        // «левый ярче правого», пары (0,1), (2,3)... — наоборот.
        // Итого единичные биты стоят на нечётных позициях: 0xAAAA...
        val width = PerceptualHashCalculator.DIFFERENCE_HASH_WIDTH
        val height = PerceptualHashCalculator.DIFFERENCE_HASH_HEIGHT
        val gray = IntArray(width * height) { index ->
            if (index % width % 2 == 0) 0 else 255
        }

        assertEquals(
            0xAAAA_AAAA_AAAA_AAAAuL.toLong(),
            PerceptualHashCalculator.differenceHash(gray).bits
        )
    }

    @Test
    fun identicalSignaturesAreFullySimilar() {
        val signature = signature(
            averageBits = 0xFFFF_0000_FFFF_0000uL.toLong(),
            differenceBits = 0x0F0F_0F0F_0F0F_0F0FuL.toLong(),
            color = List<Float>(64) { 1f / 64f }
        )

        val match = SimilarPhotoMatcher.compare(1, 2, signature, signature)

        assertEquals(1f, match.overallSimilarity, 0.0001f)
        assertTrue(match.isSimilar)
        assertEquals(100, match.percent)
    }

    @Test
    fun differentSignaturesAreNotSimilar() {
        val first = signature(
            averageBits = 0xFFFF_FFFF_FFFF_FFFFuL.toLong(),
            differenceBits = 0xFFFF_FFFF_FFFF_FFFFuL.toLong(),
            color = List(64) { if (it == 0) 1f else 0f }
        )
        val second = signature(
            averageBits = 0L,
            differenceBits = 0L,
            color = List(64) { if (it == 63) 1f else 0f }
        )

        val match = SimilarPhotoMatcher.compare(1, 2, first, second)

        assertEquals(0f, match.overallSimilarity)
        assertFalse(match.isSimilar)
    }

    private fun signature(
        averageBits: Long,
        differenceBits: Long,
        color: List<Float>
    ) = ImageSignature(
        averageHash = PerceptualHash(averageBits),
        differenceHash = PerceptualHash(differenceBits),
        colorHistogram = color
    )
}
