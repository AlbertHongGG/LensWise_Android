package com.lenswise.app.presentation.navigation.model

import android.os.Parcelable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.Saver
import kotlinx.parcelize.Parcelize
import java.util.UUID

/**
 * 導航堆疊中的單一實例條目 (NavEntry)。
 * 以全域唯一的 [id] 錨定 Compose Composition 身分與 SaveableStateHolder 狀態槽，
 * 徹底將「路由目的地與參數」([AppRoute]) 與「堆疊實例生命週期」解耦。
 */
@Immutable
@Parcelize
data class NavEntry(
    val id: String = UUID.randomUUID().toString(),
    val route: AppRoute
) : Parcelable

/**
 * 支援 rememberSaveable 的 NavEntry 列表序列化器。
 */
val NavEntryListSaver: Saver<List<NavEntry>, ArrayList<NavEntry>> = Saver(
    save = { list -> ArrayList(list) },
    restore = { list -> list.ifEmpty { listOf(NavEntry(route = AppRoute.Scanner)) } }
)
