package com.example.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class DesignCategory(val label: String) {
    EVENING_GOWNS("Evening Gowns"),
    FESTIVE_ANARKALI("Festive & Anarkali"),
    SAREE_BLOUSES("Saree Blouses"),
    KURTIS_COORDS("Kurtis & Co-ords");

    companion object {
        fun fromRaw(raw: String?): DesignCategory =
            entries.firstOrNull { it.name == raw } ?: EVENING_GOWNS
    }
}

enum class AppointmentType(val label: String, val subtitle: String) {
    NEW_STITCHING("New Dress Stitching", "Fabric consultation & full custom tailoring"),
    MEASUREMENT("Measurement Session", "Precision body measurements at the atelier"),
    TRIAL_FITTING("Trial & Fitting", "First or final garment fitting check"),
    ALTERATION("Alteration & Restyle", "Refit, hem adjustment, or blouse resizing");

    companion object {
        fun fromRaw(raw: String?): AppointmentType =
            entries.firstOrNull { it.name == raw } ?: NEW_STITCHING
    }
}

enum class AppointmentStatus(val label: String) {
    CONFIRMED("Confirmed"),
    IN_STITCHING("In Stitching"),
    READY_FOR_TRIAL("Ready for Trial"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    val isTerminal: Boolean
        get() = this == COMPLETED || this == CANCELLED

    companion object {
        fun fromRaw(raw: String?): AppointmentStatus =
            entries.firstOrNull { it.name == raw } ?: CONFIRMED
    }
}

enum class MeasurementUnit(val label: String, val shortLabel: String) {
    INCHES("Inches (in)", "in"),
    CM("Centimeters (cm)", "cm");

    companion object {
        fun fromRaw(raw: String?): MeasurementUnit =
            entries.firstOrNull { it.name == raw } ?: INCHES
    }
}

enum class FitPreference(val label: String, val description: String) {
    SNUG("Tailored Snug", "Close sculpted silhouette for blouses & gowns"),
    REGULAR("Classic Regular", "Balanced comfort ease for daily & festive wear"),
    RELAXED("Breezy Relaxed", "Extra breathing room for summer kurtis & A-line");

