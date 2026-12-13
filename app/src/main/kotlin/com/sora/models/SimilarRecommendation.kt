package com.sora.models

import com.mochyy.mochymusic.module.catalog.CatalogItem
import com.sora.db.entities.LocalItem

data class SimilarRecommendation(
    val title: LocalItem,
    val items: List<CatalogItem>,
)
