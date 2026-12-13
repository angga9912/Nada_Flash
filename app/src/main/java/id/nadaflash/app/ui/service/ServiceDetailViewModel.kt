package id.nadaflash.app.ui.service

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import id.nadaflash.app.data.local.entity.PaymentEntity
import id.nadaflash.app.data.local.entity.ServiceLogEntity
import id.nadaflash.app.data.local.entity.ServicePartEntity
import id.nadaflash.app.data.local.entity.ServicePhotoEntity
import id.nadaflash.app.data.local.entity.SparepartEntity
import id.nadaflash.app.data.local.relation.ServiceOrderDetail
import id.nadaflash.app.data.print.ThermalPrintService
import id.nadaflash.app.data.repository.MessageTemplateRepository
import id.nadaflash.app.data.repository.PaymentRepository
import id.nadaflash.app.data.repository.ServiceDetailRepository
import id.nadaflash.app.data.repository.ServicePartRepository
import id.nadaflash.app.data.repository.ServiceRepository
import id.nadaflash.app.data.repository.ShopProfileRepository
import id.nadaflash.app.data.repository.SparepartRepository
import id.nadaflash.app.data.receipt.ReceiptExporter
import id.nadaflash.app.data.storage.PhotoStorage
import id.nadaflash.app.domain.message.WhatsAppTemplates
import id.nadaflash.app.domain.model.BillingInput
import id.nadaflash.app.domain.model.PaymentMethod
import id.nadaflash.app.domain.model.PaymentType
import id.nadaflash.app.domain.model.ServiceStatus
import id.nadaflash.app.domain.print.PrintException
import id.nadaflash.app.domain.print.PrintFailure
import id.nadaflash.app.domain.receipt.ReceiptBuilder
import id.nadaflash.app.domain.receipt.ReceiptFormat
import id.nadaflash.app.domain.receipt.ReceiptKind
import id.nadaflash.app.security.SecretCipher
import id.nadaflash.app.ui.navigation.Routes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

