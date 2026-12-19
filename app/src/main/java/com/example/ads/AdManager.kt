package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.BuildConfig
import com.example.R
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextMuted
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

enum class AdFormat {
    BANNER,
    APP_OPEN,
    INTERSTITIAL,
    REWARDED,
}

object AdManager {
    private const val TAG = "DropZoneAds"

    @Volatile
    private var cachedInterstitial: InterstitialAd? = null

    @Volatile
    private var isLoadingInterstitial = false

    @Volatile
    private var lastInterstitialShownMs = 0L

    @Volatile
    private var cachedAppOpen: AppOpenAd? = null

    @Volatile
    private var isLoadingAppOpen = false

    @Volatile
    private var lastAppOpenShownMs = 0L

    fun bannerUnitId(): String =
        BuildConfig.ADMOB_BANNER_UNIT_ID.ifBlank { "ca-app-pub-3940256099942544/6300978111" }

    fun rewardedUnitId(): String =
        BuildConfig.ADMOB_REWARDED_UNIT_ID.ifBlank { "ca-app-pub-3940256099942544/5224354917" }

    fun interstitialUnitId(): String =
        BuildConfig.ADMOB_INTERSTITIAL_UNIT_ID.ifBlank { "ca-app-pub-3940256099942544/1033173712" }

    fun appOpenUnitId(): String =
        BuildConfig.ADMOB_APP_OPEN_UNIT_ID.ifBlank { "ca-app-pub-3940256099942544/9257395921" }

    fun isUsingTestIds(): Boolean =
        BuildConfig.ADMOB_APP_ID.contains("3940256099942544")

    fun initialize(context: Context) {
        try {
            MobileAds.initialize(context.applicationContext) { status ->
                Log.d(TAG, "AdMob initialized: ${status.adapterStatusMap.keys}")
            }
        } catch (e: Exception) {
            Log.w(TAG, "AdMob init skipped: ${e.message}")
        }
    }

