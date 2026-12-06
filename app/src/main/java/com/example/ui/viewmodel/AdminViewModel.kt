package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdRewardEventItem
import com.example.data.model.AdminActivityLogItem
import com.example.data.model.BookItem
import com.example.data.model.CategoryItem
import com.example.data.model.HomeBannerSlide
import com.example.data.model.NotificationItem
import com.example.data.model.PaymentItem
import com.example.data.model.PlatformSettingsItem
import com.example.data.model.PurchaseItem
import com.example.data.model.ReadingSessionItem
import com.example.data.model.SubcategoryItem
import com.example.data.model.SupportTicketItem
import com.example.data.model.TicketStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.remote.StarterCatalogData
import com.example.data.repository.AdminRepository
import com.example.data.service.PdfValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AdminFeedbackState(
    val isBusy: Boolean = false,
    val message: String? = null,
    val error: String? = null
)

class AdminViewModel(
    private val actor: UserProfile,
    private val repository: AdminRepository
) : ViewModel() {

    val allBooks: StateFlow<List<BookItem>> = repository.observeAllBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allCategories: StateFlow<List<CategoryItem>> = repository.observeAllCategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSubcategories: StateFlow<List<SubcategoryItem>> = repository.observeAllSubcategories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHomeBanners: StateFlow<List<HomeBannerSlide>> = repository.observeAllHomeBanners()
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            StarterCatalogData.starterHomeBanners()
        )

    val allUsers: StateFlow<List<UserProfile>> = repository.observeAllUsers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPayments: StateFlow<List<PaymentItem>> = repository.observeAllPayments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPurchases: StateFlow<List<PurchaseItem>> = repository.observeAllPurchases()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSessions: StateFlow<List<ReadingSessionItem>> = repository.observeAllSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allRewardEvents: StateFlow<List<AdRewardEventItem>> = repository.observeAllRewardEvents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTickets: StateFlow<List<SupportTicketItem>> = repository.observeAllTickets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminLogs: StateFlow<List<AdminActivityLogItem>> = repository.observeAdminLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allNotifications: StateFlow<List<NotificationItem>> = repository.observeAllNotifications()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<PlatformSettingsItem> = repository.observeSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlatformSettingsItem())

    private val _feedback = MutableStateFlow(AdminFeedbackState())
    val feedback: StateFlow<AdminFeedbackState> = _feedback.asStateFlow()

    fun clearFeedback() {
        _feedback.value = AdminFeedbackState()
    }

    fun validatePdfUri(uri: Uri, onResult: (PdfValidationResult) -> Unit) {
        viewModelScope.launch {
            onResult(repository.validateUploadedPdf(uri))
        }
    }

    fun formatBytes(bytes: Long): String = repository.formatBytes(bytes)

    fun saveBook(book: BookItem, isNew: Boolean, onSuccess: () -> Unit = {}) {
        runAdminTask("Saved ${book.title}", onSuccess) {
            repository.saveBook(actor, book, isNew)
        }
    }

    fun toggleBookPublish(book: BookItem) {
        runAdminTask("Updated publication status for ${book.title}") {
            repository.toggleBookPublish(actor, book)
        }
    }

    fun deleteBook(book: BookItem) {
        runAdminTask("Deleted ${book.title}") {
            repository.deleteBook(actor, book)
        }
    }

    fun saveCategory(category: CategoryItem) {
        runAdminTask("Saved category ${category.name}") {
            repository.saveCategory(actor, category)
        }
    }

    fun deleteCategory(category: CategoryItem) {
        runAdminTask("Deleted category ${category.name}") {
            repository.deleteCategory(actor, category)
        }
    }

    fun saveSubcategory(subcategory: SubcategoryItem) {
        runAdminTask("Saved subcategory ${subcategory.name}") {
            repository.saveSubcategory(actor, subcategory)
        }
    }

    fun deleteSubcategory(subcategory: SubcategoryItem) {
        runAdminTask("Deleted subcategory ${subcategory.name}") {
            repository.deleteSubcategory(actor, subcategory)
        }
    }

    fun saveHomeBanner(slide: HomeBannerSlide) {
        runAdminTask("Saved home slider image") {
            repository.saveHomeBanner(actor, slide)
        }
    }

    fun toggleHomeBannerActive(slide: HomeBannerSlide) {
        runAdminTask(if (slide.active) "Slider image hidden" else "Slider image activated") {
            repository.toggleHomeBannerActive(actor, slide)
        }
    }

    fun deleteHomeBanner(slide: HomeBannerSlide) {
        runAdminTask("Deleted slider image") {
            repository.deleteHomeBanner(actor, slide)
        }
    }

    fun toggleUserSuspended(target: UserProfile) {
        runAdminTask("Updated account status for ${target.fullName}") {
            repository.toggleUserSuspended(actor, target)
        }
    }

    fun changeUserRole(target: UserProfile, role: UserRole) {
        runAdminTask("Updated role for ${target.fullName}") {
            repository.setUserRole(actor, target, role)
        }
    }

    fun updateSettings(newSettings: PlatformSettingsItem) {
        runAdminTask("Platform & ad settings saved") {
            repository.updateSettings(actor, newSettings)
        }
    }

    fun processRefund(payment: PaymentItem) {
        runAdminTask("Refund issued for ${payment.receiptNumber}") {
            repository.processRefund(actor, payment)
        }
    }

    fun sendBroadcast(title: String, message: String, tag: String, onSuccess: () -> Unit = {}) {
        runAdminTask("Notification broadcasted to students", onSuccess) {
            repository.sendBroadcastNotification(actor, title, message, tag)
        }
    }

    fun resolveTicket(ticket: SupportTicketItem, status: TicketStatus, reply: String) {
        runAdminTask("Updated ticket ${ticket.subject}") {
            repository.resolveTicket(actor, ticket, status, reply)
        }
    }

    fun generateCsvReport(): String = repository.buildTransactionsCsv(allPayments.value)

    private fun runAdminTask(
        successMsg: String,
        onSuccess: () -> Unit = {},
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            _feedback.value = AdminFeedbackState(isBusy = true)
            val result = block()
            result.fold(
                onSuccess = {
                    _feedback.value = AdminFeedbackState(isBusy = false, message = successMsg)
                    onSuccess()
                },
                onFailure = { err ->
                    _feedback.value = AdminFeedbackState(
                        isBusy = false,
                        error = err.localizedMessage ?: "Admin operation failed."
                    )
                }
            )
        }
    }

    class Factory(
        private val actor: UserProfile,
        private val repository: AdminRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AdminViewModel(actor, repository) as T
    }
}
