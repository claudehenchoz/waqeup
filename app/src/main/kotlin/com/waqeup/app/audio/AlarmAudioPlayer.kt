package com.waqeup.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.waqeup.app.R
import com.waqeup.app.data.model.WeatherOutlook
import com.waqeup.app.data.model.WeatherOutlook.*
import kotlinx.coroutines.*
import java.util.Calendar

/**
 * Replicates the original UNIQLO Wake Up audio composition:
 *
 * 1. Background melody loops immediately (weather-matched soundN.mp3)
 * 2. At t[0]ms → "Good morning" (or "Hello" for PM)
 * 3. At t[3]ms → "It's..."  [EN] / day-of-week [ZH]
 * 4. At t[4]ms → hour announcement
 * 5. At t[5]ms → AM/PM + day/minute
 * 6. At t[6]ms → minute (or silence for :00), weather music replaces melody
 *
 * Timing values are calibrated against the exact durations of the original
 * audio files — do not change without re-testing against the MP3s.
 */
class AlarmAudioPlayer(private val context: Context) {

    private var bgPlayer: MediaPlayer? = null
    private var musicPlayer: MediaPlayer? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // ── Public API ────────────────────────────────────────────────────────────

    fun play(outlook: WeatherOutlook, language: String) {
        scope.launch {
            val cal = Calendar.getInstance()
            if (language == "zh") playZh(outlook, cal) else playEn(outlook, cal)
        }
    }

    fun stop() {
        scope.coroutineContext.cancelChildren()
        bgPlayer?.stop()
        musicPlayer?.stop()
    }

    fun release() {
        stop()
        scope.cancel()
        bgPlayer?.release(); bgPlayer = null
        musicPlayer?.release(); musicPlayer = null
    }

    // ── English sequence ──────────────────────────────────────────────────────

    private suspend fun playEn(outlook: WeatherOutlook, cal: Calendar) {
        val t = EN_TIMINGS.getValue(outlook)
        val isAm     = cal.get(Calendar.AM_PM) == Calendar.AM
        val hour12   = cal.get(Calendar.HOUR).let { if (it == 0) 12 else it }
        val minute   = cal.get(Calendar.MINUTE)
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)

        bgPlayer = makePlayer(soundRes(outlook)).also { it.isLooping = true; it.start() }

        delay(t[0].toLong())
        playVoice(if (isAm) R.raw.greet_goodmorning else R.raw.greet_hello)

        delay((t[2] - t[0]).toLong())
        val itsPlayer = makePlayer(R.raw.its)

        delay((t[3] - t[2]).toLong())
        itsPlayer.start(); itsPlayer.releaseOnCompletion()
        val hourPlayer = makePlayer(enHourRes(hour12))

        delay((t[4] - t[3]).toLong())
        hourPlayer.start(); hourPlayer.releaseOnCompletion()
        val nextPlayer = makePlayer(if (minute != 0) enAmpmRes(isAm) else enWeekRes(dayOfWeek))

        delay((t[5] - t[4]).toLong())
        nextPlayer.start(); nextPlayer.releaseOnCompletion()
        val minPlayer = makePlayer(enMinuteRes(minute))

