package com.africapoa.hubi.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class FAQItem(
    val question: String,
    val answer: String,
    val category: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val faqItems = remember {
        listOf(
            FAQItem(
                question = "Jinsi ya kutumia programu?",
                answer = "Bofya kitufe cha 'Gundua' ili kuona watoa huduma. Chagua mtoa huduma unayempenda, bonyeza 'Weka Miadi', na ujaze fomu. Mtoa huduma atapokea ombi lako na kukujibu.",
                category = "Matumizi ya Msingi"
            ),
            FAQItem(
                question = "Je, ninaweza kufuta miadi?",
                answer = "Ndiyo, unaweza kufuta miadi kabla haijathibitishwa na mtoa huduma. Nenda kwenye 'Miadi Yangu', chagua miadi unayotaka, na ubofye kitufe cha 'Futa'.",
                category = "Miadi"
            ),
            FAQItem(
                question = "Malipo yanafanyaje?",
                answer = "Hubi inasaidia malipo kupitia M-Pesa, Tigopesa, na Airtel Money. Baada ya huduma kukamilika, utapokea ujumbe wa kulipa. Lipia moja kwa moja kwa mtoa huduma au tumia mfumo wetu wa malipo.",
                category = "Malipo"
            ),
            FAQItem(
                question = "Je, naweza kuwa mtoa huduma?",
                answer = "Ndiyo! Nenda kwenye 'Profili', bofya 'Kuwa Mtoa Huduma', na ujaze fomu. Timu yetu itakagua maombi yako na kukujibu ndani ya siku 2-3.",
                category = "Kuwa Mtoa Huduma"
            ),
            FAQItem(
                question = "Nani wanaweza kuona taarifa zangu?",
                answer = "Taarifa zako za kibinafsi ni salama. Watoa huduma wanaona jina na nambari yako tu wakati unapoweka miadi. Barua pepe na maelezo mengine yanabaki faragha.",
                category = "Faragha"
            ),
            FAQItem(
                question = "Nikipata tatizo, nimpigie nani?",
                answer = "Unaweza kuwasiliana nasi kupitia:\n• Barua pepe: info@hubi.co.tz\n• Simu: +255 123 456 789\n• Au tumia kifungu cha 'Wasiliana Nasi' kwenye programu",
                category = "Msaada"
            ),
            FAQItem(
                question = "Je, huduma za Hubi zinapatikana wapi?",
                answer = "Kwa sasa, Hubi inapatikana Dar es Salaam na miji mikubwa ya Tanzania. Tunatarajia kupanua huduma zetu kwa maeneo mengine hivi karibuni.",
                category = "Eneo"
            ),
            FAQItem(
                question = "Nini nitafanya ikiwa mtoa huduma hakufika?",
                answer = "Piga simu kwa mtoa huduma kupitia programu. Ikiwa hajibu, wasiliana na timu yetu ya msaada. Tutasaidia kutatua tatizo na kutafuta mtoa huduma mwingine ikiwa itahitajika.",
                category = "Miadi"
            ),
            FAQItem(
                question = "Je, naweza kutoa tathmini?",
                answer = "Ndiyo! Baada ya huduma kukamilika, utapokea arifa ya kutoa tathmini. Unaweza pia kwenda 'Miadi Yangu', chagua miadi iliyokamilika, na ubofye 'Toa Tathmini'.",
                category = "Tathmini"
            )
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Msaada & Maswali") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Rudi")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF2196F3),
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Contact Support Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFF2196F3)
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.HeadsetMic,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Je, unahitaji msaada?",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Timu yetu iko tayari kukusaidia. Wasiliana nasi kupitia simu, barua pepe, au ujumbe.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = { /* TODO: Open phone dialer */ },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF2196F3)
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Piga Simu")
                            }
                            OutlinedButton(
                                onClick = { /* TODO: Open email client */ },
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.weight(1f),
                                border = ButtonDefaults.outlinedButtonBorder.copy(
                                    brush = androidx.compose.ui.graphics.SolidColor(Color.White)
                                )
                            ) {
                                Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Barua Pepe")
                            }
                        }
                    }
                }
            }

            // FAQ Header
            item {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Maswali Yanayoulizwa Mara kwa Mara",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(8.dp))
            }

            // FAQ Items
            items(faqItems) { faqItem ->
                FAQCard(faqItem = faqItem)
            }

            // Additional Help
            item {
                Spacer(Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = Color(0xFFE3F2FD)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "💡",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                        Column {
                            Text(
                                text = "Hajajibiwa swali lako?",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF1976D2)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Wasiliana nasi moja kwa moja na tutakusaidia haraka iwezekanavyo.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF1976D2)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun FAQCard(faqItem: FAQItem) {
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFE3F2FD)
                    ) {
                        Text(
                            text = faqItem.category,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF1976D2)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = faqItem.question,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                }

                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Funga" else "Fungua",
                    tint = Color(0xFF2196F3)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = faqItem.answer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF424242)
                    )
                }
            }
        }
    }
}
