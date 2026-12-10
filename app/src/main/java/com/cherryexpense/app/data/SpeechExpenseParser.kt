package com.cherryexpense.app.data

import java.util.Locale

data class DraftExpenseItem(
    val draftId: Long,
    val selected: Boolean = true,
    val title: String,
    val amountText: String,
    val type: TxType = TxType.EXPENSE,
    val category: String = "Other"
)

object SpeechExpenseParser {
    private val numberWords = mapOf(
        "zero" to 0.0, "one" to 1.0, "two" to 2.0, "three" to 3.0, "four" to 4.0,
        "five" to 5.0, "six" to 6.0, "seven" to 7.0, "eight" to 8.0, "nine" to 9.0,
        "ten" to 10.0, "eleven" to 11.0, "twelve" to 12.0, "thirteen" to 13.0,
        "fourteen" to 14.0, "fifteen" to 15.0, "sixteen" to 16.0, "seventeen" to 17.0,
        "eighteen" to 18.0, "nineteen" to 19.0, "twenty" to 20.0, "thirty" to 30.0,
        "forty" to 40.0, "fifty" to 50.0, "sixty" to 60.0, "seventy" to 70.0,
        "eighty" to 80.0, "ninety" to 90.0
    )

    private val fillerWords = setOf(
        "i", "spent", "paid", "bought", "purchase", "purchased", "invested", "saved",
        "put", "added", "got", "received", "credited", "for", "on", "at", "in", "to",
        "from", "of", "the", "a", "an", "my", "today", "yesterday", "rs", "inr",
        "rupee", "rupees", "rupaye", "bucks", "worth", "about", "around", "into",
        "and", "then", "also", "plus", "with", "via", "upi", "cash", "card", "bank",
        "रुपये", "रुपए", "रूपये", "रुपया", "का", "के", "की", "में", "पर", "को", "आज", "कल",
        "खर्च", "दिए", "दिया", "और", "आणि", "रुपयांचा", "रुपयांची", "रुपये"
    )

    private val amountTokenRegex = Regex(
        """(?i)(?:₹|rs\.?|inr)?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)\s*(k|thousand|lakh|lac|rupees|rupee|rupaye|rs\.?|inr|bucks|हजार|लाख|रुपये|रुपए|रूपये)?(?=\s|$|[,;•।])"""
    )

    private val segmentSplitter = Regex(
        """(?i)(?:\n+|[,;•।]+|\s+(?:and|then|also|plus|aur|और|आणि|तथा|फिर|नंतर)\s+)"""
    )

    fun parse(rawSpeech: String, startId: Long = 1L): List<DraftExpenseItem> {
        if (rawSpeech.isBlank()) return emptyList()

        val digitsNormalized = normalizeIndicDigits(rawSpeech.trim())
        val normalized = convertSimpleNumberWords(digitsNormalized)
        val rawSegments = segmentSplitter.split(normalized)
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val results = mutableListOf<DraftExpenseItem>()
        var nextId = startId

        for (segment in rawSegments) {
            val matches = amountTokenRegex.findAll(segment)
                .filter { it.groupValues[1].replace(",", "").toDoubleOrNull() != null }
                .toList()

            if (matches.isEmpty()) continue

            if (matches.size == 1) {
                val item = buildDraftItem(nextId++, segment, matches.first())
                if (item != null) results.add(item)
            } else {
                val subParts = splitMultiAmountSegment(segment, matches)
                for ((subText, match) in subParts) {
                    val item = buildDraftItem(nextId++, subText, match)
                    if (item != null) results.add(item)
                }
            }
        }

        return results
    }

