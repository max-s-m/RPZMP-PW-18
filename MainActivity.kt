package com.example.pw18

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.pw18.ui.LevelSelector
import com.example.pw18.ui.NotifyLevel1
import com.example.pw18.ui.NotifyLevel2
import com.example.pw18.ui.NotifyLevel3

private val AlertIndigoPalette = lightColorScheme(
    primary = Color(0xFF283593),
    secondary = Color(0xFFC62828),
    secondaryContainer = Color(0xFFE8EAF6)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = AlertIndigoPalette) {
                var selectedLevel by remember { mutableStateOf(ComplexityLevel.BASIC) }
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column {
                        LevelSelector(selected = selectedLevel, onSelect = { selectedLevel = it })
                        when (selectedLevel) {
                            ComplexityLevel.BASIC -> NotifyLevel1()
                            ComplexityLevel.MEDIUM -> NotifyLevel2()
                            ComplexityLevel.ADVANCED -> NotifyLevel3()
                        }
                    }
                }
            }
        }
    }
}