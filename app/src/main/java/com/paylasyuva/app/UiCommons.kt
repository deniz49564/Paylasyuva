
package com.paylasyuva.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

@Composable
fun GradientBackground(content: @Composable () -> Unit){
    Box(
        modifier = Modifier
            .background(
                Brush.verticalGradient(
                    0f to Color(0xFFFFF1E9),
                    1f to Color(0xFFFFE8F0)
                )
            )
            .fillMaxSize()
    ){
        content()
    }
}
