package com.cherryexpense.app.data

data class ParsedSmsResult(
    val amount: Double?,
    val type: TxType,
    val payee: String,
    val category: String,
    val preferredAccountType: AccountType?
)

object SmsParser {
    private val amountRegex = Regex(
        """(?i)(?:rs\.?|inr|₹)\s*([0-9,]+(?:\.[0-9]{1,2})?)"""
    )

    private val payeeRegex = Regex(
        """(?i)(?:to|at|towards|vpa|info[:\s]+upi[/\-]|merchant[:\s]+)\s*([A-Za-z0-9 .&_-]{2,28})"""
    )

    fun parse(rawSms: String): ParsedSmsResult {
        val text = rawSms.trim()
        val lower = text.lowercase()

        val amountMatch = amountRegex.find(text)
        val amount = amountMatch?.groupValues?.getOrNull(1)
            ?.replace(",", "")
            ?.toDoubleOrNull()

        val rawPayee = payeeRegex.find(text)?.groupValues?.getOrNull(1)?.trim() ?: ""
        val payee = rawPayee
            .replace(Regex("""(?i)\b(on|via|ref|upi|avl|bal)\b.*"""), "")
            .trim()
            .take(24)

        val combined = "$lower ${payee.lowercase()}"

        val type = when {
            lower.contains("refund") || lower.contains("reversed") -> TxType.REFUND
            lower.contains("credited") || lower.contains("received") || lower.contains("deposited") -> TxType.INCOME
            listOf("sip", "mutual fund", "groww", "zerodha", "kuvera", "coin ", "ppf", "gold", "sgb", "nps")
                .any { it in combined } -> TxType.SAVING
            else -> TxType.EXPENSE
        }

        val preferredAccountType = when {
            lower.contains("credit card") || lower.contains("cc ") -> AccountType.CARD
            lower.contains("upi") || lower.contains("vpa") -> AccountType.UPI
            lower.contains("a/c") || lower.contains("acct") || lower.contains("bank") -> AccountType.BANK
            else -> null
        }

        val category = guessCategory(combined, type)

        return ParsedSmsResult(
            amount = amount,
            type = type,
            payee = payee,
            category = category,
            preferredAccountType = preferredAccountType
        )
    }

    private fun guessCategory(combined: String, type: TxType): String {
        if (type == TxType.INCOME) return "Salary"
        if (type == TxType.SAVING) {
            return when {
                "sip" in combined -> "SIP"
                listOf("gold", "sgb").any { it in combined } -> "Gold"
                listOf("mutual", "groww", "kuvera", "coin").any { it in combined } -> "Mutual Funds"
                listOf("ppf", "epf", "nps").any { it in combined } -> "PPF / EPF"
                listOf("zerodha", "stock", "equity").any { it in combined } -> "Stocks"
                else -> "SIP"
            }
        }
        return when {
            listOf("zomato", "swiggy", "chai", "cafe", "restaurant", "food", "tea", "coffee", "blinkit").any { it in combined } -> "Food"
            listOf("bigbasket", "zepto", "dmart", "grocery", "milk", "mart").any { it in combined } -> "Groceries"
            listOf("uber", "ola", "rapido", "metro", "petrol", "fuel", "irctc", "auto").any { it in combined } -> "Transport"
            listOf("jio", "airtel", "electricity", "bescom", "bill", "recharge", "broadband", "gas").any { it in combined } -> "Bills"
            listOf("amazon", "flipkart", "myntra", "ajio", "store").any { it in combined } -> "Shopping"
            listOf("netflix", "spotify", "youtube", "prime", "autopay", "mandate").any { it in combined } -> "Subscriptions"
            listOf("pharmacy", "apollo", "hospital", "med", "clinic").any { it in combined } -> "Health"
            else -> "Other"
        }
    }
}
