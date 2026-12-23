package com.alarmo.alarm

import com.alarmo.data.Difficulty
import com.alarmo.data.MathMission
import kotlin.random.Random

data class MathProblem(val text: String, val answer: Int)

object MathProblems {
    fun generate(mission: MathMission, random: Random = Random.Default): MathProblem {
        val range = when (mission.difficulty) {
            Difficulty.EASY -> 1..9
            Difficulty.NORMAL -> 10..59
        }
        var a = range.random(random)
        var b = range.random(random)
        val subtract = mission.subtraction && random.nextBoolean()
        return if (subtract) {
            if (b > a) a = b.also { b = a }
            MathProblem("$a \u2212 $b =", a - b)
        } else {
            MathProblem("$a + $b =", a + b)
        }
    }
}
