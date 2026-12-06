package com.example.data

import android.content.Context
import com.example.R
import com.example.data.local.SessionDataStore
import com.example.data.repository.AdminRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.LibraryRepository
import com.example.data.service.AdMobTestGateway
import com.example.data.service.PdfEngine
import com.example.data.service.PlayBillingTestGateway
import com.google.firebase.firestore.FirebaseFirestore

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(
        appContext.getString(R.string.firestore_database_id)
    )
    val sessionDataStore = SessionDataStore(appContext)
    val pdfEngine = PdfEngine(appContext)

    private val adGateway = AdMobTestGateway(firestore)
    private val billingGateway = PlayBillingTestGateway(
        firestore = firestore,
        pdfEngine = pdfEngine
    )

    val authRepository = AuthRepository(
        appContext = appContext,
        firestore = firestore,
        sessionDataStore = sessionDataStore
    )

    val libraryRepository = LibraryRepository(
        firestore = firestore,
        pdfEngine = pdfEngine,
        adGateway = adGateway,
        billingGateway = billingGateway
    )

    val adminRepository = AdminRepository(
        firestore = firestore,
        pdfEngine = pdfEngine
    )

    val razorpayBridge = RazorpayBridge()
}

sealed class RazorpaySdkEvent {
    data class Success(val razorpayPaymentId: String) : RazorpaySdkEvent()
    data class Error(val code: Int, val message: String) : RazorpaySdkEvent()
}

class RazorpayBridge {
    private val _events = kotlinx.coroutines.flow.MutableSharedFlow<RazorpaySdkEvent>(extraBufferCapacity = 4)
    val events: kotlinx.coroutines.flow.SharedFlow<RazorpaySdkEvent> = _events

    fun emitSuccess(paymentId: String) {
        _events.tryEmit(RazorpaySdkEvent.Success(paymentId))
    }

    fun emitError(code: Int, message: String) {
        _events.tryEmit(RazorpaySdkEvent.Error(code, message))
    }
}
