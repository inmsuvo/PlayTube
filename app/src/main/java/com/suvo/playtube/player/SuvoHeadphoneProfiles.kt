package com.suvo.playtube.player

/**
 * Curated on-device AutoEq-style 12-band headphone frequency correction curves
 * matching EqAudioProcessor.BAND_FREQS (31..16000 Hz).
 */
data class HeadphoneCorrectionProfile(
    val id: String,
    val name: String,
    val bandsDb: FloatArray
)

object SuvoHeadphoneProfiles {
    val all: List<HeadphoneCorrectionProfile> = listOf(
        HeadphoneCorrectionProfile("off", "Off (Flat)", floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
        HeadphoneCorrectionProfile("sony_xm5", "Sony WH-1000XM5", floatArrayOf(-1.5f, -3.0f, -3.5f, -2.0f, 0.5f, 1.5f, 2.5f, 1.0f, -1.0f, 1.5f, 2.0f, 1.0f)),
        HeadphoneCorrectionProfile("sony_xm4", "Sony WH-1000XM4", floatArrayOf(-2.0f, -4.0f, -4.5f, -2.5f, 0.0f, 1.0f, 2.5f, 2.0f, -0.5f, 1.5f, 2.5f, 1.5f)),
        HeadphoneCorrectionProfile("airpods_pro2", "AirPods Pro 2", floatArrayOf(0.5f, 0.0f, -1.0f, -1.5f, -0.5f, 0.5f, 1.5f, 0.5f, -1.5f, 1.0f, 1.5f, 0.5f)),
        HeadphoneCorrectionProfile("buds2_pro", "Galaxy Buds2 Pro", floatArrayOf(0.0f, -0.5f, -1.0f, -0.5f, 0.5f, 0.5f, 1.0f, -1.0f, -2.5f, -1.5f, 0.5f, 0.0f)),
        HeadphoneCorrectionProfile("oneplus_buds_pro2", "OnePlus Buds Pro 2", floatArrayOf(-1.5f, -2.5f, -2.0f, -1.0f, 1.0f, 1.5f, 2.0f, 0.5f, -1.5f, 0.5f, 1.0f, 0.5f)),
        HeadphoneCorrectionProfile("nothing_ear2", "Nothing Ear (2)", floatArrayOf(-1.0f, -2.0f, -1.5f, -0.5f, 1.0f, 1.5f, 1.5f, -0.5f, -2.0f, 0.5f, 1.5f, 1.0f)),
        HeadphoneCorrectionProfile("hd650", "Sennheiser HD 650", floatArrayOf(4.5f, 3.0f, 0.5f, -1.5f, -1.0f, 0.0f, 0.5f, 1.5f, 2.0f, 1.5f, 2.0f, 2.5f)),
        HeadphoneCorrectionProfile("m50x", "Audio-Technica M50x", floatArrayOf(-0.5f, -2.0f, -2.5f, -1.0f, 1.5f, 1.5f, 1.0f, -1.5f, -2.0f, 0.5f, 1.0f, 0.0f)),
        HeadphoneCorrectionProfile("chu2", "Moondrop Chu II", floatArrayOf(1.0f, 0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.0f, -1.0f, -1.5f, 0.5f, 1.0f, 0.5f)),
        HeadphoneCorrectionProfile("kz_zsn", "KZ ZSN Pro X", floatArrayOf(-1.0f, -2.5f, -2.0f, -0.5f, 1.5f, 2.0f, 1.0f, -2.5f, -4.0f, -2.0f, 0.5f, 0.0f)),
        HeadphoneCorrectionProfile("bose_qc_ultra", "Bose QC Ultra", floatArrayOf(-1.0f, -2.5f, -2.0f, -1.0f, 0.5f, 1.5f, 2.0f, 1.0f, -1.0f, 1.0f, 1.5f, 1.0f)),
        HeadphoneCorrectionProfile("jbl_760", "JBL Tune 760NC", floatArrayOf(-1.0f, -2.0f, -2.5f, -1.5f, 0.5f, 1.5f, 2.0f, 0.5f, -1.5f, 1.0f, 1.5f, 1.0f))
    )

    fun byId(id: String): HeadphoneCorrectionProfile {
        return all.firstOrNull { it.id == id } ?: all.first()
    }
}
