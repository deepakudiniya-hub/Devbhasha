package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R

/**
 * Brand Logo component for Dev Bhasha.
 */
@Composable
fun DevLogoIcon(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    showGlow: Boolean = false,
    elevation: Dp = 2.dp,
    useDevanagariChar: Boolean = true
) {
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(percent = 24),
        color = Color.White,
        shadowElevation = elevation
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_devbhasha_new_logo),
                contentDescription = stringResource(R.string.brand_logo_cd),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
