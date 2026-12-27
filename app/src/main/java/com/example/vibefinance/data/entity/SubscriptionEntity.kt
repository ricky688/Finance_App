package com.example.vibefinance.data.entity

import android.content.Context
import android.content.Intent
import android.content.res.Resources
import android.net.Uri
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.vibefinance.R
import com.example.vibefinance.util.LocalAppManager

enum class SubscriptionBillingChannel {
    GOOGLE_PLAY,
    IN_APP,
    DIRECT_WEB,
    CARRIER_THIRD_PARTY,
    OTHER;

    companion object {
        fun fromName(raw: String?): SubscriptionBillingChannel? {
            if (raw.isNullOrBlank()) return null
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }
        }
    }
}

@Entity(tableName = "subscriptions")
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val amount: Double,
    val category: String,
    val frequency: String, // Daily, Weekly, Monthly or Yearly
    val nextPaymentDate: Long, // epoch millis
    val accountId: Long, // associated account/card to charge from
    val interval: Int = 1, // Every N frequency units; old records retain their original schedule.
    val isPaid: Boolean = false, // Whether the user has paid for the current cycle
    val lastPaidDate: Long? = null, // Epoch millis when user marked it as paid
    val isAutoPaid: Boolean = true, // Whether it is auto-debit (auto-deposit) or manual payment
    val iconPackageName: String? = null, // Installed app package name for subscription avatar & quick launch
    val billingChannel: String? = null, // SubscriptionBillingChannel.name
    val billingChannelCustom: String? = null // Custom label when billingChannel == OTHER
) {
    fun resolvedBillingChannel(): SubscriptionBillingChannel? =
        SubscriptionBillingChannel.fromName(billingChannel)

    fun billingChannelLabel(resources: Resources): String? {
        val channel = resolvedBillingChannel() ?: return null
        return when (channel) {
            SubscriptionBillingChannel.GOOGLE_PLAY -> resources.getString(R.string.sub_channel_google_play)
            SubscriptionBillingChannel.IN_APP -> resources.getString(R.string.sub_channel_in_app)
            SubscriptionBillingChannel.DIRECT_WEB -> resources.getString(R.string.sub_channel_direct_web)
            SubscriptionBillingChannel.CARRIER_THIRD_PARTY -> resources.getString(R.string.sub_channel_carrier)
            SubscriptionBillingChannel.OTHER -> billingChannelCustom?.trim()?.takeIf { it.isNotEmpty() }
                ?: resources.getString(R.string.sub_channel_other)
        }
    }
}

object SubscriptionQuickLaunch {
    fun googlePlaySubscriptionsUri(packageName: String? = null): String {
        val pkg = packageName?.trim()?.takeIf { it.isNotEmpty() }
        return if (pkg != null) {
            "https://play.google.com/store/account/subscriptions?package=${java.net.URLEncoder.encode(pkg, "UTF-8")}"
        } else {
            "https://play.google.com/store/account/subscriptions"
        }
    }

    fun openGooglePlaySubscriptions(context: Context, packageName: String? = null): Boolean = runCatching {
        val uri = Uri.parse(googlePlaySubscriptionsUri(packageName))
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            setPackage("com.android.vending")
        }
        if (intent.resolveActivity(context.packageManager) != null) {
            context.startActivity(intent)
        } else {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        true
    }.getOrDefault(false)

    fun openSubscriptionApp(context: Context, packageName: String?): Boolean {
        val pkg = packageName?.trim()?.takeIf { it.isNotEmpty() } ?: return false
        return LocalAppManager.launchApp(context, pkg)
    }
}
