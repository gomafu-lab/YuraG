package com.example.yurag.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.yurag.R

@Composable
fun ScreenFrame(
    background: Color = MaterialTheme.colorScheme.background,
    onBackground: Color = MaterialTheme.colorScheme.onBackground,
    content: @Composable BoxScope.() -> Unit,
) {
    Surface(Modifier.fillMaxSize(), color = background, contentColor = onBackground) {
        Box(
            Modifier
                .safeDrawingPadding()
                .padding(16.dp),
            content = content,
        )
    }
}

/** 揺れる車内でも押しやすいよう、高さ64dp以上のボタンにそろえる。 */
@Composable
fun LargeButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 64.dp),
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (primary) scheme.primaryContainer else scheme.secondaryContainer,
            contentColor = if (primary) scheme.onPrimaryContainer else scheme.onSecondaryContainer,
        ),
    ) {
        Text(text, textAlign = TextAlign.Center, style = MaterialTheme.typography.titleSmall)
    }
}

/** 見出し、本文、横並びのボタンだけの画面 */
@Composable
fun PromptScreen(
    title: String,
    body: @Composable () -> Unit,
    buttons: @Composable RowScope.() -> Unit,
) = ScreenFrame {
    Column(
        Modifier
            .align(Alignment.Center)
            .widthIn(max = 560.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        body()
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), content = buttons)
    }
}

@Composable
fun MessageScreen(message: String) = ScreenFrame {
    Text(message, Modifier.align(Alignment.Center), style = MaterialTheme.typography.bodyLarge)
}

@Composable
fun NoticeScreen(onAccept: () -> Unit) = PromptScreen(
    title = stringResource(R.string.notice_title),
    body = {
        Text(stringResource(R.string.notice_body), style = MaterialTheme.typography.titleMedium)
    },
    buttons = {
        LargeButton(
            stringResource(R.string.notice_ok), onAccept, Modifier.weight(1f), primary = true,
        )
    },
)
