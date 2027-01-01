package com.egobecau.lifeassistant.core.settlement

import kotlinx.serialization.json.*

internal object SettlementCodec {
    private fun JsonObject.text(key: String) = getValue(key).jsonPrimitive.content
    private fun JsonObject.map(key: String) = getValue(key).jsonObject.mapValues { it.value.jsonPrimitive.content }
    private fun strings(values: Map<String, *>) = JsonObject(values.mapValues { JsonPrimitive(it.value.toString()) })

    fun fees(lines: List<FeeLine>) = JsonArray(lines.map { line ->
        buildJsonObject {
            put("id", line.id)
            put("label", line.label)
            put("base", line.base.name)
            put("effect", line.effect.name)
            put("ratio", line.taxableRatio.toString())
            put("edited", line.userEdited)
            line.ruleId?.let { put("rule", it) }
            put("options", strings(line.options))
            when (val amount = line.amount) {
                is FeeAmount.Percent -> put("percent", amount.rate.toString())
                is FeeAmount.IncludedTax -> put("included", amount.rate.toString())
                is FeeAmount.Fixed -> {
                    put("fixed", amount.value.toString())
                    put("currency", amount.currency)
                }
                null -> Unit
            }
            when (val limit = line.exemption) {
                is Exemption.TaxAtMost -> {
                    put("tax", limit.value.toString())
                    put("unit", limit.currency)
                }
                is Exemption.TaxableAtMost -> {
                    put("baseLimit", limit.value.toString())
                    put("unit", limit.currency)
                }
                null -> Unit
            }
        }
    })

    fun lines(array: JsonArray) = array.map { element ->
        val obj = element.jsonObject
        val amount = when {
            "percent" in obj -> FeeAmount.Percent(obj.text("percent").toBigDecimal())
            "included" in obj -> FeeAmount.IncludedTax(obj.text("included").toBigDecimal())
            "fixed" in obj -> FeeAmount.Fixed(obj.text("fixed").toBigDecimal(), obj.text("currency"))
            else -> null
        }
        val exemption = when {
            "tax" in obj -> Exemption.TaxAtMost(obj.text("tax").toBigDecimal(), obj.text("unit"))
            "baseLimit" in obj -> Exemption.TaxableAtMost(obj.text("baseLimit").toBigDecimal(), obj.text("unit"))
            else -> null
        }
        FeeLine(obj.text("id"), obj.text("label"), amount, FeeBase.valueOf(obj.text("base")),
            FeeEffect.valueOf(obj.text("effect")), obj.text("ratio").toBigDecimal(), exemption,
            obj["rule"]?.jsonPrimitive?.content, obj.text("edited").toBooleanStrict(), obj.map("options"))
    }

    fun encode(sheet: Settlement) = buildJsonObject {
        put("id", sheet.id)
        sheet.name?.let { put("name", it) }
        put("target", sheet.target)
        sheet.anchor?.let { put("anchor", it) }
        put("manual", strings(sheet.manualRates))
        put("rates", strings(sheet.reference))
        put("date", sheet.rateDate)
        put("updated", sheet.updatedAt)
        sheet.ruleDate?.let { put("ruleDate", it) }
        put("items", JsonArray(sheet.items.map { item ->
            buildJsonObject {
                put("id", item.id)
                put("note", item.note)
                put("currency", item.currency)
                put("expression", item.expression)
                put("fees", fees(item.fees))
            }
        }))
    }.toString()

    fun decode(raw: String): Settlement {
        val obj = Json.parseToJsonElement(raw).jsonObject
        val items = obj.getValue("items").jsonArray.map {
            val item = it.jsonObject
            SettlementItem(item.text("id"), item.text("note"), item.text("currency"),
                item.text("expression").ifBlank { "0" }, lines(item.getValue("fees").jsonArray))
        }
        return Settlement(obj.text("id"), obj["name"]?.jsonPrimitive?.content, obj.text("target"), items,
            obj.map("manual").mapValues { it.value.toBigDecimal() }, obj.text("date"), obj.text("updated").toLong(),
            obj.map("rates").mapValues { it.value.toBigDecimal() }, obj["ruleDate"]?.jsonPrimitive?.content,
            obj["anchor"]?.jsonPrimitive?.content)
    }
}
