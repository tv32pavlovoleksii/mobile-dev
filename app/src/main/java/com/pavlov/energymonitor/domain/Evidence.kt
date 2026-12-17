package com.pavlov.energymonitor.domain

/** ПЗ 23: тип доданого медіафайлу — фото лічильника чи документ (рахунок, акт). */
enum class EvidenceType { PHOTO, DOCUMENT }

/**
 * ПЗ 23: доказ показника — фотографія лічильника або скан документа, прикріплені
 * користувачем до журналу споживання. [uriString] зберігається як рядок (а не `android.net.Uri`),
 * щоб доменний клас лишався Android-незалежним.
 */
data class Evidence(
    val uriString: String,
    val type: EvidenceType,
    val displayName: String,
    val addedAtMs: Long,
)
