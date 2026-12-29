package `in`.bibipet.history

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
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

    val sections = listOf(
        "బీబీపేట్ చరిత్ర",
        "గ్రామ పూర్వీకులు",
        "దేవాలయాలు మరియు సంప్రదాయాలు",
        "తెలంగాణ వారసత్వం",
        "పాత ఫోటోలు మరియు పత్రాలు",
        "గ్రామ ప్రజల జ్ఞాపకాలు"
    )

    var selectedPage by remember {
        mutableStateOf<String?>(null)
    }

    MaterialTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = cream
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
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

                if (selectedPage == null) {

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

                        items(sections) { title ->

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedPage = title
                                    },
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

                } else {

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(18.dp)
                    ) {

                        Button(
                            onClick = {
                                selectedPage = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = darkBrown
                            )
                        ) {
                            Text("← వెనక్కి వెళ్లండి")
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = selectedPage!!,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = darkBrown
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        HorizontalDivider(
                            color = gold,
                            thickness = 2.dp
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = "ఈ విభాగానికి స్వాగతం!",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = darkBrown
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = "ఈ విభాగానికి సంబంధించిన చరిత్ర సమాచారం, " +
                                "పాత ఫోటోలు, పత్రాలు మరియు ఆధారాలను " +
                                "క్రమంగా సేకరించి ఇక్కడ చేర్చుతాము.",
                            fontSize = 16.sp,
                            color = darkBrown,
                            lineHeight = 26.sp
                        )
                    }
                }
            }
        }
    }
}
