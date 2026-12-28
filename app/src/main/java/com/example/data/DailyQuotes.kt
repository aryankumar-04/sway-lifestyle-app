package com.example.data

import kotlin.random.Random

data class SwayQuote(
    val text: String,
    val author: String,
)

data class QuoteDeckState(
    val remainingIndices: List<Int> = emptyList(),
    val currentIndex: Int = -1,
    val lastShownDayMillis: Long = 0L,
) {
    fun currentQuote(): SwayQuote =
        DailyQuotes.all[currentIndex.coerceIn(0, DailyQuotes.all.lastIndex)]
}

/**
 * Exact 50 offline quotes specified for Sway Create tab.
 * Deck shuffles without repeating until all 50 quotes have been shown.
 */
object DailyQuotes {

    val all: List<SwayQuote> = listOf(
        // 1-18 attributed
        SwayQuote("Chance favours only the prepared mind.", "Louis Pasteur"),
        SwayQuote("If I have seen further, it is by standing on the shoulders of giants.", "Isaac Newton"),
        SwayQuote("Nothing is too wonderful to be true, if it be consistent with the laws of nature.", "Michael Faraday"),
        SwayQuote("A man who dares to waste one hour of time has not discovered the value of life.", "Charles Darwin"),
        SwayQuote("Well done is better than well said.", "Benjamin Franklin"),
        SwayQuote("Genius is one per cent inspiration and ninety-nine per cent perspiration.", "Thomas Edison"),
        SwayQuote("The great end of life is not knowledge but action.", "Thomas H. Huxley"),
        SwayQuote("The Analytical Engine weaves algebraical patterns just as the Jacquard loom weaves flowers and leaves.", "Ada Lovelace"),
        SwayQuote("Concentrate all your thoughts upon the work at hand. The sun's rays do not burn until brought to a focus.", "Alexander Graham Bell"),
        SwayQuote("We are what we repeatedly do. Excellence, then, is not an act, but a habit.", "Will Durant"),
        SwayQuote("Great works are performed, not by strength, but perseverance.", "Samuel Johnson"),
        SwayQuote("Nothing great was ever achieved without enthusiasm.", "Ralph Waldo Emerson"),
        SwayQuote("A journey of a thousand miles begins with a single step.", "Lao Tzu"),
        SwayQuote("Waste no more time arguing what a good person should be. Be one.", "Marcus Aurelius"),
        SwayQuote("First say to yourself what you would be; then do what you have to do.", "Epictetus"),
        SwayQuote("Arise, awake, and stop not till the goal is reached.", "Swami Vivekananda"),
        SwayQuote("Knowledge is power.", "Francis Bacon"),
        SwayQuote("Little strokes fell great oaks.", "Benjamin Franklin"),
        // 19-50 author "Sway"
        SwayQuote("Start small, but start today.", "Sway"),
        SwayQuote("Progress counts even when it is quiet.", "Sway"),
        SwayQuote("You do not need a perfect day to make a good one.", "Sway"),
        SwayQuote("One finished task beats ten planned ones.", "Sway"),
        SwayQuote("Show up, even for five minutes.", "Sway"),
        SwayQuote("Your future self is built in ordinary hours.", "Sway"),
        SwayQuote("Slow is still forward.", "Sway"),
        SwayQuote("Restarting is also a skill.", "Sway"),
        SwayQuote("Make the first step too small to refuse.", "Sway"),
        SwayQuote("Done today is lighter than done someday.", "Sway"),
        SwayQuote("Read one page. The next one gets easier.", "Sway"),
        SwayQuote("Confusion is often the start of learning.", "Sway"),
        SwayQuote("Put the phone down and give one thing your full mind.", "Sway"),
        SwayQuote("Ask the question. That is how gaps close.", "Sway"),
        SwayQuote("Practice turns \"hard\" into \"familiar\".", "Sway"),
        SwayQuote("Study to understand, then to remember.", "Sway"),
        SwayQuote("A short focused session is worth having.", "Sway"),
        SwayQuote("Mistakes are notes for your next attempt.", "Sway"),
        SwayQuote("It is okay to have a slow day.", "Sway"),
        SwayQuote("You are more than your to-do list.", "Sway"),
        SwayQuote("Rest is part of the work.", "Sway"),
        SwayQuote("Be as kind to yourself as you would be to a friend.", "Sway"),
        SwayQuote("Feeling stuck does not mean you are failing.", "Sway"),
        SwayQuote("Breathe first. Then choose one thing.", "Sway"),
        SwayQuote("You can ask for help and still be strong.", "Sway"),
        SwayQuote("Not everything has to be solved tonight.", "Sway"),
        SwayQuote("Some days, getting through is enough.", "Sway"),
        SwayQuote("Talk to someone you trust. You need not carry it alone.", "Sway"),
        SwayQuote("Move a little. Your mind will thank you.", "Sway"),
        SwayQuote("Drink some water and stretch your shoulders.", "Sway"),
        SwayQuote("Sleep is a good study partner.", "Sway"),
        SwayQuote("Strength grows one honest effort at a time.", "Sway"),
    )

    fun drawNext(
        state: QuoteDeckState,
        todayStartMillis: Long,
        random: Random = Random.Default,
    ): QuoteDeckState {
        val validIndices = all.indices.toSet()
        var pool = state.remainingIndices
            .filter { it in validIndices }
            .distinct()
            .toMutableList()

        if (pool.isEmpty()) {
            pool = all.indices.toMutableList()
            // Avoid immediately repeating the previous quote right after reshuffling.
            if (pool.size > 1 && state.currentIndex in pool) {
                val filtered = pool.filter { it != state.currentIndex }
                val pick = filtered[random.nextInt(filtered.size)]
                pool.remove(pick)
                return QuoteDeckState(
                    remainingIndices = pool,
                    currentIndex = pick,
                    lastShownDayMillis = todayStartMillis,
                )
            }
        }

        val chosenIdx = random.nextInt(pool.size)
        val quoteIdx = pool.removeAt(chosenIdx)
        return QuoteDeckState(
            remainingIndices = pool,
            currentIndex = quoteIdx,
            lastShownDayMillis = todayStartMillis,
        )
    }

    fun encodeIndices(indices: List<Int>): String =
        indices.joinToString(",")

    fun decodeIndices(raw: String?): List<Int> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(',')
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in all.indices }
            .distinct()
    }
}
