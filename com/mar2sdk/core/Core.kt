package com.mar2sdk.core

import android.app.Activity
import android.app.Application
import android.util.Log
import androidx.annotation.MainThread
import com.applovin.mediation.MaxAdFormat
import com.applovin.mediation.ads.MaxAdView
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.nativead.NativeAd
import com.mar2sdk.core.ad.AdConfig
import com.mar2sdk.core.ad.AdIniter
import com.mar2sdk.core.ad.AdShower
import com.mar2sdk.core.ad.NativeAdResult
import com.mar2sdk.core.ad.ShowMod
import com.mar2sdk.core.ad.UMPUtil
import com.mar2sdk.core.ad.ConsentFlow
import com.mar2sdk.core.ad.callback.ShowCallback
import com.mar2sdk.core.ad.impl.max.MaxNativeAdHandle
import com.mar2sdk.core.ad.impl.topon.ToponNativeAdHandle
import com.mar2sdk.core.ad.impl.tradplus.TradplusNativeAdHandle
import com.unity3d.mediation.banner.LevelPlayBannerAdView
import com.mar2sdk.core.ad.policy.AdPolicy
import com.mar2sdk.core.ad.policy.ScreenAdContext
import com.mar2sdk.core.ad.policy.selectAutoRateFormat
import com.mar2sdk.core.ad.policy.showAutoRateAd
import com.mar2sdk.core.ad.status.AdFormat
import com.mar2sdk.core.ad.status.AdShowStatus
import com.mar2sdk.core.ad.status.ShowFailResult
import com.mar2sdk.core.common.AppObs
import com.mar2sdk.core.common.CommonConfig
import com.mar2sdk.core.common.RiskUtil
import com.mar2sdk.core.common.TestMod
import com.mar2sdk.core.common.UserInfo
import com.mar2sdk.core.common.net.NetUtil
import com.mar2sdk.core.common.status.UserType
import com.mar2sdk.core.firebase.FirebaseUtil
import com.mar2sdk.core.firebase.InstallReferrerUtil
import com.mar2sdk.core.firebase.SingularUtil
import com.mar2sdk.core.log.LogUtil
import com.mar2sdk.core.log.LogAdEvent
import com.mar2sdk.core.log.ThinkingUtil
import com.mar2sdk.core.log.toAdLogParams
import com.mar2sdk.core.notify.NotificationUtil
import com.mar2sdk.core.notify.app.AppNotificationUtil
import com.secmtp.sdk.banner.api.ATBannerView
import com.tradplus.ads.open.banner.TPBanner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class AppMod {
	DEBUG,
	TEST,
	PRE_RELEASE,
	RELEASE
}

/**
 * 核心库入口
 */
object Core {

	private const val TAG = "Core"
	// 由 core/build.gradle.kts 中的 version 在构建时生成。
	const val SDK_VERSION = BuildConfig.SDK_VERSION

	lateinit var app: Application
	lateinit var appMod: AppMod
	// 用户类型, 优先使用服务器返回的结果，如果服务器判断还没下发则使用客户端判断结果
	var userType = if (UserInfo.netUserType == UserType.UNKNOW) {
		UserInfo.localUserType
	} else {
		UserInfo.netUserType
	}

	var testMod = TestMod.POLICY

	// 广告和通知的生效分类，随风险开关和用户类型变化。
	internal val policyUserType: UserType
		get() = userType.forPolicy(AdConfig.isRisk)

	// 初始化SDK
	fun init(app: Application, appMod: AppMod) {
		this@Core.app = app
		this@Core.appMod = appMod
		Config.initConfig()
		// 初始化广告SDK
		AdIniter.init()
		// 初始化Firebase
		FirebaseUtil.init()
		// 初始化Singular
		SingularUtil.init()
		// 初始化InstallRefer
//		InstallReferrerUtil.init()
		// 初始化数数
		ThinkingUtil.init()
		com.mar2sdk.core.notify.NotificationSystemTracker.recover(app)
		setUserAttr("ABTestName", CommonConfig.ABTestName)
		// 自动上报当前通知权限。
		NotificationUtil.reportNotificationPermission()
		// 风控辅助初始化
		RiskUtil.init()
		// 上报appMod
		setUserOnceAttr("appMod", Core.appMod.name)
		// APP通知初始化
		AppNotificationUtil.init()
		// 开始监听手机状态
		AppObs.init()
		// 每次初始化均上报设备信息，无需等待用户登录。
		NetUtil.initLog()
		// 自动登录：有效缓存使用 Token，否则执行游客登录。
		if (CommonConfig.isAutoLogin) {
			NetUtil.login()
		}
	}