    fun preloadInterstitial(context: Context) {
        if (cachedInterstitial != null || isLoadingInterstitial) return
        isLoadingInterstitial = true
        try {
            InterstitialAd.load(
                context.applicationContext,
                interstitialUnitId(),
                AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        cachedInterstitial = ad
                        isLoadingInterstitial = false
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        cachedInterstitial = null
                        isLoadingInterstitial = false
                        Log.w(TAG, "Interstitial failed to load: ${error.message}")
                    }
                }
            )
        } catch (e: Exception) {
            isLoadingInterstitial = false
            Log.w(TAG, "Interstitial preload error: ${e.message}")
        }
    }

    fun maybeShowInterstitial(
        activity: Activity,
        cooldownSeconds: Long,
        forceBypassCooldown: Boolean = false,
        onImpression: () -> Unit = {},
        onUnavailable: (String) -> Unit = {},
    ) {
        val now = System.currentTimeMillis()
        val cooldownMs = cooldownSeconds.coerceAtLeast(15L) * 1000L
        if (!forceBypassCooldown && (now - lastInterstitialShownMs) < cooldownMs) {
            preloadInterstitial(activity)
            return
        }

        val ready = cachedInterstitial
        if (ready != null) {
            ready.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdImpression() {
                    onImpression()
                }

                override fun onAdDismissedFullScreenContent() {
                    cachedInterstitial = null
                    preloadInterstitial(activity)
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    cachedInterstitial = null
                    preloadInterstitial(activity)
                    onUnavailable("Interstitial failed to show: ${error.message}")
                }
            }
            lastInterstitialShownMs = now
            ready.show(activity)
            return
        }

        // Load on demand for manual admin preview or cold start
        if (forceBypassCooldown) {
            try {
                InterstitialAd.load(
                    activity,
                    interstitialUnitId(),
                    AdRequest.Builder().build(),
                    object : InterstitialAdLoadCallback() {
                        override fun onAdLoaded(ad: InterstitialAd) {
                            cachedInterstitial = ad
                            maybeShowInterstitial(
                                activity = activity,
                                cooldownSeconds = cooldownSeconds,
                                forceBypassCooldown = true,
                                onImpression = onImpression,
                                onUnavailable = onUnavailable,
                            )
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            onUnavailable("Interstitial unavailable right now (${error.code}).")
                        }
                    }
                )
            } catch (e: Exception) {
                onUnavailable(e.localizedMessage ?: "Ad SDK unavailable.")
            }
        } else {
            preloadInterstitial(activity)
        }
    }

    fun preloadAppOpen(context: Context) {
        if (cachedAppOpen != null || isLoadingAppOpen) return
        isLoadingAppOpen = true
        try {
            AppOpenAd.load(
                context.applicationContext,
                appOpenUnitId(),
                AdRequest.Builder().build(),
                object : AppOpenAd.AppOpenAdLoadCallback() {
                    override fun onAdLoaded(ad: AppOpenAd) {
                        cachedAppOpen = ad
                        isLoadingAppOpen = false
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        cachedAppOpen = null
                        isLoadingAppOpen = false
                        Log.w(TAG, "AppOpen failed to load: ${error.message}")
                    }
                }
            )
        } catch (e: Exception) {
            isLoadingAppOpen = false
            Log.w(TAG, "AppOpen preload error: ${e.message}")
        }
    }

    fun maybeShowAppOpen(
        activity: Activity,
        cooldownSeconds: Long,
        forceBypassCooldown: Boolean = false,
        onImpression: () -> Unit = {},
        onUnavailable: (String) -> Unit = {},
    ) {
        val now = System.currentTimeMillis()
        val cooldownMs = cooldownSeconds.coerceAtLeast(30L) * 1000L
        if (!forceBypassCooldown && (now - lastAppOpenShownMs) < cooldownMs) {
            preloadAppOpen(activity)
            return
        }

        val ready = cachedAppOpen
        if (ready != null) {
            ready.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdImpression() {
                    onImpression()
                }

                override fun onAdDismissedFullScreenContent() {
                    cachedAppOpen = null
                    preloadAppOpen(activity)
                }

                override fun onAdFailedToShowFullScreenContent(error: AdError) {
                    cachedAppOpen = null
                    preloadAppOpen(activity)
                    onUnavailable("App Open ad failed to show: ${error.message}")
                }
            }
            lastAppOpenShownMs = now
            ready.show(activity)
            return
        }

        if (forceBypassCooldown) {
            try {
                AppOpenAd.load(
                    activity,
                    appOpenUnitId(),
                    AdRequest.Builder().build(),
                    object : AppOpenAd.AppOpenAdLoadCallback() {
                        override fun onAdLoaded(ad: AppOpenAd) {
                            cachedAppOpen = ad
                            maybeShowAppOpen(
                                activity = activity,
                                cooldownSeconds = cooldownSeconds,
                                forceBypassCooldown = true,
                                onImpression = onImpression,
                                onUnavailable = onUnavailable,
                            )
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            onUnavailable("App Open ad unavailable right now (${error.code}).")
                        }
                    }
                )
            } catch (e: Exception) {
                onUnavailable(e.localizedMessage ?: "Ad SDK unavailable.")
            }
        } else {
            preloadAppOpen(activity)
        }
    }

    fun loadAndShowRewardedAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onImpression: () -> Unit = {},
        onUnavailable: (String) -> Unit,
    ) {
        try {
            val request = AdRequest.Builder().build()
            RewardedAd.load(
                activity,
                rewardedUnitId(),
                request,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(rewardedAd: RewardedAd) {
                        rewardedAd.fullScreenContentCallback = object : FullScreenContentCallback() {
                            override fun onAdImpression() {
                                onImpression()
                            }

                            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                                Log.w(TAG, "Rewarded ad failed to show: ${error.message}")
                                onUnavailable("Ad failed to display: ${error.message}")
                            }
                        }
                        rewardedAd.show(activity) {
                            onRewardEarned()
                        }
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        Log.w(TAG, "Rewarded ad failed to load: ${loadAdError.message}")
                        onUnavailable("No rewarded ad available right now (${loadAdError.code}).")
                    }
                }
            )
        } catch (e: Exception) {
            Log.w(TAG, "Rewarded ad exception: ${e.message}")
            onUnavailable(e.localizedMessage ?: "Ad SDK unavailable on this device.")
        }
    }
}

@Composable
fun AdBannerSlot(
    adsEnabled: Boolean,
    onImpression: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (!adsEnabled) return
    val context = LocalContext.current
    var adLoaded by remember { mutableStateOf(false) }

    val adView = remember(context) {
        try {
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = AdManager.bannerUnitId()
                adListener = object : AdListener() {
                    override fun onAdLoaded() {
                        adLoaded = true
                    }

                    override fun onAdImpression() {
                        onImpression()
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        adLoaded = false
                        Log.w("DropZoneAds", "Banner failed to load: ${error.message}")
                    }
                }
                loadAd(AdRequest.Builder().build())
            }
        } catch (e: Exception) {
            Log.w("DropZoneAds", "Could not inflate AdView: ${e.message}")
            null
        }
    }

    DisposableEffect(adView) {
        onDispose { adView?.destroy() }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = ObsidianElevated,
        border = BorderStroke(1.dp, ObsidianBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Campaign,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = TextMuted,
                    )
                    Text(
                        text = stringResource(R.string.ad_label).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                    )
                }
                Text(
                    text = if (AdManager.isUsingTestIds()) "ADMOB TEST" else "ADMOB LIVE",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
            if (adView != null) {
                AndroidView(
                    factory = { adView },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (!adLoaded) {
                Text(
                    text = "AdMob Banner Slot • Waiting for fill",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
        }
    }
}