        delay((t[6] - t[5]).toLong())
        minPlayer.start(); minPlayer.releaseOnCompletion()
        switchToWeatherMusic(outlook, "en")
    }

    // ── Mandarin sequence ─────────────────────────────────────────────────────

    private suspend fun playZh(outlook: WeatherOutlook, cal: Calendar) {
        val t = ZH_TIMINGS.getValue(outlook)
        val isAm     = cal.get(Calendar.AM_PM) == Calendar.AM
        val hour     = cal.get(Calendar.HOUR_OF_DAY)
        val minute   = cal.get(Calendar.MINUTE)
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)

        bgPlayer = makePlayer(soundRes(outlook)).also { it.isLooping = true; it.start() }

        delay(t[0].toLong())
        playVoice(R.raw.greet_goodmorning_md)

        delay((t[2] - t[0]).toLong())
        val dayPlayer = makePlayer(zhWeekRes(dayOfWeek))

        delay((t[3] - t[2]).toLong())
        dayPlayer.start(); dayPlayer.releaseOnCompletion()
        val ampmPlayer = makePlayer(zhAmpmRes(hour))

        delay((t[4] - t[3]).toLong())
        ampmPlayer.start(); ampmPlayer.releaseOnCompletion()
        val hourPlayer = makePlayer(zhHourRes(hour % 12))

        delay((t[5] - t[4]).toLong())
        hourPlayer.start(); hourPlayer.releaseOnCompletion()
        val lastPlayer = makePlayer(if (minute == 0) R.raw.oclock_md else zhMinuteRes(minute))

        delay((t[6] - t[5]).toLong())
        lastPlayer.start(); lastPlayer.releaseOnCompletion()
        switchToWeatherMusic(outlook, "zh")
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun switchToWeatherMusic(outlook: WeatherOutlook, lang: String) {
        bgPlayer?.stop(); bgPlayer?.release(); bgPlayer = null
        musicPlayer = makePlayer(musicRes(outlook, lang)).also { it.isLooping = true; it.start() }
    }

    private fun playVoice(resId: Int) {
        makePlayer(resId).also { it.start(); it.releaseOnCompletion() }
    }

    private fun makePlayer(resId: Int): MediaPlayer =
        MediaPlayer.create(context, resId).apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
        }

    private fun MediaPlayer.releaseOnCompletion() {
        setOnCompletionListener { release() }
    }

    // ── Resource selectors ────────────────────────────────────────────────────

    /** Background alarm melody — one per weather type, ordered by weatherNum. */
    private fun soundRes(outlook: WeatherOutlook) = when (outlook.weatherNum) {
        0 -> R.raw.sound1; 1 -> R.raw.sound2; 2 -> R.raw.sound3
        3 -> R.raw.sound4; 4 -> R.raw.sound5; 5 -> R.raw.sound6
        else -> R.raw.sound7
    }

    /** Weather-specific music overlay that replaces melody after announcements. */
    private fun musicRes(outlook: WeatherOutlook, lang: String) = when (outlook) {
        SUNNY         -> if (lang == "zh") R.raw.music_sunny_md         else R.raw.music_sunny
        PARTLY_CLOUDY -> if (lang == "zh") R.raw.music_partrycloudy_md  else R.raw.music_partrycloudy
        CLOUDY        -> if (lang == "zh") R.raw.music_cloudy_md        else R.raw.music_cloudy
        RAINY         -> if (lang == "zh") R.raw.music_rainy_md         else R.raw.music_rainy
        STORMY        -> if (lang == "zh") R.raw.music_stormy_md        else R.raw.music_stormy
        SNOWY         -> if (lang == "zh") R.raw.music_snowy_md         else R.raw.music_snowy
        FOGGY         -> if (lang == "zh") R.raw.music_foggy_md         else R.raw.music_foggy
    }

    private fun enHourRes(hour12: Int) = when (hour12) {
        1 -> R.raw.hour_1;   2 -> R.raw.hour_2;   3 -> R.raw.hour_3
        4 -> R.raw.hour_4;   5 -> R.raw.hour_5;   6 -> R.raw.hour_6
        7 -> R.raw.hour_7;   8 -> R.raw.hour_8;   9 -> R.raw.hour_9
        10 -> R.raw.hour_10; 11 -> R.raw.hour_11; else -> R.raw.hour_12
    }

    private fun enAmpmRes(isAm: Boolean) = if (isAm) R.raw.ampm_am else R.raw.ampm_pm

    private fun enWeekRes(dayOfWeek: Int) = when (dayOfWeek) {
        Calendar.MONDAY    -> R.raw.week_monday
        Calendar.TUESDAY   -> R.raw.week_tuesday
        Calendar.WEDNESDAY -> R.raw.week_wednesday
        Calendar.THURSDAY  -> R.raw.week_thursday
        Calendar.FRIDAY    -> R.raw.week_friday
        Calendar.SATURDAY  -> R.raw.week_saturday
        else               -> R.raw.week_sunday
    }

    /**
     * EN minutes: single-digit files have no leading zero (min_1..min_9),
     * double-digit have two digits (min_10..min_59), and min_00 is silence.
     */
    private fun enMinuteRes(minute: Int) = when (minute) {
        0    -> R.raw.min_00
        1    -> R.raw.min_1;  2  -> R.raw.min_2;  3  -> R.raw.min_3
        4    -> R.raw.min_4;  5  -> R.raw.min_5;  6  -> R.raw.min_6
        7    -> R.raw.min_7;  8  -> R.raw.min_8;  9  -> R.raw.min_9
        10   -> R.raw.min_10; 11 -> R.raw.min_11; 12 -> R.raw.min_12
        13   -> R.raw.min_13; 14 -> R.raw.min_14; 15 -> R.raw.min_15
        16   -> R.raw.min_16; 17 -> R.raw.min_17; 18 -> R.raw.min_18
        19   -> R.raw.min_19; 20 -> R.raw.min_20; 21 -> R.raw.min_21
        22   -> R.raw.min_22; 23 -> R.raw.min_23; 24 -> R.raw.min_24
        25   -> R.raw.min_25; 26 -> R.raw.min_26; 27 -> R.raw.min_27
        28   -> R.raw.min_28; 29 -> R.raw.min_29; 30 -> R.raw.min_30
        31   -> R.raw.min_31; 32 -> R.raw.min_32; 33 -> R.raw.min_33
        34   -> R.raw.min_34; 35 -> R.raw.min_35; 36 -> R.raw.min_36
        37   -> R.raw.min_37; 38 -> R.raw.min_38; 39 -> R.raw.min_39
        40   -> R.raw.min_40; 41 -> R.raw.min_41; 42 -> R.raw.min_42
        43   -> R.raw.min_43; 44 -> R.raw.min_44; 45 -> R.raw.min_45
        46   -> R.raw.min_46; 47 -> R.raw.min_47; 48 -> R.raw.min_48
        49   -> R.raw.min_49; 50 -> R.raw.min_50; 51 -> R.raw.min_51
        52   -> R.raw.min_52; 53 -> R.raw.min_53; 54 -> R.raw.min_54
        55   -> R.raw.min_55; 56 -> R.raw.min_56; 57 -> R.raw.min_57
        58   -> R.raw.min_58; else -> R.raw.min_59
    }

    private fun zhHourRes(hour12: Int) = when (hour12) {
        0    -> R.raw.hour_0_md
        1    -> R.raw.hour_1_md;  2  -> R.raw.hour_2_md;  3  -> R.raw.hour_3_md
        4    -> R.raw.hour_4_md;  5  -> R.raw.hour_5_md;  6  -> R.raw.hour_6_md
        7    -> R.raw.hour_7_md;  8  -> R.raw.hour_8_md;  9  -> R.raw.hour_9_md
        10   -> R.raw.hour_10_md; 11 -> R.raw.hour_11_md; else -> R.raw.hour_12_md
    }

    /**
     * ZH uses 8 time-of-day periods covering 3-hour bands:
     * 01=凌晨(0-2), 02=早上(3-5), 03=上午(6-8), 04=上午(9-11),
     * 05=中午(12-13), 06=下午(14-16), 07=下午(17-18), 08=晚上(19-23)
     */
    private fun zhAmpmRes(hour24: Int) = when (hour24) {
        in 0..2   -> R.raw.ampm_01_md
        in 3..5   -> R.raw.ampm_02_md
        in 6..8   -> R.raw.ampm_03_md
        in 9..11  -> R.raw.ampm_04_md
        in 12..13 -> R.raw.ampm_05_md
        in 14..16 -> R.raw.ampm_06_md
        in 17..18 -> R.raw.ampm_07_md
        else      -> R.raw.ampm_08_md
    }

    private fun zhWeekRes(dayOfWeek: Int) = when (dayOfWeek) {
        Calendar.MONDAY    -> R.raw.week_monday_md
        Calendar.TUESDAY   -> R.raw.week_tuesday_md
        Calendar.WEDNESDAY -> R.raw.week_wednesday_md
        Calendar.THURSDAY  -> R.raw.week_thursday_md
        Calendar.FRIDAY    -> R.raw.week_friday_md
        Calendar.SATURDAY  -> R.raw.week_saturday_md
        else               -> R.raw.week_sunday_md
    }

    private fun zhMinuteRes(minute: Int) = when (minute) {
        0  -> R.raw.min_00_md; 1  -> R.raw.min_01_md; 2  -> R.raw.min_02_md
        3  -> R.raw.min_03_md; 4  -> R.raw.min_04_md; 5  -> R.raw.min_05_md
        6  -> R.raw.min_06_md; 7  -> R.raw.min_07_md; 8  -> R.raw.min_08_md
        9  -> R.raw.min_09_md; 10 -> R.raw.min_10_md; 11 -> R.raw.min_11_md
        12 -> R.raw.min_12_md; 13 -> R.raw.min_13_md; 14 -> R.raw.min_14_md
        15 -> R.raw.min_15_md; 16 -> R.raw.min_16_md; 17 -> R.raw.min_17_md
        18 -> R.raw.min_18_md; 19 -> R.raw.min_19_md; 20 -> R.raw.min_20_md
        21 -> R.raw.min_21_md; 22 -> R.raw.min_22_md; 23 -> R.raw.min_23_md
        24 -> R.raw.min_24_md; 25 -> R.raw.min_25_md; 26 -> R.raw.min_26_md
        27 -> R.raw.min_27_md; 28 -> R.raw.min_28_md; 29 -> R.raw.min_29_md
        30 -> R.raw.min_30_md; 31 -> R.raw.min_31_md; 32 -> R.raw.min_32_md
        33 -> R.raw.min_33_md; 34 -> R.raw.min_34_md; 35 -> R.raw.min_35_md
        36 -> R.raw.min_36_md; 37 -> R.raw.min_37_md; 38 -> R.raw.min_38_md
        39 -> R.raw.min_39_md; 40 -> R.raw.min_40_md; 41 -> R.raw.min_41_md
        42 -> R.raw.min_42_md; 43 -> R.raw.min_43_md; 44 -> R.raw.min_44_md
        45 -> R.raw.min_45_md; 46 -> R.raw.min_46_md; 47 -> R.raw.min_47_md
        48 -> R.raw.min_48_md; 49 -> R.raw.min_49_md; 50 -> R.raw.min_50_md
        51 -> R.raw.min_51_md; 52 -> R.raw.min_52_md; 53 -> R.raw.min_53_md
        54 -> R.raw.min_54_md; 55 -> R.raw.min_55_md; 56 -> R.raw.min_56_md
        57 -> R.raw.min_57_md; 58 -> R.raw.min_58_md; else -> R.raw.min_59_md
    }

    // ── Timing tables (ms from track start) ──────────────────────────────────
    //
    // Indices: [0]=greet, [1]=loadMusic(unused—see switchToWeatherMusic),
    //          [2]=loadIts, [3]=playIts+loadHour, [4]=playHour+loadAmpm,
    //          [5]=playAmpm+loadMin, [6]=playMin+startMusic
    //
    // Values reverse-engineered from AlarmStart.java _weathertime[] array.

    private val EN_TIMINGS = mapOf(
        SUNNY         to intArrayOf(3150, 4900,  5150,  6150,  7400,  9150,  10650),
        PARTLY_CLOUDY to intArrayOf(2750, 4000,  4250,  5000,  6250,  7500,   9000),
        CLOUDY        to intArrayOf(3750, 5000,  5250,  6000,  7250,  8500,   9760),
        RAINY         to intArrayOf(4750, 6750,  7000,  7750,  9000, 10000,  11300),
        STORMY        to intArrayOf(3950, 5200,  5450,  6200,  7450,  8700,   9950),
        SNOWY         to intArrayOf(3000, 4260,  4500,  5250,  6500,  7750,   9000),
        FOGGY         to intArrayOf(4900, 6170,  6410,  7160,  8400,  9660,  10930),
    )

    private val ZH_TIMINGS = mapOf(
        SUNNY         to intArrayOf(3150, 4400,  6400,  7150,  7900,  9160, 10400),
        PARTLY_CLOUDY to intArrayOf(2680, 3930,  5930,  6680,  7430,  8710,  9680),
        CLOUDY        to intArrayOf(2420, 3670,  5670,  6420,  6920,  8170,  9420),
        RAINY         to intArrayOf(4200, 5450,  7450,  8200,  8700,  9980, 10940),
        STORMY        to intArrayOf(2980, 4230,  6230,  6980,  7480,  8740,  9980),
        SNOWY         to intArrayOf(2500, 3620,  5620,  6370,  6870,  8150,  9120),
        FOGGY         to intArrayOf(3420, 4670,  6670,  7420,  7920,  9190, 10390),
    )
}
