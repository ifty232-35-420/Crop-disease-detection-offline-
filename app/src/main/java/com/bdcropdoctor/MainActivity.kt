package com.bdcropdoctor

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.bdcropdoctor.ui.AppRoot
import com.bdcropdoctor.ui.theme.CropDoctorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CropDoctorTheme {
                AppRoot()
            }
        }
    }
}