@HiltViewModel
class ServiceDetailViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val serviceRepository: ServiceRepository,
    private val detailRepository: ServiceDetailRepository,
    private val templateRepository: MessageTemplateRepository,
    private val partRepository: ServicePartRepository,
    private val paymentRepository: PaymentRepository,
    private val sparepartRepository: SparepartRepository,
    private val shopProfileRepository: ShopProfileRepository,
    private val receiptExporter: ReceiptExporter,
    private val printService: ThermalPrintService,
    private val photoStorage: PhotoStorage,
    private val cipher: SecretCipher
) : ViewModel() {

    private val serviceId: Long = checkNotNull(savedStateHandle.get<Long>(Routes.ARG_SERVICE_ID))

    /** Bagian keadaan yang hanya hidup di layar ini (bukan dari database). */
    private data class Local(
        val defaultWarrantyDays: Int = 0,
        val isBusy: Boolean = false,
        val screenLock: ScreenLockView = ScreenLockView.Hidden,
        val whatsApp: WhatsAppDraft? = null
    )

    private val local = MutableStateFlow(Local())

    val uiState: StateFlow<ServiceDetailUiState> = combine(
        serviceRepository.observeDetail(serviceId),
        local
    ) { detail, state ->
        ServiceDetailUiState(
            isLoading = false,
            detail = detail,
            logs = detail?.logs.orEmpty()
                .sortedWith(compareByDescending<ServiceLogEntity> { it.createdAt }.thenByDescending { it.id }),
            photos = detail?.photos.orEmpty()
                .sortedWith(compareBy<ServicePhotoEntity> { it.createdAt }.thenBy { it.id }),
            parts = detail?.parts.orEmpty()
                .sortedWith(compareBy<ServicePartEntity> { it.createdAt }.thenBy { it.id }),
            payments = detail?.payments.orEmpty()
                .sortedWith(compareBy<PaymentEntity> { it.paidAt }.thenBy { it.id }),
            defaultWarrantyDays = state.defaultWarrantyDays,
            isBusy = state.isBusy,
            screenLock = state.screenLock,
            whatsApp = state.whatsApp
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ServiceDetailUiState())

    private val eventChannel = Channel<ServiceDetailEvent>(Channel.BUFFERED)
    val events: Flow<ServiceDetailEvent> = eventChannel.receiveAsFlow()

    init {
        viewModelScope.launch {
            val days = runCatching { detailRepository.defaultWarrantyDays() }.getOrDefault(0)
            local.update { it.copy(defaultWarrantyDays = days) }
        }
    }

    // ---------- Status, catatan, biaya ----------

    fun changeStatus(newStatus: ServiceStatus, note: String, billing: BillingInput?) {
        runBusy {
            detailRepository.changeStatus(serviceId, newStatus, note, billing)
            eventChannel.send(ServiceDetailEvent.StatusChanged(newStatus))
        }
    }

    fun addNote(note: String) {
        runBusy {
            detailRepository.addNote(serviceId, note)
            eventChannel.send(ServiceDetailEvent.Message("Catatan disimpan."))
        }
    }

    fun updateBilling(billing: BillingInput) {
        runBusy {
            detailRepository.updateBilling(serviceId, billing)
            eventChannel.send(ServiceDetailEvent.Message("Biaya dan garansi disimpan."))
        }
    }

    // ---------- Sparepart ----------

    /** Pilihan sparepart aktif untuk dialog pasang (kosong = semua, dibatasi jumlahnya). */
    suspend fun searchSpareparts(query: String): List<SparepartEntity> =
        sparepartRepository.searchForPicker(query)

    fun addPartFromStock(sparepartId: Long, quantity: Int, sellPrice: Long) {
        runBusy {
            partRepository.addFromStock(serviceId, sparepartId, quantity, sellPrice)
            eventChannel.send(ServiceDetailEvent.Message("Sparepart dipasang; stok dikurangi $quantity."))
        }
    }

    fun addExternalPart(name: String, quantity: Int, buyPrice: Long, sellPrice: Long) {
        runBusy {
            partRepository.addExternal(serviceId, name, quantity, buyPrice, sellPrice)
            eventChannel.send(ServiceDetailEvent.Message("Sparepart beli luar dicatat."))
        }
    }

    fun updatePart(partId: Long, quantity: Int, sellPrice: Long) {
        runBusy {
            partRepository.update(partId, quantity, sellPrice)
            eventChannel.send(ServiceDetailEvent.Message("Sparepart diperbarui."))
        }
    }

    fun removePart(part: ServicePartEntity) {
        runBusy {
            partRepository.remove(part.id)
            val text = if (part.sparepartId != null) {
                "Sparepart dilepas; ${part.quantity} stok dikembalikan."
            } else {
                "Sparepart dilepas."
            }
            eventChannel.send(ServiceDetailEvent.Message(text))
        }
    }

    // ---------- Nota ----------

    /**
     * Membuat tanda terima / nota lalu mengirim hasilnya ke layar untuk dibagikan ([share] true)
     * atau dilihat. Berkas dibuat dari data terbaru, jadi selalu mencerminkan keadaan service saat ini.
     */
    fun exportReceipt(kind: ReceiptKind, format: ReceiptFormat, share: Boolean) {
        val detail = uiState.value.detail ?: return
        runBusy {
            try {
                val shop = shopProfileRepository.get()
                val receipt = ReceiptBuilder.build(kind, detail, shop)
                val exported = receiptExporter.export(receipt, format, detail.order.serviceNumber)
                eventChannel.send(
                    ServiceDetailEvent.OpenFile(exported.uri, exported.mimeType, exported.fileName, share)
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                eventChannel.send(ServiceDetailEvent.Message("Gagal membuat nota. Silakan coba lagi."))
            }
        }
    }

    /**
     * Mencetak tanda terima / nota ke printer thermal Bluetooth yang dipilih di Pengaturan.
     * Kegagalan dilaporkan sebagai pesan yang mudah dipahami; bila printer belum dipilih, layar
     * menawarkan jalan pintas ke Pengaturan Printer.
     */
    fun printReceipt(kind: ReceiptKind) {
        val detail = uiState.value.detail ?: return
        runBusy {
            try {
                val shop = shopProfileRepository.get()
                val receipt = ReceiptBuilder.build(kind, detail, shop)
                val printerName = printService.printReceipt(receipt)
                eventChannel.send(ServiceDetailEvent.Message("${kind.label} dikirim ke printer $printerName."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: PrintException) {
                if (e.failure == PrintFailure.NOT_CONFIGURED) {
                    eventChannel.send(ServiceDetailEvent.PrinterNotSet)
                } else {
                    eventChannel.send(ServiceDetailEvent.Message(e.message ?: "Gagal mencetak."))
                }
            } catch (e: Exception) {
                eventChannel.send(ServiceDetailEvent.Message("Gagal mencetak. Periksa printer lalu coba lagi."))
            }
        }
    }

    fun onBluetoothDenied() {
        viewModelScope.launch {
            eventChannel.send(ServiceDetailEvent.Message("Izin Bluetooth ditolak, jadi nota tidak bisa dicetak."))
        }
    }

    // ---------- Pembayaran ----------

    /** [paidAt] null = sekarang. [amount] nominal biasa (positif); pengembalian dibuat negatif oleh DAO. */
    fun recordPayment(type: PaymentType, method: PaymentMethod, amount: Long, paidAt: Long?, note: String) {
        runBusy {
            paymentRepository.record(serviceId, type, method, amount, paidAt, note)
            val text = if (type == PaymentType.REFUND) "Pengembalian dicatat." else "Pembayaran dicatat."
            eventChannel.send(ServiceDetailEvent.Message(text))
        }
    }

    fun removePayment(payment: PaymentEntity) {
        runBusy {
            paymentRepository.remove(payment.id)
            eventChannel.send(ServiceDetailEvent.Message("Pembayaran dihapus."))
        }
    }

    // ---------- Foto ----------

    /** Berkas di penyimpanan untuk foto yang tercatat di database. */
    fun photoFile(photo: ServicePhotoEntity): File = photoStorage.resolve(photo.filePath)

    /** Menyiapkan berkas tujuan untuk aplikasi kamera; path-nya disimpan agar tahan proses mati. */
    fun prepareCameraUri(): Uri {
        val file = photoStorage.newCameraFile()
        savedStateHandle[KEY_CAMERA_PATH] = file.absolutePath
        return photoStorage.cameraUri(file)
    }

    fun onCameraResult(success: Boolean) {
        val path = savedStateHandle.get<String>(KEY_CAMERA_PATH) ?: return
        savedStateHandle.remove<String>(KEY_CAMERA_PATH)
        val file = File(path)
        if (!success) {
            file.delete()
            return
        }
        runBusy {
            try {
                savePhoto(Uri.fromFile(file))
            } finally {
                file.delete()
            }
        }
    }

    fun addPhotos(uris: List<Uri>) {
        if (uris.isEmpty()) return
        runBusy {
            var failed = 0
            for (uri in uris) {
                try {
                    savePhoto(uri)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    failed++
                }
            }
            if (failed > 0) {
                eventChannel.send(ServiceDetailEvent.Message("$failed foto gagal disimpan."))
            }
        }
    }

    fun deletePhoto(photo: ServicePhotoEntity) {
        runBusy {
            detailRepository.deletePhoto(photo)
            photoStorage.delete(photo.filePath)
        }
    }

    private suspend fun savePhoto(source: Uri) {
        val number = requireDetail().order.serviceNumber
        val path = photoStorage.saveFromUri(number, source)
        try {
            detailRepository.addPhoto(serviceId, path)
        } catch (e: Exception) {
            photoStorage.delete(path) // jangan tinggalkan berkas yatim
            throw e
        }
    }

    // ---------- Kunci layar ----------

    fun revealScreenLock() {
        val secret = uiState.value.detail?.order?.screenLockSecret ?: return
        viewModelScope.launch {
            val text = withContext(Dispatchers.Default) { cipher.decrypt(secret) }
            local.update {
                it.copy(screenLock = if (text != null) ScreenLockView.Shown(text) else ScreenLockView.Unreadable)
            }
        }
    }

    fun hideScreenLock() {
        local.update { it.copy(screenLock = ScreenLockView.Hidden) }
    }

    // ---------- WhatsApp ----------

    /** Membuka dialog pesan; [status] null = template sesuai status service sekarang. */
    fun openWhatsApp(status: ServiceStatus? = null) {
        viewModelScope.launch {
            val detail = uiState.value.detail ?: return@launch
            val target = status ?: detail.order.status
            local.update { it.copy(whatsApp = WhatsAppDraft(target, buildMessage(detail, target))) }
        }
    }

    fun onWhatsAppTemplateChange(status: ServiceStatus) = openWhatsApp(status)

    fun onWhatsAppTextChange(text: String) {
        local.update { state -> state.copy(whatsApp = state.whatsApp?.copy(message = text)) }
    }

    fun closeWhatsApp() {
        local.update { it.copy(whatsApp = null) }
    }

    fun reportMessage(text: String) {
        viewModelScope.launch { eventChannel.send(ServiceDetailEvent.Message(text)) }
    }

    private suspend fun buildMessage(detail: ServiceOrderDetail, status: ServiceStatus): String {
        val body = templateRepository.bodyFor(status)
        val shop = detailRepository.shopName()
        return WhatsAppTemplates.render(body, detail.messageValues(shop))
    }

    // ---------- Pembantu ----------

    private suspend fun requireDetail(): ServiceOrderDetail =
        checkNotNull(serviceRepository.observeDetail(serviceId).first()) { "Service tidak ditemukan." }

    /**
     * Menjalankan [block] sambil menandai layar sibuk. Kesalahan masukan ditampilkan
     * apa adanya (pesannya berbahasa Indonesia); kesalahan lain diganti pesan umum.
     */
    private fun runBusy(block: suspend () -> Unit) {
        viewModelScope.launch {
            local.update { it.copy(isBusy = true) }
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: IllegalArgumentException) {
                eventChannel.send(ServiceDetailEvent.Message(e.message ?: "Data tidak valid."))
            } catch (e: Exception) {
                eventChannel.send(ServiceDetailEvent.Message("Gagal menyimpan. Silakan coba lagi."))
            } finally {
                local.update { it.copy(isBusy = false) }
            }
        }
    }

    private companion object {
        const val KEY_CAMERA_PATH = "camera_path"
    }
}