    companion object {
        fun fromRaw(raw: String?): FitPreference =
            entries.firstOrNull { it.name == raw } ?: REGULAR
    }
}

data class DressDesign(
    val id: String,
    val title: String,
    val category: DesignCategory,
    val subtitle: String,
    val description: String,
    val basePriceLabel: String,
    val turnaroundDays: String,
    @DrawableRes val imageRes: Int,
    val defaultFabric: String,
    val fabricOptions: List<String>,
    val defaultNeckline: String,
    val necklineOptions: List<String>,
    val defaultSleeve: String,
    val sleeveOptions: List<String>,
    val highlights: List<String>
)

object LadiesDesignCatalog {
    val designs: List<DressDesign> = listOf(
        DressDesign(
            id = "rose_silk_gown",
            title = "Rose Champagne Silk Gown",
            category = DesignCategory.EVENING_GOWNS,
            subtitle = "Pleated bodice & flowing A-line drape",
            description = "Floor-sweeping ladies evening gown with hand-pleated crossover bodice, internal boning option, and soft satin lining tailored to your posture.",
            basePriceLabel = "$145 stitching",
            turnaroundDays = "7–10 days",
            imageRes = R.drawable.img_design_gown,
            defaultFabric = "Pure Mulberry Silk",
            fabricOptions = listOf("Pure Mulberry Silk", "Satin Crepe", "Georgette", "Customer's Own Fabric"),
            defaultNeckline = "Off-Shoulder Sweetheart",
            necklineOptions = listOf("Off-Shoulder Sweetheart", "Deep V-Neck", "Square Corset", "Boat Neck"),
            defaultSleeve = "Draped Cap Sleeve",
            sleeveOptions = listOf("Draped Cap Sleeve", "Sleeveless", "Sheer Bishop Sleeve", "Fitted 3/4 Sleeve"),
            highlights = listOf("Full breathable lining", "Concealed side/back zip", "Custom hem flare")
        ),
        DressDesign(
            id = "dusty_rose_anarkali",
            title = "Zari Embroidered Silk Anarkali",
            category = DesignCategory.FESTIVE_ANARKALI,
            subtitle = "16-kali flare with antique gold border",
            description = "Graceful floor-length Anarkali tailored with precision kalis for effortless twirl, structured bodice, and cushioned neckline finishing.",
            basePriceLabel = "$120 stitching",
            turnaroundDays = "6–8 days",
            imageRes = R.drawable.img_design_anarkali,
            defaultFabric = "Handloom Tussar Silk",
            fabricOptions = listOf("Handloom Tussar Silk", "Chanderi Silk", "Raw Silk", "Customer's Own Fabric"),
            defaultNeckline = "Round Jewel Neck",
            necklineOptions = listOf("Round Jewel Neck", "Keyhole Potli", "Sweetheart", "Princess Boat"),
            defaultSleeve = "Full Churidar Sleeve",
            sleeveOptions = listOf("Full Churidar Sleeve", "3/4 Embroidered Cuff", "Elbow Length", "Cap Sleeve"),
            highlights = listOf("16-panel flared skirt", "Soft mulmul lining", "Matching potli buttons")
        ),
        DressDesign(
            id = "sage_chanderi_kurti",
            title = "Ivory & Sage Chanderi Kurti Set",
            category = DesignCategory.KURTIS_COORDS,
            subtitle = "Straight-cut kurta with tapered trousers",
            description = "Refined daytime ladies kurti with delicate notch placket, breathable cotton-silk lining, and bespoke straight-fit cigarette pants with side pocket.",
            basePriceLabel = "$65 stitching",
            turnaroundDays = "4–5 days",
            imageRes = R.drawable.img_design_kurti,
            defaultFabric = "Cotton Chanderi",
            fabricOptions = listOf("Cotton Chanderi", "Linen Silk", "Mulmul Cotton", "Customer's Own Fabric"),
            defaultNeckline = "Notch Collar V-Neck",
            necklineOptions = listOf("Notch Collar V-Neck", "Mandarin Collar", "Classic Round", "Square Neck"),
            defaultSleeve = "3/4 Tailored Sleeve",
            sleeveOptions = listOf("3/4 Tailored Sleeve", "Bell Cuff Sleeve", "Short Cap Sleeve", "Full Sleeve"),
            highlights = listOf("Hidden trouser pockets", "French-seam finish", "Comfort side slits")
        ),
        DressDesign(
            id = "embroidered_saree_blouse",
            title = "Princess-Cut Designer Saree Blouse",
            category = DesignCategory.SAREE_BLOUSES,
            subtitle = "Sculpted fit with dori tie-back",
            description = "Precision-contoured ladies saree blouse engineered for zero shoulder slip, optional padded cups, and delicate piped neckline & back dori.",
            basePriceLabel = "$48 stitching",
            turnaroundDays = "3–4 days",
            imageRes = R.drawable.img_design_kurti,
            defaultFabric = "Brocade Raw Silk",
            fabricOptions = listOf("Brocade Raw Silk", "Pure Kanjeevaram Silk", "Velvet", "Customer's Own Fabric"),
            defaultNeckline = "Deep U-Back & Sweetheart",
            necklineOptions = listOf("Deep U-Back & Sweetheart", "High Boat Neck", "Leaf Cutout Back", "Classic Scoop"),
            defaultSleeve = "Elbow Zari Border",
            sleeveOptions = listOf("Elbow Zari Border", "Puff Vintage Sleeve", "Sleeveless", "Cap Sleeve"),
            highlights = listOf("Optional built-in cups", "Zero-slip shoulder lock", "Hand-stitched hooks")
        ),
        DressDesign(
            id = "velvet_lehenga_choli",
            title = "Bridal Velvet Lehenga & Choli",
            category = DesignCategory.FESTIVE_ANARKALI,
            subtitle = "Structured choli & can-can layered skirt",
            description = "Custom bridal & reception lehenga ensemble featuring detachable can-can volume skirt, sculpted choli, and double-drape dupatta finishing.",
            basePriceLabel = "$180 stitching",
            turnaroundDays = "10–14 days",
            imageRes = R.drawable.img_design_anarkali,
            defaultFabric = "Micro Silk Velvet",
            fabricOptions = listOf("Micro Silk Velvet", "Banarasi Brocade", "Raw Silk", "Customer's Own Fabric"),
            defaultNeckline = "Sculpted Sweetheart",
            necklineOptions = listOf("Sculpted Sweetheart", "Square Regal", "High Illusion Neck", "Plunge V-Neck"),
            defaultSleeve = "Fitted Half Sleeve",
            sleeveOptions = listOf("Fitted Half Sleeve", "Full Fitted Sleeve", "Cold Shoulder", "Sleeveless"),
            highlights = listOf("Detachable can-can skirt", "Satin waist drawstring", "Tassel latkan finish")
        ),
        DressDesign(
            id = "satin_wrap_cocktail",
            title = "Draped Satin Cocktail Midi",
            category = DesignCategory.EVENING_GOWNS,
            subtitle = "Bias-cut waist wrap with slit detail",
            description = "Modern ladies cocktail dress cut on the bias for fluid movement, featuring an adjustable waist drape and softly flared tulip hem.",
            basePriceLabel = "$110 stitching",
            turnaroundDays = "5–7 days",
            imageRes = R.drawable.img_design_gown,
            defaultFabric = "Silk Charmeuse Satin",
            fabricOptions = listOf("Silk Charmeuse Satin", "Matte Crepe", "Organza Overlay", "Customer's Own Fabric"),
            defaultNeckline = "Cowl Neckline",
            necklineOptions = listOf("Cowl Neckline", "Wrap V-Neck", "Asymmetric One-Shoulder", "Halter Neck"),
            defaultSleeve = "Flutter Sleeve",
            sleeveOptions = listOf("Flutter Sleeve", "Sleeveless", "Sheer Long Sleeve", "Cap Sleeve"),
            highlights = listOf("Bias-cut fluid drape", "Anti-static silk lining", "Custom slit height")
        )
    )

