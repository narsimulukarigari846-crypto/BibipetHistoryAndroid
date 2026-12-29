package `in`.bibipet.history

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            BibipetHistoryApp()
        }
    }
}

@Composable
fun BibipetHistoryApp() {
    val darkBrown = Color(0xFF21150F)
    val gold = Color(0xFFC9A45C)
    val cream = Color(0xFFFFF8E8)

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = cream
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(cream)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(darkBrown)
                        .padding(22.dp)
                ) {
                    Text(
                        text = "BIBIPET HISTORY",
                        color = gold,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "బీబీపేట్ చరిత్ర – మన ఊరి వారసత్వం",
                        color = Color.White,
                        fontSize = 16.sp
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Text(
                            text = "మన చరిత్రను తెలుసుకుందాం",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = darkBrown
                        )
                    }

                    items(
                        listOf(
                            "బీబీపేట్ చరిత్ర",
                            "గ్రామ పూర్వీకులు",
                            "దేవాలయాలు మరియు సంప్రదాయాలు",
                            "తెలంగాణ వారసత్వం",
                            "పాత ఫోటోలు మరియు పత్రాలు",
                            "గ్రామ ప్రజల జ్ఞాపకాలు"
                        )
                    ) { title ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = Color.White
                            ),
                            elevation = CardDefaults.cardElevation(
                                defaultElevation = 3.dp
                            )
                        ) {
                            Text(
                                text = title,
                                modifier = Modifier.padding(20.dp),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                                color = darkBrown
                            )
                        }
                    }
                }
            }
        }
    }
}
