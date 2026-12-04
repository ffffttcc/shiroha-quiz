package com.yiqiu.shirohaquiz.ai

import android.content.Context
import com.yiqiu.shirohaquiz.importer.model.Question
import com.yiqiu.shirohaquiz.state.QuizRepository

/**
 * 知识库检索入口：把「题干 + 选项 + 我的作答」当查询，取回最相关的若干资料片段，
 * 交给 AI 补解析时一并参考。任何失败都静默降级为空列表，不能影响正常补解析。
 */
object KnowledgeRetrieval {

    suspend fun snippets(
        context: Context,
        question: Question,
        userAnswer: List<String> = emptyList(),
        topK: Int = 3,
        subject: String? = null,
        useVector: Boolean = false
    ): List<String> = runCatching {
        if (KnowledgeBase.totalChunks(context) == 0) return emptyList()
        val query = buildString {
            append(question.question).append('\n')
            question.options.forEach { append(it.text).append('\n') }
            if (userAnswer.isNotEmpty()) append("我的作答：").append(userAnswer.joinToString(","))
        }
        KnowledgeBase.search(
            context = context,
            subject = subject,
            query = query,
            apiBaseUrl = QuizRepository.aiApiBaseUrl,
            apiKey = QuizRepository.aiApiKey,
            embeddingModel = QuizRepository.aiEmbeddingModel,
            topK = topK,
            useVector = useVector
        ).map { it.text.take(300) }
    }.getOrDefault(emptyList())
}
