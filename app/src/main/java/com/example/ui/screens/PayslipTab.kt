package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MonthConfig
import com.example.data.model.MonthlySummary
import com.example.data.model.OvertimeEntry
import com.example.pdf.PayslipPdfGenerator
import com.example.ui.PayslipUiState
import com.example.util.BengaliFormatters
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

@Composable
fun PayslipTab(
    config: MonthConfig,
    summary: MonthlySummary,
    entries: List<OvertimeEntry>,
    payslipState: PayslipUiState,
    onSaveProfileAndGenerate: (employeeName: String, designation: String, updatedConfig: MonthConfig) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var employeeName by remember(config.monthKey, config.employeeName) {
        mutableStateOf(config.employeeName)
    }
    var designation by remember(config.monthKey, config.designation) {
        mutableStateOf(config.designation)
    }
    LaunchedEffect(config.employeeName, config.designation) {
        if (employeeName.isBlank() && config.employeeName.isNotBlank()) {
            employeeName = config.employeeName
        }
        if (designation.isBlank() && config.designation.isNotBlank()) {
            designation = config.designation
        }
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val file = payslipState.pdfFile
        if (uri != null && file != null && file.exists()) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(file).use { input ->
                        input.copyTo(out)
                    }
                }
                onShowMessage("PDF পে-স্লিপ সফলভাবে সেভ হয়েছে")
            } catch (_: Exception) {
                onShowMessage("PDF সেভ করতে সমস্যা হয়েছে")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Employee Details for Payslip
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "মাসিক বেতন স্লিপ জেনারেটর (${BengaliFormatters.getBengaliMonthTitle(config.monthKey)})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )

                OutlinedTextField(
                    value = employeeName,
                    onValueChange = { employeeName = it.take(80) },
                    label = { Text("কর্মচারীর নাম") },
                    placeholder = { Text("আপনার নাম লিখুন") },
                    leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = designation,
                    onValueChange = { designation = it.take(80) },
                    label = { Text("পদবি (ঐচ্ছিক)") },
                    placeholder = { Text("যেমন: অপারেটর / আয়রন ম্যান") },
                    leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // 2. Earnings Summary Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "বেতন ও বোনাসের বিবরণ",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                PayslipLine("মূল / মাসিক বেতন", BengaliFormatters.formatTaka(summary.baseSalary))
                PayslipLine(
                    "ওভারটাইম (${BengaliFormatters.formatHours(summary.totalOtHours)} ঘণ্টা × ${BengaliFormatters.formatInt(config.otRate)}৳)",
                    BengaliFormatters.formatTaka(summary.totalOtAmount)
                )
                PayslipLine(
                    "আয়রন ঝুঁকি (${BengaliFormatters.formatInt(summary.jhukiCount.toLong())} দিন)",
                    BengaliFormatters.formatTaka(summary.totalJhukiAmount)
                )
                PayslipLine(
                    "নাইট বিল (${BengaliFormatters.formatInt(summary.nightCount.toLong())} দিন)",
                    BengaliFormatters.formatTaka(summary.totalNightAmount)
                )
                PayslipLine(
                    "টিফিন বিল (${BengaliFormatters.formatInt(summary.tiffinCount.toLong())} দিন)",
                    BengaliFormatters.formatTaka(summary.totalTiffinAmount)
                )
                PayslipLine(
                    "হাজিরা বোনাস (${BengaliFormatters.formatInt(summary.bonusCount.toLong())} বার)",
                    BengaliFormatters.formatTaka(summary.totalBonusAmount)
                )
                PayslipLine(
                    "লাঞ্চ বিল (${BengaliFormatters.formatInt(summary.lunchCount.toLong())} দিন)",
                    BengaliFormatters.formatTaka(summary.totalLunchAmount)
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "সর্বমোট প্রদেয় বেতন",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = BengaliFormatters.formatTaka(summary.grandTotalSalary),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Button(
                    onClick = {
                        val updatedConfig = config.copy(
                            employeeName = employeeName.trim(),
                            designation = designation.trim(),
                        )
                        onSaveProfileAndGenerate(employeeName.trim(), designation.trim(), updatedConfig)
                    },
                    enabled = !payslipState.isGenerating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("generate_pdf_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    if (payslipState.isGenerating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("PDF তৈরি হচ্ছে…")
                    } else {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.generate_pdf_btn),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // 3. PDF Actions & Rendered A4 Preview
        val generatedFile = payslipState.pdfFile
        if (generatedFile != null && payslipState.previewPages.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        savePdfLauncher.launch("PaySlip_${config.monthKey}.pdf")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_pdf_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                    ),
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.save_pdf_btn))
                }

                OutlinedButton(
                    onClick = {
                        sharePayslipPdf(context, generatedFile, config.monthKey, onShowMessage)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("share_pdf_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.share_pdf_btn))
                }

                OutlinedButton(
                    onClick = {
                        printPayslipPdf(context, generatedFile, config.monthKey, onShowMessage)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("print_pdf_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.print_pdf_btn))
                }
            }

            Text(
                text = "PDF পে-স্লিপ প্রিভিউ (${BengaliFormatters.formatInt(payslipState.previewPages.size.toLong())} পৃষ্ঠা)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            payslipState.previewPages.forEachIndexed { index, bitmap ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "পে-স্লিপ পৃষ্ঠা ${index + 1}",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(bitmap.width.toFloat() / bitmap.height.toFloat())
                            .background(Color.White),
                    )
                }
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            ) {
                Text(
                    text = "উপরের \"PDF বেতন স্লিপ তৈরি করুন\" বাটনে ট্যাপ করলে মূল বেতন, ওভারটাইম ও বোনাসসহ সম্পূর্ণ PDF পে-স্লিপ প্রিভিউ দেখাবে।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun PayslipLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

private fun sharePayslipPdf(
    context: Context,
    file: File,
    monthKey: String,
    onShowMessage: (String) -> Unit,
) {
    try {
        val uri = PayslipPdfGenerator.getShareUri(context, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_SUBJECT,
                "বেতন স্লিপ - ${BengaliFormatters.getBengaliMonthTitle(monthKey)}"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "PDF পে-স্লিপ শেয়ার করুন"))
    } catch (_: Exception) {
        onShowMessage("শেয়ার করার অ্যাপ পাওয়া যায়নি")
    }
}

private fun printPayslipPdf(
    context: Context,
    file: File,
    monthKey: String,
    onShowMessage: (String) -> Unit,
) {
    try {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            onShowMessage("প্রিন্ট সেবা উপলব্ধ নয়")
            return
        }
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("PaySlip_$monthKey.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?,
            ) {
                if (cancellationSignal?.isCanceled == true || destination == null) {
                    callback?.onWriteCancelled()
                    return
                }
                try {
                    FileInputStream(file).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback?.onWriteFailed(e.message)
                }
            }
        }
        printManager.print("PaySlip_$monthKey", adapter, PrintAttributes.Builder().build())
    } catch (_: Exception) {
        onShowMessage("প্রিন্ট শুরু করা যায়নি")
    }
}