    fun findById(id: String?): DressDesign? = designs.firstOrNull { it.id == id }
}

@Keep
@IgnoreExtraProperties
data class SavedDesign(
    @DocumentId val id: String = "",
    val userId: String = "",
    val designId: String = "",
    val designTitle: String = "",
    val category: String = DesignCategory.EVENING_GOWNS.name,
    val fabricChoice: String = "",
    val neckline: String = "",
    val sleeveStyle: String = "",
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: DesignCategory
        get() = DesignCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class Appointment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val appointmentType: String = AppointmentType.NEW_STITCHING.name,
    val designId: String? = null,
    val designTitle: String? = null,
    val customizationSummary: String? = null,
    val measurementProfileId: String? = null,
    val measurementProfileName: String? = null,
    val scheduledDate: String = "",
    val timeSlot: String = "",
    val status: String = AppointmentStatus.CONFIRMED.name,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: AppointmentType
        get() = AppointmentType.fromRaw(appointmentType)

    val statusEnum: AppointmentStatus
        get() = AppointmentStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class MeasurementProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val profileName: String = "",
    val unit: String = MeasurementUnit.INCHES.name,
    val bust: Double = 0.0,
    val underbust: Double = 0.0,
    val waist: Double = 0.0,
    val hip: Double = 0.0,
    val shoulder: Double = 0.0,
    val armhole: Double = 0.0,
    val sleeveLength: Double = 0.0,
    val bicep: Double = 0.0,
    val blouseLength: Double = 0.0,
    val dressLength: Double = 0.0,
    val frontNeckDepth: Double = 0.0,
    val backNeckDepth: Double = 0.0,
    val inseam: Double = 0.0,
    val fitPreference: String = FitPreference.REGULAR.name,
    val notes: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val unitEnum: MeasurementUnit
        get() = MeasurementUnit.fromRaw(unit)

    val fitPreferenceEnum: FitPreference
        get() = FitPreference.fromRaw(fitPreference)
}
