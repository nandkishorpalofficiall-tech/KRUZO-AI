package com.example.legal

data class LegalSection(
    val id: String,
    val title: String,
    val paragraphs: List<String>
)

data class LegalDocument(
    val title: String,
    val lastUpdated: String,
    val intro: String,
    val sections: List<LegalSection>
)