	/**
	 * 展示广告
	 * autoRate - 自动广告类型
	 * mod555 - 按配置展示广告类型
	 * mod666 - 单聚合内比价
	 * mod777 - 多聚合比价
	 * mod888 - 探价
	 */
	suspend fun showAd(activity: Activity, callback: ShowCallback): AdShowStatus {
		// INFO: 先判断autoRate
		val autoRate = AdConfig.autoRate
		if (autoRate.enable && callback.adContext.adFormat != AdFormat.BANNER &&
			callback.adContext.adFormat != AdFormat.NATIVE &&
			selectAutoRateFormat(autoRate.targets, emptyMap()) != null) {
			return withContext(Dispatchers.Main.immediate) {
				showAutoRateAd(callback, autoRate.targets, AdPolicy.queryAutoRateImpressionCounts()) {
					showConfiguredAd(activity, it)
				}
			}
		}
		return if (callback.adContext.adFormat != AdFormat.BANNER && callback.adContext.adFormat != AdFormat.NATIVE) {
			// INFO: 判断showMod
			when(AdConfig.showMod) {
				ShowMod.MODE_555 -> showConfiguredAd(activity, callback)
				ShowMod.MODE_666 -> {
					callback.adContext.adFormat = when (callback.adContext.adFormat) {
						AdFormat.OPEN -> AdFormat.OPEN_INTER
						AdFormat.INTER -> AdFormat.INTER_VIDEO
						AdFormat.VIDEO -> AdFormat.VIDEO_INTER
						else -> callback.adContext.adFormat
					}
					showConfiguredAd(activity, callback)
				}
				ShowMod.MODE_777 -> {
					AdShower.show777(activity, callback)
				}
				ShowMod.MODE_888 -> {
					AdShower.show888(activity, callback)
				}
			}
		} else {
			showConfiguredAd(activity, callback)
		}
	}

	private suspend fun showConfiguredAd(activity: Activity, callback: ShowCallback): AdShowStatus {
		return when(callback.adContext.adFormat) {
			AdFormat.OPEN -> AdShower.showOpen(activity, callback)
			AdFormat.INTER -> AdShower.showInter(activity, callback)
			AdFormat.VIDEO -> AdShower.showVideo(activity, callback)
			AdFormat.OPEN_INTER -> AdShower.showOpenInter(activity, callback)
			AdFormat.INTER_VIDEO -> AdShower.showInterVideo(activity, callback)
			AdFormat.VIDEO_INTER -> AdShower.showVideoInter(activity, callback)
			AdFormat.BANNER, AdFormat.NATIVE -> {
				// 嵌入式广告需要页面容器，请使用 getBanner 或 getNative。
				callback.showFailed(ShowFailResult.FAILED_TO_SHOW_CONTENT)
				AdShowStatus.SHOW_FAIL
			}
		}
	}

	/**
	 * 按 [callback] 中的 adPlatform 加载 [adIndex] 指定组的原生广告。
	 * 返回 [NativeAdResult] 对应平台的素材或 handle，失败或超时返回 null 并通知原因。
	 * 调用方负责按平台绑定素材，并在页面移除或替换广告时释放素材或 handle。
	 * showSuccess 在实际曝光时触发。建议通过页面 lifecycleScope 调用，以便离开页面时取消加载。
	 * 旧 AdMob 调用方需要直接获取 [NativeAd] 时可改用 [getAdmobNative]。
	 */
	suspend fun getNative(
		activity: Activity,
		callback: ShowCallback,
		adIndex: Int = 0,
	): NativeAdResult? = AdShower.getNative(activity, callback, adIndex)

	/**
	 * 加载 AdMob 原生广告。调用方负责绑定 NativeAdView，并在移除时调用 NativeAd.destroy()。
	 */
	suspend fun getAdmobNative(
		activity: Activity,
		callback: ShowCallback,
		adIndex: Int = 0,
	): NativeAd? = AdShower.getAdmobNative(activity, callback, adIndex)

	/**
	 * 开始异步加载 Banner，并立即返回供页面挂载的 View；无法开始加载时返回 null。
	 * 展示结果通过 [callback] 通知，showSuccess 在实际曝光时触发。
	 * 调用方负责随页面生命周期调用 View 的 pause、resume 和 destroy。
	 */
	@MainThread
	fun getBanner(
		activity: Activity,
		callback: ShowCallback,
		adSize: AdSize = AdSize.BANNER,
	): AdView? = AdShower.getBanner(activity, callback, adSize)

	/** Unity LevelPlay Banner. Add it to the page and call destroy() when removed. */
	@MainThread
	fun getUnityBanner(
		activity: Activity,
		callback: ShowCallback,
	): LevelPlayBannerAdView? = AdShower.getUnityBanner(activity, callback)

	/**
	 * 按高、中、低顺序加载 MAX 原生广告。通过 handle.adView 或 handle.render(view) 展示，
	 * 页面移除时调用 handle.destroy()；建议通过页面 lifecycleScope 调用。
	 */
	suspend fun getMaxNative(
		activity: Activity,
		callback: ShowCallback,
		adIndex: Int = 0,
	): MaxNativeAdHandle? = AdShower.getMaxNative(activity, callback, adIndex)

	/**
	 * 开始加载 MAX Banner 并返回供页面挂载的 View。
	 * 页面暂停、恢复、销毁时分别调用 stopAutoRefresh、startAutoRefresh、destroy。
	 */
	@MainThread
	fun getMaxBanner(
		activity: Activity,
		callback: ShowCallback,
		adSize: MaxAdFormat = MaxAdFormat.BANNER,
	): MaxAdView? = AdShower.getMaxBanner(activity, callback, adSize)

