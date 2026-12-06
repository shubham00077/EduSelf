package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.data.AppContainer
import com.example.ui.StudyShelfApp
import com.razorpay.PaymentData
import com.razorpay.PaymentResultWithDataListener

class MainActivity : ComponentActivity(), PaymentResultWithDataListener {
    private val appContainer by lazy { AppContainer(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            StudyShelfApp(container = appContainer)
        }
    }

    override fun onPaymentSuccess(razorpayPaymentId: String?, paymentData: PaymentData?) {
        appContainer.razorpayBridge.emitSuccess(
            razorpayPaymentId ?: paymentData?.paymentId.orEmpty()
        )
    }

    override fun onPaymentError(code: Int, response: String?, paymentData: PaymentData?) {
        val cleanMsg = response?.takeIf { it.isNotBlank() } ?: "Razorpay checkout cancelled or declined."
        appContainer.razorpayBridge.emitError(code, cleanMsg)
    }
}
