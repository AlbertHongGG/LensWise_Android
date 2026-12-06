package com.lenswise.app.features.product.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.lenswise.app.core.image.SessionImageResolver
import com.lenswise.app.presentation.components.CapsulePageIndicator

/**
 * 沉浸式商品頂部背景多圖輪播展演組件 (ImmersiveBackground)。
 * 1. 雙軌統一抽象 (SessionImageResolver)：以非同步 File 物件驅動，串流開始第 0 毫秒即刻呈現。
 * 2. 多圖水平輪播 (HorizontalPager)：支援多角度拍攝照片左右滑動瀏覽。
 * 3. 共用膠囊動態分頁指示器 (CapsulePageIndicator)。
 */
@Composable
fun ImmersiveBackground(
    resolver: SessionImageResolver,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()

    if (!resolver.hasImages) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(if (isDark) Color(0xFF1E1E1E) else Color(0xFFE0E0E0))
        )
        return
    }

    val pageCount = resolver.count
    val pagerState = rememberPagerState(pageCount = { pageCount })

    Box(modifier = modifier.fillMaxSize()) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val imageFile = resolver.resolveFile(page)
            AsyncImage(
                model = imageFile,
                contentDescription = "商品照片 ${page + 1}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        CapsulePageIndicator(
            pageCount = pageCount,
            currentPage = pagerState.currentPage,
            withShadow = true,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 48.dp)
        )
    }
}
