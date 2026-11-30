package com.example.data

import android.util.Log
import com.example.model.DashboardSummary
import com.example.model.Formatters
import com.example.model.RecommendationItem
import com.example.model.WattWiseInsightReport
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "InsightRepository"

/**
 * Abstraction for WattWise Insight generation backed by Firebase AI Logic.
 */
interface InsightRepository {
    suspend fun generateInsight(summary: DashboardSummary): WattWiseInsightReport
}

class FirebaseAiInsightRepository : InsightRepository {

    private val insightSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(
                description = "1 short sentence naming the top appliance and its % share."
            ),
            "topConsumerSummary" to Schema.string(
                description = "1-2 concise sentences explaining top appliance kWh, INR cost, and why it leads, noting values are estimates."
            ),
            "personalizedRecommendation" to Schema.string(
                description = "1-2 concise sentences tailored to this household's appliance mix, hours, and tariff."
            ),
            "recommendations" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(
                            description = "Short action title."
                        ),
                        "detail" to Schema.string(
                            description = "1-2 concise practical steps to cut usage."
                        ),
                        "mathBasis" to Schema.string(
                            description = "Exact formula from entered data if quantifiable, else null.",
                            nullable = true,
                        ),
                        "estimatedMonthlyKwhSaved" to Schema.double(
                            description = "Calculable monthly kWh saved, else null.",
                            nullable = true,
                        ),
                        "estimatedMonthlyCostSaved" to Schema.double(
                            description = "Calculable monthly INR saved, else null.",
                            nullable = true,
                        ),
                    ),
                ),
                description = "3 concise practical recommendations ordered by impact.",
            ),
            "estimationNotice" to Schema.string(
                description = "1 short sentence noting values are calculated estimates, not measured meter data."
            ),
        )
    )

    private val model by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                temperature = 0.2f
                maxOutputTokens = 1200
                responseMimeType = "application/json"
                responseSchema = insightSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            },
            systemInstruction = content {
                text(
                    "You are WattWise Insight, an energy analyst for Indian households. " +
                        "Return concise JSON only using the supplied appliance estimates. " +
                        "Identify the top consumer, explain its usage, give 3 practical savings steps, " +
                        "and provide a personalized recommendation. Never invent numeric savings—only include " +
                        "estimatedMonthlyKwhSaved/estimatedMonthlyCostSaved when directly calculable from " +
                        "supplied watts, qty, hours/day, days/mo, and tariff; otherwise set them to null. " +
                        "Note that figures are calculated estimates, not live meter data."
                )
            },
        )
    }

    override suspend fun generateInsight(summary: DashboardSummary): WattWiseInsightReport {
        val top = summary.highestConsumer
            ?: throw IllegalStateException("At least one appliance is required to generate insights.")

        val prompt = buildPrompt(summary, top.appliance.name, top.percentageOfTotal)

        val jsonText = withContext(Dispatchers.IO) {
            withTimeout(60_000L) {
                val accumulated = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { accumulated.append(it) }
                }
                accumulated.toString()
            }
        }

        if (jsonText.isBlank()) {
            Log.e(TAG, "Gemini returned an empty streamed response.")
            throw IllegalStateException("Gemini returned an empty response.")
        }

        return parseResponse(jsonText)
    }

    private fun buildPrompt(
        summary: DashboardSummary,
        topName: String,
        topSharePct: Double,
    ): String = buildString {
        appendLine("Totals (estimates): ${Formatters.kwh(summary.totalDailyKwh)}/day, ${Formatters.kwh(summary.totalMonthlyKwh)}/mo, ${Formatters.inr(summary.totalMonthlyCost)}/mo")
        appendLine("Top: $topName (${Formatters.percent(topSharePct)})")
        if (summary.savingsOpportunities.isNotEmpty()) {
            appendLine("Calculable savings examples:")
            summary.savingsOpportunities.forEach { opp ->
                appendLine("- ${opp.applianceName}: ${opp.actionSummary} => ${Formatters.kwh(opp.kwhSavedPerMonth)}/mo, ${Formatters.inr(opp.costSavedPerMonth)}/mo [${opp.mathBasis}]")
            }
        }
        appendLine("Appliances:")
        summary.sortedAppliances.forEach { share ->
            val app = share.appliance
            appendLine(
                "${share.rank}. ${app.name} (${app.category.label}): ${app.watts.toInt()}W×${app.quantity}, " +
                    "${Formatters.decimal(app.hoursPerDay)}h/d×${app.daysPerMonth}d, ₹${Formatters.decimal(app.tariffPerKwh)}/kWh -> " +
                    "${Formatters.kwh(app.monthlyKwh)}/mo, ${Formatters.inr(app.monthlyCost)} (${Formatters.percent(share.percentageOfTotal)})"
            )
        }
    }

    private fun parseResponse(jsonText: String): WattWiseInsightReport {
        val root = JSONObject(jsonText)
        val headline = root.getString("headline").trim()
        val topConsumerSummary = root.getString("topConsumerSummary").trim()
        val personalizedRecommendation = root.getString("personalizedRecommendation").trim()
        val estimationNotice = root.optString(
            "estimationNotice",
            "Calculated estimates only: derived from nameplate wattage, usage hours, and tariff — not measured smart-meter data."
        ).trim()

        val recsArray = root.getJSONArray("recommendations")
        val recommendations = buildList {
            for (i in 0 until recsArray.length()) {
                val obj = recsArray.getJSONObject(i)
                val title = obj.getString("title").trim()
                val detail = obj.getString("detail").trim()
                val mathBasis = if (!obj.isNull("mathBasis")) {
                    obj.optString("mathBasis", "").trim().ifBlank { null }
                } else null
                val kwhSaved = if (!obj.isNull("estimatedMonthlyKwhSaved")) {
                    obj.optDouble("estimatedMonthlyKwhSaved").takeIf { !it.isNaN() && it > 0.0 }
                } else null
                val costSaved = if (!obj.isNull("estimatedMonthlyCostSaved")) {
                    obj.optDouble("estimatedMonthlyCostSaved").takeIf { !it.isNaN() && it > 0.0 }
                } else null

                add(
                    RecommendationItem(
                        title = title,
                        detail = detail,
                        mathBasis = mathBasis,
                        estimatedMonthlyKwhSaved = kwhSaved,
                        estimatedMonthlyCostSaved = costSaved,
                    )
                )
            }
        }

        if (headline.isEmpty() || recommendations.isEmpty()) {
            throw IllegalStateException("Gemini response was missing required insight fields.")
        }

        return WattWiseInsightReport(
            headline = headline,
            topConsumerSummary = topConsumerSummary,
            personalizedRecommendation = personalizedRecommendation,
            recommendations = recommendations,
            estimationNotice = estimationNotice,
        )
    }
}
