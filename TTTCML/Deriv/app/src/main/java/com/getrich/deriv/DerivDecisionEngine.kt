package com.getrich.deriv

import kotlin.math.max
import kotlin.math.min

enum class DerivContract(val apiCode: String, val family: Family) {
    DIGIT_EVEN("DIGITEVEN", Family.DIGITS), DIGIT_ODD("DIGITODD", Family.DIGITS),
    DIGIT_OVER("DIGITOVER", Family.DIGITS), DIGIT_UNDER("DIGITUNDER", Family.DIGITS),
    DIGIT_MATCH("DIGITMATCH", Family.DIGITS), DIGIT_DIFFER("DIGITDIFF", Family.DIGITS),
    CALL("CALL", Family.DIRECTION), PUT("PUT", Family.DIRECTION),
    TOUCH("ONETOUCH", Family.BARRIER), NO_TOUCH("NOTOUCH", Family.BARRIER),
    HIGHER("HIGHER", Family.BARRIER), LOWER("LOWER", Family.BARRIER);
    enum class Family { DIGITS, DIRECTION, BARRIER }
}

data class MarketSnapshot(val symbol: String, val epochSeconds: Long,
                          val prices: List<Double>, val lastDigits: List<Int>)
data class CandidateAssessment(val contract: DerivContract, val estimatedWinProbability: Double,
    val quotedProfitOnWin: Double, val stake: Double, val expectedProfit: Double,
    val confidence: Int, val explanation: String)
data class EngineConfig(val minimumSamples: Int = 500, val minimumConfidence: Int = 80,
    val minimumExpectedReturn: Double = 0.02, val maximumStakeFraction: Double = 0.01,
    val maximumConsecutiveLosses: Int = 3, val maximumOpenPositions: Int = 1)
data class RiskState(val balance: Double, val consecutiveLosses: Int, val openPositions: Int,
    val demoAccountConfirmed: Boolean, val tradingEnabledByUser: Boolean)

/**
 * Explainable decision/risk layer. It does not submit orders. A live proposal,
 * account-specific currency, authenticated Demo session and execution gate are required.
 * Historical digit frequencies are descriptive and do not predict independent future ticks.
 */
class DerivDecisionEngine(private val config: EngineConfig = EngineConfig()) {
    fun assessDigitContracts(snapshot: MarketSnapshot, stake: Double,
        quotes: Map<DerivContract, Double>): List<CandidateAssessment> {
        val digits = snapshot.lastDigits
        if (digits.size < config.minimumSamples || digits.any { it !in 0..9 } || stake <= 0.0)
            return emptyList()
        val n = digits.size.toDouble()
        val counts = IntArray(10)
        digits.forEach { counts[it]++ }
        val out = mutableListOf<CandidateAssessment>()
        fun add(contract: DerivContract, probability: Double, note: String) {
            val payout = quotes[contract] ?: return
            if (payout <= 0.0 || probability !in 0.0..1.0) return
            val ev = stake * (probability * payout - (1.0 - probability))
            val confidence = min(100, (min(1.0, n / 1000.0) * 100).toInt())
            out += CandidateAssessment(contract, probability, payout, stake, ev, confidence, note)
        }
        val even = digits.count { it % 2 == 0 } / n
        add(DerivContract.DIGIT_EVEN, even, "Observed even frequency " + (even * 100).toInt() + "%; descriptive only.")
        add(DerivContract.DIGIT_ODD, 1.0 - even, "Observed odd frequency " + ((1.0-even) * 100).toInt() + "%; descriptive only.")
        val overBarrier = (0..8).maxByOrNull { b -> digits.count { it > b } } ?: 4
        val over = digits.count { it > overBarrier } / n
        add(DerivContract.DIGIT_OVER, over, "Observed over-" + overBarrier + " frequency " + (over*100).toInt() + "%.")
        val underBarrier = (1..9).minByOrNull { b -> digits.count { it < b } } ?: 5
        val under = digits.count { it < underBarrier } / n
        add(DerivContract.DIGIT_UNDER, under, "Observed under-" + underBarrier + " frequency " + (under*100).toInt() + "%.")
        val matchDigit = counts.indices.maxByOrNull { counts[it] } ?: 0
        val match = counts[matchDigit] / n
        add(DerivContract.DIGIT_MATCH, match, "Most frequent sample digit " + matchDigit + "; not predictive.")
        add(DerivContract.DIGIT_DIFFER, 1.0-match, "Differs from sample digit " + matchDigit + "; not predictive.")
        return out.filter { it.confidence >= config.minimumConfidence }
            .filter { it.expectedProfit / stake >= config.minimumExpectedReturn }
            .sortedByDescending { it.expectedProfit }
    }

    fun assessDirection(snapshot: MarketSnapshot, stake: Double,
        quotes: Map<DerivContract, Double>): List<CandidateAssessment> {
        val p = snapshot.prices
        if (p.size < 50 || p.any { !it.isFinite() || it <= 0.0 } || stake <= 0.0) return emptyList()
        val short = p.takeLast(9).average()
        val long = p.takeLast(21).average()
        val drift = (p.last() - p.first()) / p.first()
        val momentum = (short - long) / long
        if ((momentum > 0) != (drift > 0) || momentum == 0.0) return emptyList()
        val c = if (momentum > 0) DerivContract.CALL else DerivContract.PUT
        val payout = quotes[c] ?: return emptyList()
        if (payout <= 0.0) return emptyList()
        val probability = min(0.65, 0.50 + min(0.15, kotlin.math.abs(momentum) * 100.0))
        val ev = stake * (probability * payout - (1.0-probability))
        val confidence = min(100, (kotlin.math.abs(momentum) * 10000).toInt())
        if (confidence < config.minimumConfidence || ev / stake < config.minimumExpectedReturn) return emptyList()
        return listOf(CandidateAssessment(c, probability, payout, stake, ev, confidence,
            "9/21 moving-average momentum and sample drift agree; quote must be revalidated."))
    }

    fun mayExecute(state: RiskState, stake: Double): Boolean {
        if (!state.demoAccountConfirmed || !state.tradingEnabledByUser) return false
        if (state.balance <= 0.0 || stake <= 0.0) return false
        if (state.consecutiveLosses >= config.maximumConsecutiveLosses) return false
        if (state.openPositions >= config.maximumOpenPositions) return false
        return stake <= state.balance * config.maximumStakeFraction
    }

    fun chooseBest(candidates: List<CandidateAssessment>): CandidateAssessment? =
        candidates.filter { it.expectedProfit > 0.0 }.maxByOrNull { it.expectedProfit }
}