	/**
	 * 按高、中、低顺序加载 TopOn 原生广告；通过 handle.render() 绑定到 ATNativeAdView。
	 * 页面暂停、恢复、移除时调用 handle.pause()、resume()、destroy()。
	 */
	suspend fun getToponNative(
		activity: Activity,
		callback: ShowCallback,
		adIndex: Int = 0,
	): ToponNativeAdHandle? = AdShower.getToponNative(activity, callback, adIndex)

	/** 开始加载 TopOn Banner 并返回 View，尺寸单位 dp；页面移除时调用 destroy()。 */
	@MainThread
	fun getToponBanner(
		activity: Activity,
		callback: ShowCallback,
		widthDp: Int = 320,
		heightDp: Int = 50,
	): ATBannerView? = AdShower.getToponBanner(activity, callback, widthDp, heightDp)

	/**
	 * 按高、中、低顺序加载 TradPlus 原生广告，通过 handle.render() 展示。
	 * 页面暂停、恢复和移除时分别调用 handle.pause()、resume()、destroy()。
	 */
	suspend fun getTradplusNative(
		activity: Activity,
		callback: ShowCallback,
		adIndex: Int = 0,
	): TradplusNativeAdHandle? = AdShower.getTradplusNative(activity, callback, adIndex)

	/** 开始加载 TradPlus Banner，尺寸单位 dp；页面移除时调用 TPBanner.onDestroy()。 */
	@MainThread
	fun getTradplusBanner(
		activity: Activity,
		callback: ShowCallback,
		widthDp: Int = 320,
		heightDp: Int = 50,
	): TPBanner? = AdShower.getTradplusBanner(activity, callback, widthDp, heightDp)

	/** 在业务广告位触发、策略判断前调用一次；后续展示复用同一 [adContext]。 */
	fun logAdTrigger(adContext: ScreenAdContext) {
		log(LogAdEvent.ad_trigger, adContext.toAdLogParams())
	}

	// 日志上报
	fun log(eventName: String, params: Map<String, Any>) {
		try {
			LogUtil.log(eventName, params)
		} catch (e: Exception) {
			Log.e(TAG, "log: ",e)
		}
	}

	// 设置一次性用户属性
	fun setUserOnceAttr(key: String, value: String) {
		ThinkingUtil.setUserOnceAttr(key, value)
	}

	// 设置可覆盖用户属性
	fun setUserAttr(key: String, value: Any) {
		ThinkingUtil.setUserAttr(key, value)
	}

	// 初始化 Google UMP 同意状态。若近期结果已缓存，则返回 true。
	fun initConsent(activity: Activity, onComplete: (success: Boolean) -> Unit): Boolean =
		UMPUtil.initUMP(activity, onComplete)

	/** 创建一次 UMP 流程上下文，传给初始化及表单接口以关联事件。 */
	fun beginConsentFlow(scene: String = "startup"): ConsentFlow = UMPUtil.beginFlow(scene)

	/** 缓存命中返回 true 且不回调；其他路径通过 onComplete 返回信息更新结果。 */
	fun initConsent(activity: Activity, flow: ConsentFlow, onComplete: (success: Boolean) -> Unit): Boolean =
		UMPUtil.initUMP(activity, flow, onComplete)

	// 在启动流程中显示 UMP 同意表单，然后调用 [onComplete]。
	fun showSplashConsent(activity: Activity, onComplete: () -> Unit) =
		UMPUtil.showSplashUMP(activity, onComplete)

	fun showSplashConsent(activity: Activity, flow: ConsentFlow, onComplete: () -> Unit) =
		UMPUtil.showSplashUMP(activity, flow, onComplete)

	/** 协调层结束或取消流程；已提交展示的表单等待真实关闭/失败回调后记录终态。 */
	fun endConsentFlow(flow: ConsentFlow, cancelled: Boolean = false) = UMPUtil.endFlow(flow, cancelled)

	/** Read UMP's current decision; a cached info-update result is not permission to request ads. */
	fun canRequestAds(): Boolean = runCatching {
		com.google.android.ump.UserMessagingPlatform.getConsentInformation(app).canRequestAds()
	}.getOrDefault(false)

	// 打开 UMP 隐私选项表单。
	fun showPrivacyOptions(activity: Activity) = UMPUtil.showUMP(activity)

	// UMP 是否要求提供隐私选项入口。
	val isPrivacyOptionsRequired: Boolean
		get() = UMPUtil.isPrivacyOptionsRequired

	// 批量设置可覆盖用户属性，一次提交整组属性。
	fun setUserAttr(attributes: Map<String, Any>) {
		ThinkingUtil.setUserAttr(attributes)
	}

	// 设置 ThinkingData 公共事件属性，自动附加到后续事件。
	fun setEventAttr(key: String, value: Any) {
		ThinkingUtil.setEventAttr(key, value)
	}

	//启动常驻通知栏
	fun startFGS() {
		NotificationUtil.startFGS()
	}
}
