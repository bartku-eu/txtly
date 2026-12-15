package com.txtly.app.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.txtly.app.util.FileIcon

@Composable
fun FileTypeIcon(
    name: String,
    isDirectory: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp
) {
    val spec = remember(name, isDirectory) { FileIcon.specFor(name, isDirectory) }
    Icon(
        painterResource(spec.iconRes),
        contentDescription = null,
        tint = spec.color,
        modifier = modifier.size(size)
    )
}
