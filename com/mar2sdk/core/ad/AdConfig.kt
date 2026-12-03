package com.mar2sdk.core.ad

import com.mar2sdk.core.Core
import com.mar2sdk.core.R
import com.mar2sdk.core.ad.status.AdPlatform
import com.mar2sdk.core.ad.status.AdFormat
import com.mar2sdk.core.common.PreferenceUtil
import org.json.JSONArray
import org.json.JSONObject

// 广告比价模式
enum class ShowMod {
	MODE_555,
	MODE_666,
	MODE_777,
	MODE_888
}

// Banner 广告样式
enum class BannerStyle {
	BANNER_STYLE_1,
	BANNER_STYLE_2,
	BANNER_STYLE_3
}

// 原生广告样式
enum class NativeStyle {
	NATIVE_STYLE_1,
	NATIVE_STYLE_2,
	NATIVE_STYLE_3
}

// rate: 广告展示概率
// max1H：每小时最大展示数
// max24H：滚动24小时最大展示数
// interval：与上次展示的时间间隔，单位秒
// format：广告展示类型
// fromRoutes：允许展示广告的来源路由
// toRoutes：允许展示广告的目标路由
data class AdUnitConfig(
	val rate: Double,
	val max1H: Int,
	val max24H: Int,
	val interval: Int,
	val format: AdFormat,
	val fromRoutes: List<String>,
	val toRoutes: List<String>
)

// Banner 广告点位配置
data class AdBannerConfig(
	val style: BannerStyle
)

// 原生广告点位配置
data class AdNativeConfig(
	val style: NativeStyle
)

// 广告配置
object AdConfig {
	const val MIN_SHOW_MIN_TIME = 500L

	var defaultPlatform = AdPlatform.ADMOB
	var activePlatforms = mutableSetOf<AdPlatform>()
	var explorePlatforms = AdPlatform.TRADPLUS
	// MODE_888 首轮收集之后的独立探价预算（含初始化），单位毫秒；<= 0 跳过。
	var exploreTime = 10 * 1000L
	// 底价 max(P, P * priceMultiplier + priceOffset)，倍率须为有限正数。
	var priceMultiplier = 1.0
	// 价格偏移量，单位 USD eCPM，须为有限数。
	var priceOffset = 0.0
	// 全局广告总开关
	var isOpen = true
	// 开启时，未知和自然量用户使用风险用户的广告、通知策略。
	var isRisk = false
	// 广告展示超时时间，单位毫秒
	var showMaxTime = 10 * 1000L
	// 广告展示前最小等待时间，单位毫秒
	var showMinTime = MIN_SHOW_MIN_TIME
	// 广告展示模式
	var showMod = ShowMod.MODE_555
	// 1小时内最大展示数
	var max1H = 50
	// 24小时内最大展示数
	var max24H = 50
	// 全局广告两次展示之间的最短间隔，单位秒
	var interval = 0
	// 按 targets 的顺序调节全屏广告展示比例。
	var autoRate = AutoRateConfig()
	// 广告位的具体配置
	var adUnits = mapOf<String, AdUnitConfig>()
	// Banner 广告点位配置
	var adBanner = mapOf<String, AdBannerConfig>()
	// 原生广告点位配置
	var adNative = mapOf<String, AdNativeConfig>()

	fun init() {
		loadConfigFromRaw()
		loadConfigFromPreference()
	}

	// 从打包资源读取默认配置
	fun loadConfigFromRaw() {
		val config = Core.app.resources.openRawResource(R.raw.ad_config)
			.bufferedReader()
			.use { JSONObject(it.readText()) }

		with(config) {
			defaultPlatform = AdPlatform.valueOf(getString("defaultPlatform"))
			activePlatforms = getJSONArray("activePlatforms").toAdPlatforms()
			explorePlatforms = AdPlatform.valueOf(getString("explorePlatforms"))
			exploreTime = optLong("exploreTime", exploreTime)
			priceMultiplier = optDouble("priceMultiplier", priceMultiplier)
			priceOffset = optDouble("priceOffset", priceOffset)
			isOpen = optBoolean("isOpen", isOpen)
			isRisk = optBoolean("isRisk", isRisk)
			showMaxTime = optLong("showMaxTime", showMaxTime)
			showMinTime = optLong("showMinTime", showMinTime).coerceAtLeast(MIN_SHOW_MIN_TIME)
			showMod = ShowMod.valueOf(getString("showMod"))
			max1H = optInt("1HMax", max1H)
			max24H = optInt("24HMax", max24H)
			interval = optInt("interval", interval)
			optJSONObject("autoRate")?.let { autoRate = it.toAutoRate(autoRate) }
			adUnits = optJSONObject("ad_units")?.toAdUnits() ?: adUnits
			adBanner = optJSONObject("ad_banner")?.toAdBanner() ?: adBanner
			adNative = optJSONObject("ad_native")?.toAdNative() ?: adNative
		}
	}

