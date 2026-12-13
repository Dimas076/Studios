package com.auvalys.music.core.feature

import android.content.Context
import androidx.media3.datasource.DataSource
import com.auvalys.music.AppGraph

interface PlayerPlugin {
    fun wrapDataSource(context: Context, graph: AppGraph, upstream: DataSource.Factory): DataSource.Factory = upstream
}

object Features {
    fun playerPlugins(): List<PlayerPlugin> = emptyList()
}