    private fun normalizeIndicDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val mapped = when (ch) {
                in '\u0966'..'\u096F' -> ('0'.code + (ch.code - '\u0966'.code)).toChar()
                in '\u09E6'..'\u09EF' -> ('0'.code + (ch.code - '\u09E6'.code)).toChar()
                in '\u0AE6'..'\u0AEF' -> ('0'.code + (ch.code - '\u0AE6'.code)).toChar()
                in '\u0BE6'..'\u0BEF' -> ('0'.code + (ch.code - '\u0BE6'.code)).toChar()
                in '\u0C66'..'\u0C6F' -> ('0'.code + (ch.code - '\u0C66'.code)).toChar()
                in '\u0CE6'..'\u0CEF' -> ('0'.code + (ch.code - '\u0CE6'.code)).toChar()
                else -> ch
            }
            sb.append(mapped)
        }
        return sb.toString()
    }

    private fun splitMultiAmountSegment(
        segment: String,
        matches: List<MatchResult>
    ): List<Pair<String, MatchResult>> {
        val pairs = mutableListOf<Pair<String, MatchResult>>()
        val firstStartsAtBeginning = segment.substring(0, matches.first().range.first).trim().isEmpty()

        if (firstStartsAtBeginning) {
            for (i in matches.indices) {
                val start = matches[i].range.first
                val end = if (i + 1 < matches.size) matches[i + 1].range.first else segment.length
                val chunk = segment.substring(start, end).trim()
                val reMatch = amountTokenRegex.find(chunk)
                if (reMatch != null) pairs.add(chunk to reMatch)
            }
        } else {
            var cursor = 0
            for (m in matches) {
                val end = (m.range.last + 1).coerceAtMost(segment.length)
                val chunk = segment.substring(cursor, end).trim()
                val reMatch = amountTokenRegex.find(chunk)
                if (reMatch != null) pairs.add(chunk to reMatch)
                cursor = end
            }
        }
        return pairs
    }

    private fun buildDraftItem(id: Long, chunk: String, match: MatchResult): DraftExpenseItem? {
        val rawNumber = match.groupValues[1].replace(",", "").toDoubleOrNull() ?: return null
        if (rawNumber <= 0.0) return null

        val unit = match.groupValues[2].lowercase(Locale.ROOT)
        val amount = when (unit) {
            "k", "thousand", "हजार" -> rawNumber * 1_000.0
            "lakh", "lac", "लाख" -> rawNumber * 100_000.0
            else -> rawNumber
        }

        val amountStr = if (amount % 1.0 == 0.0) {
            amount.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", amount)
        }

        val withoutAmount = (chunk.substring(0, match.range.first) + " " + chunk.substring(match.range.last + 1))
            .replace(Regex("""[₹.,:\-()।]+"""), " ")
            .trim()

        val lowerFull = chunk.lowercase(Locale.ROOT)
        val detectedType = detectType(lowerFull)
        val detectedCategory = detectCategory(lowerFull, detectedType)

        val cleanedTitle = cleanTitle(withoutAmount).ifBlank {
            when (detectedType) {
                TxType.SAVING -> detectedCategory
                TxType.INCOME -> detectedCategory
                TxType.REFUND -> "Refund"
                else -> if (detectedCategory != "Other") detectedCategory else "Expense"
            }
        }

        return DraftExpenseItem(
            draftId = id,
            selected = true,
            title = cleanedTitle,
            amountText = amountStr,
            type = detectedType,
            category = detectedCategory
        )
    }

    private fun cleanTitle(raw: String): String {
        val tokens = raw.split(Regex("""\s+"""))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val meaningful = tokens.filter { it.lowercase(Locale.ROOT) !in fillerWords }
        val chosen = if (meaningful.isNotEmpty()) meaningful else tokens
        return chosen.joinToString(" ") { word ->
            word.replaceFirstChar { c ->
                if (c.isLowerCase()) c.titlecase(Locale.ROOT) else c.toString()
            }
        }.take(32)
    }

    private fun detectType(lower: String): TxType = when {
        listOf(
            "sip", "gold", "mutual fund", "mf ", "ppf", "epf", "nps", "fd", "fixed deposit",
            "rd ", "recurring deposit", "stock", "share", "equity", "etf", "nifty",
            "emergency fund", "saving", "savings", "saved", "invest", "investment", "invested",
            "सोना", "गोल्ड", "एसआईपी", "एसआयपी", "बचत", "निवेश", "गुंतवणूक", "म्युच्युअल"
        ).any { it in lower } -> TxType.SAVING

        listOf("refund", "cashback", "reversed", "returned", "रिफंड", "वापस").any { it in lower } -> TxType.REFUND

        listOf("salary", "received", "credited", "income", "bonus", "dividend", "freelance", "earned", "सैलरी", "वेतन", "पगार")
            .any { it in lower } -> TxType.INCOME

        else -> TxType.EXPENSE
    }

    private fun detectCategory(lower: String, type: TxType): String {
        if (type == TxType.SAVING) {
            return when {
                listOf("sip", "एसआईपी", "एसआयपी").any { it in lower } -> "SIP"
                listOf("gold", "sgb", "jewel", "सोना", "गोल्ड", "सोनं").any { it in lower } -> "Gold"
                listOf("mutual", "mf", "index", "nifty", "elss", "म्युच्युअल").any { it in lower } -> "Mutual Funds"
                listOf("fd", "fixed deposit", "rd", "recurring").any { it in lower } -> "FD / RD"
                listOf("ppf", "epf", "pf", "nps").any { it in lower } -> "PPF / EPF"
                listOf("stock", "share", "equity", "etf", "zerodha", "groww", "शेयर").any { it in lower } -> "Stocks"
                listOf("emergency", "liquid", "reserve", "इमरजेंसी").any { it in lower } -> "Emergency Fund"
                else -> "Other"
            }
        }
        if (type == TxType.INCOME) {
            return when {
                listOf("salary", "सैलरी", "वेतन", "पगार").any { it in lower } -> "Salary"
                listOf("freelance", "client", "project").any { it in lower } -> "Freelance"
                listOf("interest", "dividend", "ब्याज").any { it in lower } -> "Interest"
                listOf("gift", "गिफ्ट").any { it in lower } -> "Gift"
                else -> "Other"
            }
        }
        return when {
            listOf("chai", "tea", "coffee", "lunch", "dinner", "breakfast", "snack", "biryani", "dosa", "vada", "zomato", "swiggy", "food", "restaurant", "cafe", "hotel", "pizza", "burger", "चाय", "चहा", "खाना", "नाश्ता", "जेवण").any { it in lower } -> "Food"
            listOf("grocery", "groceries", "milk", "vegetable", "veggies", "fruit", "bread", "egg", "bigbasket", "blinkit", "zepto", "dmart", "kirana", "sabzi", "ration", "दूध", "सब्जी", "भाजी", "किराणा", "किराना", "फल").any { it in lower } -> "Groceries"
            listOf("auto", "rickshaw", "uber", "ola", "rapido", "cab", "taxi", "bus", "train", "metro", "petrol", "diesel", "fuel", "parking", "toll", "irctc", "ticket", "ऑटो", "रिक्षा", "रिक्शा", "पेट्रोल", "टिकट", "बस").any { it in lower } -> "Transport"
            listOf("bill", "electricity", "light", "water", "gas", "cylinder", "jio", "airtel", "vi ", "recharge", "wifi", "broadband", "dth", "mobile", "postpaid", "बिल", "बिजली", "वीज", "रिचार्ज", "गैस").any { it in lower } -> "Bills"
            listOf("amazon", "flipkart", "myntra", "ajio", "shop", "shopping", "clothes", "shoes", "shirt", "gift", "mall", "electronics", "कपड़े", "कपडे", "शॉपिंग").any { it in lower } -> "Shopping"
            listOf("medicine", "pharmacy", "medical", "doctor", "hospital", "clinic", "lab", "test", "apollo", "health", "tablet", "gym", "दवाई", "औषध", "डॉक्टर", "मेडिकल").any { it in lower } -> "Health"
            listOf("rent", "maintenance", "society", "maid", "house", "किराया", "भाडे", "भाडं").any { it in lower } -> "Rent"
            listOf("movie", "cinema", "pvr", "inox", "bookmyshow", "game", "outing", "party", "मूवी", "पिक्चर").any { it in lower } -> "Entertainment"
            listOf("netflix", "spotify", "prime", "youtube", "hotstar", "icloud", "subscription", "autopay").any { it in lower } -> "Subscriptions"
            else -> "Other"
        }
    }

    private fun convertSimpleNumberWords(text: String): String {
        var out = text
        val compoundRegex = Regex(
            """(?i)\b(one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|fifteen|twenty|thirty|forty|fifty|sixty|seventy|eighty|ninety)\s+(hundred|thousand)\b"""
        )
        out = compoundRegex.replace(out) { m ->
            val base = numberWords[m.groupValues[1].lowercase(Locale.ROOT)] ?: 0.0
            val mult = if (m.groupValues[2].equals("thousand", ignoreCase = true)) 1000.0 else 100.0
            (base * mult).toLong().toString()
        }

        val singleWordRegex = Regex(
            """(?i)\b(ten|twenty|thirty|forty|fifty|sixty|seventy|eighty|ninety)\b"""
        )
        out = singleWordRegex.replace(out) { m ->
            val v = numberWords[m.groupValues[1].lowercase(Locale.ROOT)]
            v?.toLong()?.toString() ?: m.value
        }
        return out
    }
}
