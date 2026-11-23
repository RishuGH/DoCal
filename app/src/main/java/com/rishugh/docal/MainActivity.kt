package com.rishugh.docal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.rishugh.docal.ui.DoCalApp
import com.rishugh.docal.ui.theme.DoCalTheme
import com.rishugh.docal.viewmodel.TaskViewModel

class MainActivity : ComponentActivity() {
    private val taskViewModel: TaskViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Trigger ViewModel & background SharedPreferences loading BEFORE Compose runtime bootstrap
        // so task data is already in memory by the first composition frame (zero double-composition stutter).
        val vm = taskViewModel
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DoCalTheme {
                DoCalApp(viewModel = vm)
            }
        }
    }
}

@Preview(name = "Phone Portrait", showBackground = true, widthDp = 380, heightDp = 800)
@Composable
fun DoCalAppPhonePreview() {
    DoCalTheme {
        DoCalApp()
    }
}

@Preview(name = "Tablet Landscape", showBackground = true, widthDp = 840, heightDp = 480)
@Composable
fun DoCalAppPreview() {
    DoCalTheme {
        DoCalApp()
    }
}
