package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.AppStrings.pick
import com.example.ui.components.common.BayanCard
import com.example.ui.components.common.BayanPrimaryButton
import com.example.ui.theme.BayanDimens

private const val UpdatesUrl = "https://t.me/bayankeys"

@Composable
fun AboutScreen(
    isAr: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(
        modifier = modifier.fillMaxSize().padding(BayanDimens.spacingLg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(top = BayanDimens.spacingMd)
        )
        Spacer(Modifier.height(BayanDimens.spacingSm))
        Text(
            text = pick(isAr, "حول التطبيق", "About"),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(BayanDimens.spacingLg))
        BayanCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = pick(isAr, "هذا التطبيق من إعداد", "This app was created by"),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "عبدالحق",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(BayanDimens.spacingSm))
            Text(
                text = pick(isAr, "لتلقي التحديثات", "For updates"),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            BayanPrimaryButton(
                text = "t.me/bayankeys",
                onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(UpdatesUrl))) },
                icon = Icons.Rounded.OpenInNew,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