	// 从本地读取配置，未保存的配置项沿用打包资源中的值
	fun loadConfigFromPreference() {
		with(AdKey) {
			defaultPlatform = AdPlatform.valueOf(
				PreferenceUtil.getString(KEY_DEFAULT_PLATFORM, defaultPlatform.name)
			)
			activePlatforms = JSONArray(
				PreferenceUtil.getString(KEY_ACTIVE_PLATFORMS, activePlatforms.toJson())
			).toAdPlatforms()
			explorePlatforms = AdPlatform.valueOf(
				PreferenceUtil.getString(KEY_EXPLORE_PLATFORMS, explorePlatforms.name)
			)
			exploreTime = PreferenceUtil.getLong(KEY_EXPLORE_TIME, exploreTime)
			priceMultiplier = PreferenceUtil.getDouble(KEY_PRICE_MULTIPLIER, priceMultiplier)
			priceOffset = PreferenceUtil.getDouble(KEY_PRICE_OFFSET, priceOffset)
			isOpen = PreferenceUtil.getBoolean(KEY_IS_OPEN, isOpen)
			isRisk = PreferenceUtil.getBoolean(KEY_IS_RISK, isRisk)
			showMaxTime = PreferenceUtil.getLong(KEY_SHOW_MAX_TIME, showMaxTime)
			showMinTime = PreferenceUtil.getLong(KEY_SHOW_MIN_TIME, showMinTime)
				.coerceAtLeast(MIN_SHOW_MIN_TIME)
			showMod = ShowMod.valueOf(PreferenceUtil.getString(KEY_SHOW_MOD, showMod.name))
			max1H = PreferenceUtil.getInt(KEY_1H_MAX, max1H)
			max24H = PreferenceUtil.getInt(KEY_24H_MAX, max24H)
			interval = PreferenceUtil.getInt(KEY_INTERVAL, interval)
			JSONObject(PreferenceUtil.getString(KEY_AUTO_RATE, autoRate.toPreferenceJson())).let { config ->
				autoRate = config.toAutoRate(autoRate, config.optJSONArray("targetOrder"))
			}
			adUnits = JSONObject(
				PreferenceUtil.getString(KEY_AD_UNITS, adUnits.toJson())
			).toAdUnits()
			adBanner = JSONObject(
				PreferenceUtil.getString(KEY_AD_BANNER, adBanner.toAdBannerJson())
			).toAdBanner()
			adNative = JSONObject(
				PreferenceUtil.getString(KEY_AD_NATIVE, adNative.toAdNativeJson())
			).toAdNative()
		}
	}

	// 把配置保存到本地 (Preference)
	fun saveAdConfig() {
		with(AdKey) {
			PreferenceUtil.commitString(KEY_DEFAULT_PLATFORM, defaultPlatform.name)
			PreferenceUtil.commitString(KEY_ACTIVE_PLATFORMS, activePlatforms.toJson())
			PreferenceUtil.commitString(KEY_EXPLORE_PLATFORMS, explorePlatforms.name)
			PreferenceUtil.commitLong(KEY_EXPLORE_TIME, exploreTime)
			PreferenceUtil.commitDouble(KEY_PRICE_MULTIPLIER, priceMultiplier)
			PreferenceUtil.commitDouble(KEY_PRICE_OFFSET, priceOffset)
			PreferenceUtil.commitBoolean(KEY_IS_OPEN, isOpen)
			PreferenceUtil.commitBoolean(KEY_IS_RISK, isRisk)
			PreferenceUtil.commitLong(KEY_SHOW_MAX_TIME, showMaxTime)
			showMinTime = showMinTime.coerceAtLeast(MIN_SHOW_MIN_TIME)
			PreferenceUtil.commitLong(KEY_SHOW_MIN_TIME, showMinTime)
			PreferenceUtil.commitString(KEY_SHOW_MOD, showMod.name)
			PreferenceUtil.commitInt(KEY_1H_MAX, max1H)
			PreferenceUtil.commitInt(KEY_24H_MAX, max24H)
			PreferenceUtil.commitInt(KEY_INTERVAL, interval)
			PreferenceUtil.commitString(KEY_AUTO_RATE, autoRate.toPreferenceJson())
			PreferenceUtil.commitString(KEY_AD_UNITS, adUnits.toJson())
			PreferenceUtil.commitString(KEY_AD_BANNER, adBanner.toAdBannerJson())
			PreferenceUtil.commitString(KEY_AD_NATIVE, adNative.toAdNativeJson())
		}
	}

