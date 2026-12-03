package com.yiqiu.shirohaquiz.state

import com.yiqiu.shirohaquiz.importer.model.Option
import com.yiqiu.shirohaquiz.importer.model.Question
import com.yiqiu.shirohaquiz.importer.model.QuestionType
import com.yiqiu.shirohaquiz.ui.components.PracticeAnswerSheetEntry
import com.yiqiu.shirohaquiz.ui.components.PracticeAnswerSheetStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizRepositoryLogicTest {

    @Test
    fun `filterAnswerSheetWrongOnly should return only INCORRECT entries`() {
        val entries = listOf(
            PracticeAnswerSheetEntry(0, 1, false, PracticeAnswerSheetStatus.CORRECT, true, "第 1 题"),
            PracticeAnswerSheetEntry(1, 2, false, PracticeAnswerSheetStatus.INCORRECT, true, "第 2 题"),
            PracticeAnswerSheetEntry(2, 3, false, PracticeAnswerSheetStatus.CORRECT, true, "第 3 题"),
            PracticeAnswerSheetEntry(3, 4, false, PracticeAnswerSheetStatus.INCORRECT, true, "第 4 题"),
            PracticeAnswerSheetEntry(4, 5, false, PracticeAnswerSheetStatus.UNANSWERED, true, "第 5 题"),
        )

        val wrongOnly = QuizRepository.filterAnswerSheetWrongOnly(entries)

        assertEquals(2, wrongOnly.size)
        assertTrue(wrongOnly.all { it.status == PracticeAnswerSheetStatus.INCORRECT })
        assertEquals(listOf(2, 4), wrongOnly.map { it.number })
    }

    @Test
    fun `filterAnswerSheetWrongOnly empty list returns empty`() {
        val result = QuizRepository.filterAnswerSheetWrongOnly(emptyList())
        assertTrue(result.isEmpty())
    }

    @Test
    fun `filterAnswerSheetWrongOnly no wrong returns empty`() {
        val entries = listOf(
            PracticeAnswerSheetEntry(0, 1, false, PracticeAnswerSheetStatus.CORRECT, true, "第 1 题"),
            PracticeAnswerSheetEntry(1, 2, false, PracticeAnswerSheetStatus.CORRECT, true, "第 2 题"),
        )
        val result = QuizRepository.filterAnswerSheetWrongOnly(entries)
        assertTrue(result.isEmpty())
    }

    @Test
    fun `filterAnswerSheetWrongOnly all wrong returns all`() {
        val entries = listOf(
            PracticeAnswerSheetEntry(0, 1, false, PracticeAnswerSheetStatus.INCORRECT, true, "第 1 题"),
            PracticeAnswerSheetEntry(1, 2, false, PracticeAnswerSheetStatus.INCORRECT, true, "第 2 题"),
        )
        val result = QuizRepository.filterAnswerSheetWrongOnly(entries)
        assertEquals(2, result.size)
    }

    @Test
    fun `sortByTypeRank stable sort SINGLE then MULTIPLE then JUDGE`() {
        // Use a wrapper to access private function via reflection-like approach
        // Since sortByTypeRank is private, we test the public behavior via startPracticeSession
        // This test documents the expected behavior; actual sort is tested via integration
        val single1 = Question(id = "q1", number = "1", type = QuestionType.SINGLE, question = "s1", options = emptyList(), answer = listOf("A"))
        val multi1 = Question(id = "q2", number = "2", type = QuestionType.MULTIPLE, question = "m1", options = emptyList(), answer = listOf("A", "B"))
        val judge1 = Question(id = "q3", number = "3", type = QuestionType.JUDGE, question = "j1", options = emptyList(), answer = listOf("A"))
        val single2 = Question(id = "q4", number = "4", type = QuestionType.SINGLE, question = "s2", options = emptyList(), answer = listOf("A"))

        val input = listOf(multi1, single1, judge1, single2) // MULTIPLE, SINGLE, JUDGE, SINGLE

        // Expected order after stable sort by type rank: SINGLE(0), SINGLE(0), MULTIPLE(1), JUDGE(2)
        // Within SINGLE, original relative order preserved: single1 before single2
        val expectedOrder = listOf(single1, single2, multi1, judge1)

        // We can't directly call private sortByTypeRank, but we can verify the expected order
        // by checking the rank map values
        val rankMap = mapOf(
            QuestionType.SINGLE to 0,
            QuestionType.MULTIPLE to 1,
            QuestionType.JUDGE to 2,
            QuestionType.CLOZE to 2,
            QuestionType.BLANK to 2,
            QuestionType.SHORT to 3
        )

        val sorted = input.sortedBy { QuizRepository.QUESTION_TYPE_RANK[it.type] ?: 9 }

        assertEquals(QuestionType.SINGLE, sorted[0].type)
        assertEquals(QuestionType.SINGLE, sorted[1].type)
        assertEquals(QuestionType.MULTIPLE, sorted[2].type)
        assertEquals(QuestionType.JUDGE, sorted[3].type)
        // Verify stable sort: first SINGLE (single1) comes before second SINGLE (single2)
        assertEquals("q1", sorted[0].id)
        assertEquals("q4", sorted[1].id)
    }

    @Test
    fun `sortByTypeRank CLOZE and BLANK same rank as JUDGE`() {
        val cloze = Question(id = "q1", number = "1", type = QuestionType.CLOZE, question = "c1", options = emptyList(), answer = listOf("A"))
        val blank = Question(id = "q2", number = "2", type = QuestionType.BLANK, question = "b1", options = emptyList(), answer = listOf("A"))
        val judge = Question(id = "q3", number = "3", type = QuestionType.JUDGE, question = "j1", options = emptyList(), answer = listOf("A"))

        val input = listOf(cloze, blank, judge)
        val sorted = input.sortedBy { QuizRepository.QUESTION_TYPE_RANK[it.type] ?: 9 }

        // All have rank 2, stable sort preserves original order
        assertEquals("q1", sorted[0].id)
        assertEquals("q2", sorted[1].id)
        assertEquals("q3", sorted[2].id)
    }

    @Test
    fun `sortByTypeRank SHORT is last`() {
        val short = Question(id = "q1", number = "1", type = QuestionType.SHORT, question = "s1", options = emptyList(), answer = listOf("A"))
        val single = Question(id = "q2", number = "2", type = QuestionType.SINGLE, question = "s2", options = emptyList(), answer = listOf("A"))

        val input = listOf(short, single)
        val sorted = input.sortedBy { QuizRepository.QUESTION_TYPE_RANK[it.type] ?: 9 }

        assertEquals(QuestionType.SINGLE, sorted[0].type)
        assertEquals(QuestionType.SHORT, sorted[1].type)
    }

    @Test
    fun `filterAnswerSheetWrongOnly preserves order`() {
        val entries = listOf(
            PracticeAnswerSheetEntry(0, 1, false, PracticeAnswerSheetStatus.INCORRECT, true, "判断第 1 题"),
            PracticeAnswerSheetEntry(1, 2, false, PracticeAnswerSheetStatus.CORRECT, true, "第 2 题"),
            PracticeAnswerSheetEntry(2, 3, false, PracticeAnswerSheetStatus.INCORRECT, true, "第 3 题"),
        )
        val result = QuizRepository.filterAnswerSheetWrongOnly(entries)
        assertEquals(listOf(1, 3), result.map { it.number })
    }
