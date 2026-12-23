package localhost.company.myapplication.presentation.utils

import java.time.Duration

/** Distance between the marks on a visit's tape. Every [marksPerMajor]th mark is a long one. */
data class RulerScale(val markEvery: Duration, val marksPerMajor: Int) {
    companion object {
        private const val MAX_MARKS = 40

        private val scales = listOf(
            RulerScale(Duration.ofMinutes(1), marksPerMajor = 5),
            RulerScale(Duration.ofMinutes(5), marksPerMajor = 3),
            RulerScale(Duration.ofMinutes(15), marksPerMajor = 4),
            RulerScale(Duration.ofHours(1), marksPerMajor = 6),
        )

        /** The finest scale that keeps marks apart, or null if [span] is too long for any. */
        fun forSpan(span: Duration): RulerScale? =
            scales.firstOrNull { span <= it.markEvery.multipliedBy(MAX_MARKS.toLong()) }
    }
}