	/** 应用 Remote Config 的 JSON 配置，并保存到本地供下次启动使用。 */
	internal fun applyConfig(config: JSONObject) {
		with(config) {
			if (has("defaultPlatform")) defaultPlatform = AdPlatform.valueOf(getString("defaultPlatform"))
			if (has("activePlatforms")) activePlatforms = getJSONArray("activePlatforms").toAdPlatforms()
			if (has("explorePlatforms")) explorePlatforms = AdPlatform.valueOf(getString("explorePlatforms"))
			exploreTime = optLong("exploreTime", exploreTime)
			priceMultiplier = optDouble("priceMultiplier", priceMultiplier)
			priceOffset = optDouble("priceOffset", priceOffset)
			isOpen = optBoolean("isOpen", isOpen)
			isRisk = optBoolean("isRisk", isRisk)
			showMaxTime = optLong("showMaxTime", showMaxTime)
			showMinTime = optLong("showMinTime", showMinTime).coerceAtLeast(MIN_SHOW_MIN_TIME)
			if (has("showMod")) showMod = ShowMod.valueOf(getString("showMod"))
			max1H = optInt("1HMax", max1H)
			max24H = optInt("24HMax", max24H)
			interval = optInt("interval", interval)
			optJSONObject("autoRate")?.let { autoRate = it.toAutoRate(autoRate) }
			optJSONObject("ad_units")?.let { adUnits = it.toAdUnits() }
			optJSONObject("ad_banner")?.let { adBanner = it.toAdBanner() }
			optJSONObject("ad_native")?.let { adNative = it.toAdNative() }
		}
		saveAdConfig()
	}

	private fun JSONObject.toAutoRate(current: AutoRateConfig, order: JSONArray? = null): AutoRateConfig {
		val targets = optJSONObject("targets")?.let { values ->
			val names = buildList {
				if (order != null) for (index in 0 until order.length()) add(order.optString(index))
				addAll(values.keys().asSequence().toList())
			}
			linkedMapOf<AdFormat, Double>().apply {
				for (name in names.distinct()) {
					val format = when (name) {
						"OPEN" -> AdFormat.OPEN
						"INTER" -> AdFormat.INTER
						"VIDEO" -> AdFormat.VIDEO
						else -> continue
					}
					val ratio = values.optDouble(name, Double.NaN)
					if (ratio.isFinite() && ratio in 0.0..1.0) put(format, ratio)
				}
			}
		} ?: current.targets
		return AutoRateConfig(optBoolean("enable", current.enable), targets)
	}

	private fun AutoRateConfig.toPreferenceJson(): String = JSONObject().apply {
		put("enable", enable)
		put("targets", JSONObject().apply {
			targets.forEach { (format, ratio) -> put(format.name, ratio) }
		})
		// JSONObject key order is not portable; keep the priority order explicitly on disk.
		put("targetOrder", JSONArray(targets.keys.map { it.name }))
	}.toString()

	private fun JSONArray.toAdPlatforms(): MutableSet<AdPlatform> =
		(0 until length()).mapTo(mutableSetOf()) { index ->
			AdPlatform.valueOf(getString(index))
		}

	private fun Set<AdPlatform>.toJson(): String =
		JSONArray(map { it.name }).toString()

	private fun JSONObject.toAdUnits(): Map<String, AdUnitConfig> =
		keys().asSequence().associateWith { key ->
			getJSONObject(key).let { config ->
				AdUnitConfig(
					config.optDouble("rate"),
					config.optInt("1HMax"),
					config.optInt("24HMax"),
					config.optInt("interval"),
					AdFormat.valueOf(config.getString("format")),
					config.optJSONArray("fromRoutes")?.toStringList() ?: emptyList(),
					config.optJSONArray("toRoutes")?.toStringList() ?: emptyList()
				)
			}
		}

	private fun JSONObject.toAdBanner(): Map<String, AdBannerConfig> =
		keys().asSequence().associateWith { key ->
			AdBannerConfig(BannerStyle.valueOf(getJSONObject(key).getString("style")))
		}

	private fun JSONObject.toAdNative(): Map<String, AdNativeConfig> =
		keys().asSequence().associateWith { key ->
			AdNativeConfig(NativeStyle.valueOf(getJSONObject(key).getString("style")))
		}

	private fun JSONArray.toStringList(): List<String> =
		(0 until length()).map { index -> getString(index) }

	private fun Map<String, AdUnitConfig>.toJson(): String =
		JSONObject().apply {
			forEach { (key, config) ->
				put(key, JSONObject().apply {
					put("rate", config.rate)
					put("1HMax", config.max1H)
					put("24HMax", config.max24H)
					put("interval", config.interval)
					put("format", config.format.name)
					put("fromRoutes", JSONArray(config.fromRoutes))
					put("toRoutes", JSONArray(config.toRoutes))
				})
			}
		}.toString()

	private fun Map<String, AdBannerConfig>.toAdBannerJson(): String =
		JSONObject().apply {
			forEach { (key, config) ->
				put(key, JSONObject().apply {
					put("style", config.style.name)
				})
			}
		}.toString()

	private fun Map<String, AdNativeConfig>.toAdNativeJson(): String =
		JSONObject().apply {
			forEach { (key, config) ->
				put(key, JSONObject().apply {
					put("style", config.style.name)
				})
			}
		}.toString()
}
