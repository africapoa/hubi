package com.africapoa.hubi.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.africapoa.hubi.asQuantity
import com.africapoa.hubi.data.Purchase
import com.africapoa.hubi.toCash
import com.africapoa.fn.ds.JsonQ

@Composable
fun PurchaseScreen() {
    val data = JsonQ.fromIO(LocalContext.current.assets.open("data/hubi.json"))
    val mbezi    = data.getList("[?(@.shop_place=='Mbezi')]") { Purchase(it) }
    val kariakoo = data.getList("[?(@.shop_place=='Kariakoo')]") { Purchase(it) }

    Scaffold(
        topBar = { /* your TopAppBar code */ },
        containerColor = Color(0xFFF5F5F5)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            // Mbezi section
            stickyHeader {
                ShopHeader("Kimara Stop-Over")
            }
            items(
                count = mbezi.size,
//                key = { index -> mbezi[index].id }          // use stable keys if available
            ) { index ->
                ItemPurchase(mbezi[index])
            }

            // Kariakoo section
            stickyHeader {
                ShopHeader("Kariakoo")
            }
            items(
                count = kariakoo.size,
//                key = { idx -> kariakoo[idx].id }
            ) { idx ->
                ItemPurchase(kariakoo[idx])
            }
        }
    }
}

@Composable
fun ShopHeader(name: String) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer),
        tonalElevation = 4.dp
    ) {
        Text(
            text = name,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )
        ExpandableHeaderForm()
    }
}


@Composable
fun ItemPurchase(set: Purchase, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 8.dp),
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Item & unit price
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = set.item,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${set.price} Tsh/unit",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }

            // Quantity & total
            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
//                    text = "${set.quantity.asQuantity()} ${set.units}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.W500,
                    text = buildAnnotatedString {
                        append("${set.quantity.asQuantity()} ")
                        withStyle(style = SpanStyle(color = Color(0xFF85A595), fontWeight = FontWeight.Bold, fontSize = 12.sp)) {
                            append(set.units)
                        }
                    }
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Tsh: ${(set.quantity * set.price).toCash()}/=",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ExpandableHeaderForm() {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        // Header
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }  // toggles expansion
                .padding(8.dp),
            tonalElevation = 4.dp,
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Enter Details",
                    style = MaterialTheme.typography.titleMedium
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.rotate(if (expanded) 180f else 0f)
                )
            }
        }

        // Expandable form
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + expandVertically(),
            exit  = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = "",
                    onValueChange = { /* handle input */ },
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = "",
                    onValueChange = { /* handle input */ },
                    label = { Text("Quantity") },
                    modifier = Modifier.fillMaxWidth()
                )
                // Add more fields as needed...
            }
        }
    }
}
